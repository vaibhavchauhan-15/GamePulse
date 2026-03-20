cmake_minimum_required(VERSION 3.22.1)

project(gamepulse_native)

add_library(
    gamepulse_native
    SHARED
    metrics_collector.cpp
)

find_library(
    log-lib
    log
)

target_link_libraries(
    gamepulse_native
    ${log-lib}
)
