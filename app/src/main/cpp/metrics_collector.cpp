#include <jni.h>
#include <algorithm>
#include <cctype>
#include <cmath>
#include <dirent.h>
#include <fstream>
#include <limits>
#include <mutex>
#include <sstream>
#include <string>
#include <vector>

namespace {

struct CpuTimes {
    long long total = 0;
    long long idle = 0;
};

struct NativeSample {
    bool hasSystemCpu = false;
    bool hasAppCpu = false;
    bool hasCpuTemp = false;
    int systemCpu = 0;
    int appCpu = 0;
    float cpuTempC = 0.0f;
};

std::mutex g_stateMutex;
bool g_hasPreviousCpu = false;
CpuTimes g_previousCpu;
bool g_hasPreviousProc = false;
long long g_previousProcJiffies = 0;

bool ReadFirstLine(const char* path, std::string* outLine) {
    std::ifstream input(path);
    if (!input.is_open()) {
        return false;
    }
    return static_cast<bool>(std::getline(input, *outLine));
}

bool ParseCpuTimes(const std::string& line, CpuTimes* outTimes) {
    std::istringstream stream(line);
    std::string label;
    stream >> label;
    if (label != "cpu") {
        return false;
    }

    std::vector<long long> values;
    long long value = 0;
    while (stream >> value) {
        values.push_back(value);
    }

    if (values.size() < 4) {
        return false;
    }

    long long idle = values[3];
    if (values.size() > 4) {
        idle += values[4];
    }

    long long total = 0;
    for (const long long item : values) {
        total += item;
    }

    outTimes->total = total;
    outTimes->idle = idle;
    return true;
}

bool ReadCpuTimes(CpuTimes* outTimes) {
    std::string line;
    if (!ReadFirstLine("/proc/stat", &line)) {
        return false;
    }
    return ParseCpuTimes(line, outTimes);
}

bool ReadProcJiffies(long long* outJiffies) {
    std::ifstream input("/proc/self/stat");
    if (!input.is_open()) {
        return false;
    }

    std::string line;
    if (!std::getline(input, line)) {
        return false;
    }

    const std::size_t closeParen = line.rfind(')');
    if (closeParen == std::string::npos || closeParen + 2 >= line.size()) {
        return false;
    }

    const std::string tail = line.substr(closeParen + 2);
    std::istringstream stream(tail);

    std::vector<std::string> fields;
    std::string field;
    while (stream >> field) {
        fields.push_back(field);
    }

    if (fields.size() < 13) {
        return false;
    }

    const long long utime = std::atoll(fields[11].c_str());
    const long long stime = std::atoll(fields[12].c_str());
    *outJiffies = utime + stime;
    return true;
}

float NormalizeThermalRaw(float raw) {
    float normalized = raw;
    if (raw > 1000.0f) {
        normalized = raw / 1000.0f;
    } else if (raw > 150.0f) {
        normalized = raw / 10.0f;
    }

    if (normalized < 0.0f || normalized > 130.0f) {
        return std::numeric_limits<float>::quiet_NaN();
    }

    return normalized;
}

bool ContainsCpuHint(const std::string& type) {
    static const char* kHints[] = {
        "cpu", "soc", "ap", "cluster", "big", "little", "gold", "silver"
    };

    std::string lowered = type;
    std::transform(lowered.begin(), lowered.end(), lowered.begin(), [](unsigned char c) {
        return static_cast<char>(std::tolower(c));
    });

    for (const char* hint : kHints) {
        if (lowered.find(hint) != std::string::npos) {
            return true;
        }
    }

    return false;
}

bool ReadFileText(const std::string& path, std::string* out) {
    std::ifstream input(path);
    if (!input.is_open()) {
        return false;
    }

    std::stringstream buffer;
    buffer << input.rdbuf();
    *out = buffer.str();
    return true;
}

bool ParseFloat(const std::string& text, float* outValue) {
    std::istringstream stream(text);
    float value = 0.0f;
    stream >> value;
    if (stream.fail()) {
        return false;
    }

    *outValue = value;
    return true;
}

bool ReadCpuTemperature(float* outTempC) {
    DIR* dir = opendir("/sys/class/thermal");
    if (dir == nullptr) {
        return false;
    }

    std::vector<float> cpuTemps;
    std::vector<float> allTemps;

    dirent* entry = nullptr;
    while ((entry = readdir(dir)) != nullptr) {
        const std::string name = entry->d_name;
        if (name.find("thermal_zone") != 0) {
            continue;
        }

        const std::string basePath = std::string("/sys/class/thermal/") + name;
        std::string typeText;
        std::string tempText;

        if (!ReadFileText(basePath + "/temp", &tempText)) {
            continue;
        }

        float raw = 0.0f;
        if (!ParseFloat(tempText, &raw)) {
            continue;
        }

        const float normalized = NormalizeThermalRaw(raw);
        if (std::isnan(normalized)) {
            continue;
        }

        allTemps.push_back(normalized);

        if (ReadFileText(basePath + "/type", &typeText) && ContainsCpuHint(typeText)) {
            cpuTemps.push_back(normalized);
        }
    }

    closedir(dir);

    const std::vector<float>& source = cpuTemps.empty() ? allTemps : cpuTemps;
    if (source.empty()) {
        return false;
    }

    *outTempC = *std::max_element(source.begin(), source.end());
    return true;
}

NativeSample BuildSample() {
    NativeSample sample;

    CpuTimes currentCpu;
    const bool hasCpuTimes = ReadCpuTimes(&currentCpu);

    long long currentProcJiffies = 0;
    const bool hasProcJiffies = ReadProcJiffies(&currentProcJiffies);

    {
        std::lock_guard<std::mutex> lock(g_stateMutex);

        if (hasCpuTimes && g_hasPreviousCpu) {
            const long long totalDelta = currentCpu.total - g_previousCpu.total;
            const long long idleDelta = currentCpu.idle - g_previousCpu.idle;
            if (totalDelta > 0) {
                const double usage =
                    static_cast<double>(totalDelta - idleDelta) / static_cast<double>(totalDelta) * 100.0;
                const int rounded = static_cast<int>(std::ceil(usage));
                sample.systemCpu = std::max(0, std::min(100, rounded));
                sample.hasSystemCpu = true;

                if (hasProcJiffies && g_hasPreviousProc) {
                    const long long appDelta = currentProcJiffies - g_previousProcJiffies;
                    if (appDelta >= 0) {
                        const double appUsage =
                            static_cast<double>(appDelta) / static_cast<double>(totalDelta) * 100.0;
                        const int appRounded = static_cast<int>(std::round(appUsage));
                        sample.appCpu = std::max(0, std::min(100, appRounded));
                        sample.hasAppCpu = true;
                    }
                }
            }
        }

        if (hasCpuTimes) {
            g_previousCpu = currentCpu;
            g_hasPreviousCpu = true;
        }
        if (hasProcJiffies) {
            g_previousProcJiffies = currentProcJiffies;
            g_hasPreviousProc = true;
        }
    }

    float tempC = 0.0f;
    if (ReadCpuTemperature(&tempC)) {
        sample.cpuTempC = tempC;
        sample.hasCpuTemp = true;
    }

    return sample;
}

jobject BoxInteger(JNIEnv* env, int value) {
    jclass integerClass = env->FindClass("java/lang/Integer");
    if (integerClass == nullptr) {
        return nullptr;
    }
    jmethodID ctor = env->GetMethodID(integerClass, "<init>", "(I)V");
    if (ctor == nullptr) {
        return nullptr;
    }
    return env->NewObject(integerClass, ctor, value);
}

jobject BoxFloat(JNIEnv* env, float value) {
    jclass floatClass = env->FindClass("java/lang/Float");
    if (floatClass == nullptr) {
        return nullptr;
    }
    jmethodID ctor = env->GetMethodID(floatClass, "<init>", "(F)V");
    if (ctor == nullptr) {
        return nullptr;
    }
    return env->NewObject(floatClass, ctor, value);
}

}  // namespace

extern "C"
JNIEXPORT jobject JNICALL
Java_com_vaibhavchauhan_gamepulse_monitor_NativeMetricsBridge_nativeSampleMetrics(JNIEnv* env, jobject /*thiz*/) {
    const NativeSample sample = BuildSample();

    jclass sampleClass = env->FindClass("com/vaibhavchauhan/gamepulse/monitor/NativeCollectorSample");
    if (sampleClass == nullptr) {
        return nullptr;
    }

    jmethodID ctor = env->GetMethodID(
        sampleClass,
        "<init>",
        "(Ljava/lang/Integer;Ljava/lang/Integer;Ljava/lang/Float;)V"
    );
    if (ctor == nullptr) {
        return nullptr;
    }

    jobject systemCpuObj = sample.hasSystemCpu ? BoxInteger(env, sample.systemCpu) : nullptr;
    jobject appCpuObj = sample.hasAppCpu ? BoxInteger(env, sample.appCpu) : nullptr;
    jobject cpuTempObj = sample.hasCpuTemp ? BoxFloat(env, sample.cpuTempC) : nullptr;

    return env->NewObject(sampleClass, ctor, systemCpuObj, appCpuObj, cpuTempObj);
}
