package com.vaibhavchauhan.gamepulse.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.composed
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.vaibhavchauhan.gamepulse.R
import com.vaibhavchauhan.gamepulse.model.OverlayColorEngine
import com.vaibhavchauhan.gamepulse.model.OverlayDensity
import com.vaibhavchauhan.gamepulse.model.OverlayLayout
import com.vaibhavchauhan.gamepulse.model.OverlayMetric
import com.vaibhavchauhan.gamepulse.ui.theme.KineticBackground
import com.vaibhavchauhan.gamepulse.ui.theme.KineticOnSurface
import com.vaibhavchauhan.gamepulse.ui.theme.KineticOnSurfaceVariant
import com.vaibhavchauhan.gamepulse.ui.theme.KineticPrimary
import com.vaibhavchauhan.gamepulse.ui.theme.KineticPrimaryContainer
import com.vaibhavchauhan.gamepulse.ui.theme.KineticSecondary
import com.vaibhavchauhan.gamepulse.ui.theme.KineticSurface
import com.vaibhavchauhan.gamepulse.ui.theme.KineticSurfaceHigh
import com.vaibhavchauhan.gamepulse.ui.theme.KineticSurfaceHighest
import com.vaibhavchauhan.gamepulse.ui.theme.KineticSurfaceLow
import com.vaibhavchauhan.gamepulse.ui.theme.KineticSurfaceLowest
import com.vaibhavchauhan.gamepulse.ui.theme.KineticSurfaceVariant
import com.vaibhavchauhan.gamepulse.ui.theme.KineticTertiary
import android.view.HapticFeedbackConstants
import kotlinx.coroutines.launch
import android.widget.Toast
import kotlin.math.roundToInt

@Composable
private fun rememberSoftHapticPerformer(): () -> Unit {
	val view = LocalView.current
	return remember(view) {
		{ view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
	}
}

private fun Modifier.pressFeedbackClickable(
	enabled: Boolean = true,
	pressedScale: Float = 0.985f,
	onClick: () -> Unit
): Modifier = composed {
	val interactionSource = remember { MutableInteractionSource() }
	val pressed by interactionSource.collectIsPressedAsState()
	val scale by animateFloatAsState(
		targetValue = if (pressed && enabled) pressedScale else 1f,
		animationSpec = tween(durationMillis = 110),
		label = "press-feedback-scale"
	)
	val softHaptic = rememberSoftHapticPerformer()

	this
		.scale(scale)
		.clickable(
			enabled = enabled,
			interactionSource = interactionSource,
			indication = null
		) {
			softHaptic()
			onClick()
		}
}

@Composable
fun MainScreen(
	state: MainUiState,
	onGrantOverlayPermissionClick: () -> Unit,
	onGrantUsageAccessClick: () -> Unit,
	onRequestNotificationPermissionClick: () -> Unit,
	onStartOverlayClick: () -> Unit,
	onStopOverlayClick: () -> Unit,
	onGamingModeChange: (Boolean) -> Unit,
	onAutoGamingDetectionChange: (Boolean) -> Unit,
	onAdaptiveModeChange: (Boolean) -> Unit,
	onTournamentModeChange: (Boolean) -> Unit,
	onProfileSelected: (OverlayProfile) -> Unit,
	onMetricSelectionChange: (OverlayMetric, Boolean) -> Unit,
	onOverlayDensityChange: (OverlayDensity) -> Unit,
	onOverlayLayoutChange: (OverlayLayout) -> Unit,
	onOverlayColorEngineChange: (OverlayColorEngine) -> Unit,
	onOverlayOpacityChange: (Float) -> Unit,
	onTelemetryIntervalChange: (Long) -> Unit
) {
	var currentTab by rememberSaveable { mutableStateOf(AppTab.Home) }
	var currentLegalDocument by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }
	val scrollState = rememberScrollState()

	Column(
		modifier = Modifier
			.fillMaxSize()
			.background(KineticBackground)
	) {
		HudTopBar(showSystemReady = currentTab == AppTab.Settings)

		AnimatedContent(
			targetState = currentTab,
			transitionSpec = {
				fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) togetherWith
					fadeOut(animationSpec = tween(120))
			},
			modifier = Modifier
				.weight(1f)
				.fillMaxWidth()
		) { tab ->
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(scrollState)
					.padding(horizontal = 24.dp, vertical = 32.dp),
				verticalArrangement = Arrangement.spacedBy(24.dp)
			) {
				when (tab) {
					AppTab.Home -> HomeTab(
						state = state,
						onStartOverlayClick = onStartOverlayClick,
						onStopOverlayClick = onStopOverlayClick,
						onGamingModeChange = onGamingModeChange,
						onAutoGamingDetectionChange = onAutoGamingDetectionChange,
						onAdaptiveModeChange = onAdaptiveModeChange,
						onTournamentModeChange = onTournamentModeChange,
						onProfileSelected = onProfileSelected,
						onNavigateToStats = { currentTab = AppTab.Stats }
					)

					AppTab.Stats -> StatsTab(
						state = state,
						onMetricSelectionChange = onMetricSelectionChange,
						onProfileSelected = onProfileSelected
					)

					AppTab.Overlay -> OverlayTab(
						state = state,
						onOverlayDensityChange = onOverlayDensityChange,
						onOverlayLayoutChange = onOverlayLayoutChange,
						onOverlayColorEngineChange = onOverlayColorEngineChange,
						onOverlayOpacityChange = onOverlayOpacityChange
					)

					AppTab.Settings -> {
						if (currentLegalDocument == null) {
							SettingsTab(
								state = state,
								onGrantOverlayPermissionClick = onGrantOverlayPermissionClick,
								onGrantUsageAccessClick = onGrantUsageAccessClick,
								onRequestNotificationPermissionClick = onRequestNotificationPermissionClick,
								onTelemetryIntervalChange = onTelemetryIntervalChange,
								onOpenPrivacyPolicyClick = {
									currentLegalDocument = LegalDocumentType.PRIVACY
								},
								onOpenOpenSourceLicensesClick = {
									currentLegalDocument = LegalDocumentType.LICENSES
								}
							)
						} else {
							LegalDocumentScreen(
								documentType = currentLegalDocument ?: LegalDocumentType.PRIVACY,
								onBack = { currentLegalDocument = null }
							)
						}
					}
				}
				Spacer(Modifier.height(16.dp))
			}
		}

		BottomNavBar(currentTab = currentTab, onTabSelected = { selectedTab ->
			currentTab = selectedTab
			if (selectedTab != AppTab.Settings) {
				currentLegalDocument = null
			}
		})
	}
}

@Composable
private fun HudTopBar(showSystemReady: Boolean) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.background(KineticBackground)
			.border(0.8.dp, Color(0x1A39FF14), RoundedCornerShape(0.dp))
			.statusBarsPadding()
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.SpaceBetween
	) {
		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			Image(
				painter = painterResource(id = R.drawable.app_logo),
				contentDescription = "GamePulse logo",
				modifier = Modifier
					.size(24.dp)
					.clip(RoundedCornerShape(6.dp)),
				contentScale = ContentScale.Crop
			)
			Text(
				text = "GAMEPULSE",
				color = Color(0xFF39FF14),
				style = MaterialTheme.typography.titleMedium,
				letterSpacing = 0.8.sp
			)
		}

		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
			if (showSystemReady) {
				Text(
					text = "SYSTEM_READY",
					color = Color(0xFF39FF14),
					style = MaterialTheme.typography.labelMedium
				)
			}
		}
	}
}

@Composable
private fun HomeTab(
	state: MainUiState,
	onStartOverlayClick: () -> Unit,
	onStopOverlayClick: () -> Unit,
	onGamingModeChange: (Boolean) -> Unit,
	onAutoGamingDetectionChange: (Boolean) -> Unit,
	onAdaptiveModeChange: (Boolean) -> Unit,
	onTournamentModeChange: (Boolean) -> Unit,
	onProfileSelected: (OverlayProfile) -> Unit,
	onNavigateToStats: () -> Unit
) {
	val pulseTransition = rememberInfiniteTransition(label = "home-pulse")
	val context = LocalContext.current
	val glowPulse by pulseTransition.animateFloat(
		initialValue = 0.35f,
		targetValue = 0.85f,
		animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
		label = "glow"
	)

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.background(
				brush = Brush.verticalGradient(listOf(Color(0x1A39FF14), KineticSurfaceLow)),
				shape = RoundedCornerShape(14.dp)
			)
			.border(1.dp, Color(0x2628F604), RoundedCornerShape(14.dp))
			.padding(32.dp)
	) {
		Column(
			modifier = Modifier.fillMaxWidth(),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(24.dp)
		) {
			Text(
				text = "SYSTEM STATUS: READY",
				color = KineticPrimary,
				style = MaterialTheme.typography.labelMedium
			)
			Text(
				text = "ENGAGE OVERLAY",
				color = KineticOnSurface,
				style = MaterialTheme.typography.headlineSmall
			)

			NeonButton(
				text = if (state.isOverlayRunning) "STOP OVERLAY" else "START OVERLAY",
				glow = glowPulse,
				onClick = {
					if (state.isOverlayRunning) {
						onStopOverlayClick()
						Toast.makeText(context, "Overlay stopped", Toast.LENGTH_SHORT).show()
					} else {
						onStartOverlayClick()
						Toast.makeText(context, "Starting overlay...", Toast.LENGTH_SHORT).show()
					}
				}
			)

			Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
				StatusDotLabel(dotColor = KineticPrimary, label = "ENGINE ACTIVE")
				StatusDotLabel(dotColor = KineticSecondary, label = "LOW LATENCY")
			}
		}
	}

	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(
			text = "TELEMETRY STREAM",
			style = MaterialTheme.typography.labelLarge,
			color = KineticOnSurfaceVariant
		)
		Text(
			text = "LIVE UPDATES",
			style = MaterialTheme.typography.labelMedium,
			color = KineticPrimary
		)
	}

	val snapshot = state.telemetrySnapshot
	val fps = snapshot?.fps ?: 0f
	val fpsText = String.format("%.1f", fps)
	val cpu = snapshot?.cpuUsagePercent ?: 0
	val gpu = snapshot?.gpuUsagePercent
	val gpuTemp = (snapshot?.gpuTempC ?: snapshot?.cpuTempC ?: snapshot?.batteryTempC)?.toInt() ?: 0
	val batteryCurrentMa = snapshot?.batteryCurrentMa
	val ramUsedGb = ((snapshot?.ramUsedMb ?: 0L) / 1024f)
	val ramProgress = if ((snapshot?.ramTotalMb ?: 0L) > 0L) {
		snapshot!!.ramUsedMb.toFloat() / snapshot.ramTotalMb.toFloat()
	} else {
		0f
	}

	Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
		Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
			MetricCard("FRAME RATE", fpsText, "FPS", KineticPrimary, (fps / 120f).coerceIn(0f, 1f), Modifier.weight(1f))
			MetricCard("CPU LOAD", "$cpu", "%", KineticSecondary, cpu / 100f, Modifier.weight(1f))
		}
		Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
			MetricCard("GPU TEMP", "$gpuTemp", "°C", Color(0xFFFF7351), gpuTemp / 100f, Modifier.weight(1f))
			MetricCard("MEMORY", String.format("%.1f", ramUsedGb), "GB", KineticTertiary, ramProgress, Modifier.weight(1f))
		}
		Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
			MetricCard(
				"GPU LOAD",
				gpu?.toString() ?: "--",
				"%",
				KineticPrimary,
				(gpu ?: 0) / 100f,
				Modifier.weight(1f)
			)
			MetricCard(
				"BAT DRAIN",
				batteryCurrentMa?.toString() ?: "--",
				"mA",
				KineticSecondary,
				((batteryCurrentMa ?: 0).coerceIn(0, 1500)) / 1500f,
				Modifier.weight(1f)
			)
		}
	}

	Text(
		text = "QUICK ACTIONS",
		style = MaterialTheme.typography.labelLarge,
		color = KineticOnSurfaceVariant
	)

	ActionCard(
		icon = Icons.Outlined.SportsEsports,
		iconTint = KineticPrimary,
		title = "GAMING MODE",
		subtitle = if (state.gamingModeEnabled) {
			if (state.autoManagedGamingMode) "Auto-enabled for ${state.detectedGamePackage ?: "game"}" else "Aggressive optimization active"
		} else {
			"Normal mode (no tweaks)"
		}
	) {
		TogglePill(checked = state.gamingModeEnabled, onCheckedChange = onGamingModeChange)
	}

	ActionCard(
		icon = Icons.Outlined.GridView,
		iconTint = KineticPrimary,
		title = "AUTO GAME DETECTION",
		subtitle = if (state.autoGamingDetectionEnabled) "Auto-enable boost when game opens" else "Manual control only"
	) {
		TogglePill(checked = state.autoGamingDetectionEnabled, onCheckedChange = onAutoGamingDetectionChange)
	}

	ActionCard(
		icon = Icons.Outlined.Insights,
		iconTint = KineticSecondary,
		title = "ADAPTIVE MODE",
		subtitle = if (state.adaptiveModeEnabled) {
			"Auto-tuning ${state.telemetryIntervalMs}ms / ${state.networkPollingIntervalMs}ms"
		} else {
			"Manual cadence from gaming mode"
		}
	) {
		TogglePill(checked = state.adaptiveModeEnabled, onCheckedChange = onAdaptiveModeChange)
	}

	ActionCard(
		icon = Icons.Outlined.Speed,
		iconTint = Color(0xFFFFB74D),
		title = "TOURNAMENT MODE",
		subtitle = if (state.tournamentModeEnabled) {
			"FPS-only telemetry at 1s cadence"
		} else {
			"Ultra-light mode for minimal overhead"
		}
	) {
		TogglePill(checked = state.tournamentModeEnabled, onCheckedChange = onTournamentModeChange)
	}

	ActionCard(
		icon = Icons.Outlined.Speed,
		iconTint = KineticSecondary,
		title = "PERFORMANCE PROFILE",
		subtitle = "Current: ${state.selectedProfile.title}",
		onClick = {
			onProfileSelected(OverlayProfile.DEBUG)
			onNavigateToStats()
		}
	) {
		Text(text = "›", color = KineticOnSurfaceVariant, fontSize = 24.sp)
	}

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(192.dp)
			.clip(RoundedCornerShape(12.dp))
			.background(KineticSurfaceLowest)
			.border(1.dp, Color(0x1A39FF14), RoundedCornerShape(12.dp))
	) {
		Text(
			text = "PING (ms)",
			style = MaterialTheme.typography.labelSmall,
			color = KineticOnSurfaceVariant,
			modifier = Modifier
				.align(Alignment.TopStart)
				.padding(start = 12.dp, top = 10.dp)
		)
		Text(
			text = "TIME",
			style = MaterialTheme.typography.labelSmall,
			color = KineticOnSurfaceVariant,
			modifier = Modifier
				.align(Alignment.TopEnd)
				.padding(end = 12.dp, top = 10.dp)
		)

		Canvas(modifier = Modifier.matchParentSize().alpha(0.24f)) {
			for (i in 0..6) {
				drawLine(
					color = Color.White.copy(alpha = 0.05f),
					start = androidx.compose.ui.geometry.Offset(0f, size.height * (i / 6f)),
					end = androidx.compose.ui.geometry.Offset(size.width, size.height * (i / 6f)),
					strokeWidth = 2f
				)
			}

			if (state.networkPingHistory.size > 1) {
				val maxPing = state.networkPingHistory.maxOrNull()?.coerceAtLeast(1) ?: 1
				val minPing = state.networkPingHistory.minOrNull() ?: 0
				val spread = (maxPing - minPing).coerceAtLeast(1)

				val path = Path()
				state.networkPingHistory.forEachIndexed { index, ping ->
					val x = if (state.networkPingHistory.size == 1) {
						0f
					} else {
						(index.toFloat() / (state.networkPingHistory.lastIndex.toFloat())) * size.width
					}
					val normalized = (ping - minPing).toFloat() / spread.toFloat()
					val y = size.height - (normalized * (size.height * 0.72f)) - (size.height * 0.12f)

					if (index == 0) {
						path.moveTo(x, y)
					} else {
						path.lineTo(x, y)
					}
				}

				drawPath(
					path = path,
					color = KineticPrimary,
					style = Stroke(width = 4f, cap = StrokeCap.Round)
				)
			}
		}
		Row(
			modifier = Modifier
				.align(Alignment.BottomStart)
				.padding(14.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(10.dp)
		) {
			Box(
				modifier = Modifier
					.size(34.dp)
					.clip(RoundedCornerShape(6.dp))
					.background(Color(0x1A39FF14)),
				contentAlignment = Alignment.Center
			) {
				Icon(Icons.Outlined.Insights, contentDescription = null, tint = KineticPrimary, modifier = Modifier.size(16.dp))
			}
			Column {
				Text(text = "NETWORK STABILITY", style = MaterialTheme.typography.labelMedium, color = KineticPrimary)
				Text(
					text = "AVG ${state.averagePingMs ?: "--"}ms  •  NOW ${state.latestPingMs ?: "--"}ms  •  JIT ${state.latestJitterMs ?: "--"}ms",
					style = MaterialTheme.typography.bodySmall,
					color = KineticOnSurfaceVariant
				)
				Text(
					text = "Reduces background network interference for smoother gameplay",
					style = MaterialTheme.typography.labelSmall,
					color = KineticSecondary
				)
			}
		}
	}
}

@Composable
private fun StatsTab(
	state: MainUiState,
	onMetricSelectionChange: (OverlayMetric, Boolean) -> Unit,
	onProfileSelected: (OverlayProfile) -> Unit
) {
	val metricItems = listOf(
		MetricToggleUi(OverlayMetric.FPS, "REFRESH RATE", "FPS COUNTER", KineticPrimary, Icons.Outlined.Speed),
		MetricToggleUi(OverlayMetric.CPU, "PROCESSOR LOAD", "CPU USAGE", Color(0xFFA9ABB3), Icons.Outlined.Memory),
		MetricToggleUi(OverlayMetric.TEMPERATURE, "GRAPHICS ENGINE", "GPU THERMALS", KineticPrimary, Icons.Outlined.DeveloperBoard),
		MetricToggleUi(OverlayMetric.RAM, "MEMORY ALLOCATION", "RAM STATUS", Color(0xFFA9ABB3), Icons.Outlined.Memory),
		MetricToggleUi(OverlayMetric.BATTERY, "POWER CONSUMPTION", "BATTERY LIFE", KineticSecondary, Icons.Outlined.BatteryChargingFull),
		MetricToggleUi(OverlayMetric.CHARGING, "NETWORK LATENCY", "PING / JITTER", KineticTertiary, Icons.Outlined.NetworkCheck)
	)

	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.Top
	) {
		Column(
			modifier = Modifier.weight(1f),
			verticalArrangement = Arrangement.spacedBy(8.dp)
		) {
			Text(
				text = "TELEMETRY CONTROL",
				color = KineticPrimary.copy(alpha = 0.82f),
				style = MaterialTheme.typography.labelLarge,
				letterSpacing = 1.2.sp
			)
			Text(
				text = "ACTIVE METRICS",
				color = KineticOnSurface,
				style = MaterialTheme.typography.headlineMedium,
				lineHeight = 44.sp
			)
		}

		Column(
			horizontalAlignment = Alignment.End,
			verticalArrangement = Arrangement.spacedBy(8.dp)
		) {
			Text(
				text = "ONLINE STATUS",
				color = KineticOnSurfaceVariant,
				style = MaterialTheme.typography.labelSmall,
				letterSpacing = 1.sp
			)
			Box(
				modifier = Modifier
					.clip(RoundedCornerShape(10.dp))
					.background(KineticSecondary.copy(alpha = 0.12f))
					.border(1.dp, KineticSecondary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
					.padding(horizontal = 12.dp, vertical = 8.dp)
			) {
				Text(
					text = "${metricItems.size} SENSORS ONLINE",
					color = KineticSecondary,
					style = MaterialTheme.typography.labelLarge,
					letterSpacing = 0.6.sp,
					textAlign = TextAlign.End
				)
			}
		}
	}

	Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
		metricItems.forEach { item ->
			val checked = item.metric in state.selectedMetrics
			MetricToggleCard(
				item = item,
				checked = checked,
				onCheckedChange = { onMetricSelectionChange(item.metric, it) }
			)
		}
	}

	Text("CONFIGURATION PRESETS", color = KineticPrimary.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
	Text("SAVED PROFILES", color = KineticOnSurface, style = MaterialTheme.typography.titleLarge)

	ProfileCard(
		icon = Icons.Outlined.Eco,
		iconTint = KineticPrimary,
		border = KineticPrimary.copy(alpha = 0.45f),
		title = "Competitive",
		subtitle = "Minimal distraction. FPS & Ping only.",
		chips = listOf("FPS", "PING"),
		isActive = state.selectedProfile == OverlayProfile.COMPETITIVE,
		onClick = { onProfileSelected(OverlayProfile.COMPETITIVE) }
	)
	ProfileCard(
		icon = Icons.Outlined.Terminal,
		iconTint = KineticSecondary,
		border = KineticSecondary,
		title = "Debug",
		subtitle = "Full telemetry. All metrics visible.",
		chips = listOf("ALL SENSORS"),
		isActive = state.selectedProfile == OverlayProfile.DEBUG,
		onClick = { onProfileSelected(OverlayProfile.DEBUG) },
		activeLabel = "ACTIVE"
	)
	ProfileCard(
		icon = Icons.Outlined.Eco,
		iconTint = KineticTertiary,
		border = KineticTertiary.copy(alpha = 0.45f),
		title = "Battery Saver",
		subtitle = "Power optimized. Battery stats prioritize.",
		chips = listOf("BATTERY"),
		isActive = state.selectedProfile == OverlayProfile.BATTERY_SAVER,
		onClick = { onProfileSelected(OverlayProfile.BATTERY_SAVER) }
	)

	TelemetryPreviewCard(state = state)
}

@Composable
private fun OverlayTab(
	state: MainUiState,
	onOverlayDensityChange: (OverlayDensity) -> Unit,
	onOverlayLayoutChange: (OverlayLayout) -> Unit,
	onOverlayColorEngineChange: (OverlayColorEngine) -> Unit,
	onOverlayOpacityChange: (Float) -> Unit
) {
	val context = LocalContext.current
	val snackbarHostState = remember { SnackbarHostState() }
	val scope = rememberCoroutineScope()
	var draftLayout by rememberSaveable { mutableStateOf(state.overlayLayout) }
	var draftDensity by rememberSaveable { mutableStateOf(state.overlayDensity) }
	var draftColorEngine by rememberSaveable { mutableStateOf(state.overlayColorEngine) }
	var draftOpacity by rememberSaveable { mutableFloatStateOf(state.overlayOpacity) }

	LaunchedEffect(state.overlayLayout, state.overlayDensity, state.overlayColorEngine, state.overlayOpacity) {
		draftLayout = state.overlayLayout
		draftDensity = state.overlayDensity
		draftColorEngine = state.overlayColorEngine
		draftOpacity = state.overlayOpacity
	}

	val previewScale = when (draftDensity) {
		OverlayDensity.SMALL -> 0.9f
		OverlayDensity.MEDIUM -> 1f
		OverlayDensity.LARGE -> 1.12f
	}
	val previewMetrics = buildPreviewMetrics(state)
	val previewAccent = colorEngineSwatch(draftColorEngine)
	val previewBackground = Color(0xF0151A22).copy(alpha = draftOpacity)
	val hasUnsavedChanges =
		draftLayout != state.overlayLayout ||
		draftDensity != state.overlayDensity ||
		draftColorEngine != state.overlayColorEngine ||
		kotlin.math.abs(draftOpacity - state.overlayOpacity) > 0.001f

	Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
		Text("LIVE SIMULATION", color = KineticPrimary.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
			Text("STATUS: ACTIVE", color = KineticOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
			if (hasUnsavedChanges) {
				Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
					Box(
						modifier = Modifier
							.size(6.dp)
							.clip(CircleShape)
							.background(KineticSecondary)
					)
					Text("UNSAVED", color = KineticSecondary, style = MaterialTheme.typography.labelSmall)
				}
			}
		}
	}

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(192.dp)
			.clip(RoundedCornerShape(14.dp))
			.background(Color(0xFF2B303A))
			.padding(24.dp)
	) {
		Box(
			modifier = Modifier
				.align(Alignment.Center)
				.fillMaxWidth()
				.scale(previewScale)
				.clip(RoundedCornerShape(9.dp))
				.background(previewBackground)
				.border(1.dp, previewAccent.copy(alpha = draftOpacity), RoundedCornerShape(9.dp))
				.padding(vertical = 10.dp, horizontal = 12.dp)
		) {
			if (previewMetrics.isEmpty()) {
				Text(
					text = "Select telemetry from Stats tab",
					color = KineticOnSurfaceVariant,
					style = MaterialTheme.typography.labelMedium
				)
			} else {
				when (draftLayout) {
					OverlayLayout.HORIZONTAL -> {
						Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
							previewMetrics.take(3).forEach { metric ->
								MiniLiveMetric(metric.label, metric.value, previewAccent)
							}
						}
					}

					OverlayLayout.VERTICAL -> {
						Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
							previewMetrics.take(4).forEach { metric ->
								MiniLiveMetric(metric.label, metric.value, previewAccent)
							}
						}
					}

					OverlayLayout.COMPACT -> {
						Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
							previewMetrics.take(4).chunked(2).forEach { rowItems ->
								Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
									rowItems.forEach { metric ->
										MiniLiveMetric(metric.label, metric.value, previewAccent, modifier = Modifier.weight(1f))
									}
									if (rowItems.size == 1) {
										Spacer(modifier = Modifier.weight(1f))
									}
								}
							}
						}
					}
				}
			}
		}
	}

	OverlayPanel(title = "LAYOUT CONFIGURATION", icon = Icons.Outlined.DashboardCustomize, accent = KineticSecondary.copy(alpha = 0.2f)) {
		Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			OverlayChoiceButton("HORIZONTAL", Icons.Outlined.ViewColumn, draftLayout == OverlayLayout.HORIZONTAL, modifier = Modifier.weight(1f)) { draftLayout = OverlayLayout.HORIZONTAL }
			OverlayChoiceButton("VERTICAL", Icons.Outlined.ViewAgenda, draftLayout == OverlayLayout.VERTICAL, modifier = Modifier.weight(1f)) { draftLayout = OverlayLayout.VERTICAL }
			OverlayChoiceButton("COMPACT", Icons.Outlined.ViewCompact, draftLayout == OverlayLayout.COMPACT, modifier = Modifier.weight(1f)) { draftLayout = OverlayLayout.COMPACT }
		}
	}

	OverlayPanel(title = "DYNAMIC SCALING", icon = Icons.Outlined.Monitor, accent = KineticPrimary.copy(alpha = 0.2f)) {
		Slider(
			value = draftDensity.ordinal.toFloat(),
			onValueChange = { value ->
				draftDensity = OverlayDensity.entries[value.toInt().coerceIn(0, OverlayDensity.entries.lastIndex)]
			},
			valueRange = 0f..2f,
			steps = 1,
			modifier = Modifier.fillMaxWidth()
		)
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			ScaleChip("SMALL", draftDensity == OverlayDensity.SMALL, modifier = Modifier.weight(1f)) { draftDensity = OverlayDensity.SMALL }
			ScaleChip("MEDIUM", draftDensity == OverlayDensity.MEDIUM, modifier = Modifier.weight(1f)) { draftDensity = OverlayDensity.MEDIUM }
			ScaleChip("LARGE", draftDensity == OverlayDensity.LARGE, modifier = Modifier.weight(1f)) { draftDensity = OverlayDensity.LARGE }
		}
	}

	OverlayPanel(title = "COLOR ENGINE", icon = Icons.Outlined.Palette, accent = KineticTertiary.copy(alpha = 0.2f)) {
		PaletteOption("NEON GREEN", colorEngineSwatch(OverlayColorEngine.NEON_GREEN), selected = draftColorEngine == OverlayColorEngine.NEON_GREEN) { draftColorEngine = OverlayColorEngine.NEON_GREEN }
		PaletteOption("ELECTRIC BLUE", colorEngineSwatch(OverlayColorEngine.ELECTRIC_BLUE), selected = draftColorEngine == OverlayColorEngine.ELECTRIC_BLUE) { draftColorEngine = OverlayColorEngine.ELECTRIC_BLUE }
		PaletteOption(
			label = "RGB GRADIENT",
			swatch = colorEngineSwatch(OverlayColorEngine.RGB_GRADIENT),
			selected = draftColorEngine == OverlayColorEngine.RGB_GRADIENT,
			onClick = { draftColorEngine = OverlayColorEngine.RGB_GRADIENT }
		)

		Spacer(Modifier.height(8.dp))
		Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
			Text("OPACITY", style = MaterialTheme.typography.labelMedium, color = KineticOnSurfaceVariant)
			Text("${(draftOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = KineticPrimary)
		}
		Slider(value = draftOpacity, onValueChange = { draftOpacity = it }, valueRange = 0.3f..1f)
	}

	Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
		ActionButton(text = "RESET DEFAULTS", active = false, modifier = Modifier.weight(1f)) {
			draftLayout = OverlayLayout.HORIZONTAL
			draftDensity = OverlayDensity.MEDIUM
			draftColorEngine = OverlayColorEngine.NEON_GREEN
			draftOpacity = 0.9f
			Toast.makeText(context, "Overlay preview reset to defaults", Toast.LENGTH_SHORT).show()
		}
		ActionButton(text = "APPLY CHANGES", active = true, modifier = Modifier.weight(1f)) {
			onOverlayLayoutChange(draftLayout)
			onOverlayDensityChange(draftDensity)
			onOverlayColorEngineChange(draftColorEngine)
			onOverlayOpacityChange(draftOpacity)
			scope.launch {
				snackbarHostState.showSnackbar("Applied: overlay updated in floating HUD")
			}
		}
	}

	SnackbarHost(hostState = snackbarHostState, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun SettingsTab(
	state: MainUiState,
	onGrantOverlayPermissionClick: () -> Unit,
	onGrantUsageAccessClick: () -> Unit,
	onRequestNotificationPermissionClick: () -> Unit,
	onTelemetryIntervalChange: (Long) -> Unit,
	onOpenPrivacyPolicyClick: () -> Unit,
	onOpenOpenSourceLicensesClick: () -> Unit
) {
	val refreshRateSeconds = state.telemetryIntervalMs / 1000f
	val refreshRateWarning = when {
		refreshRateSeconds <= 0.25f -> "Ultra-fast refresh can increase battery drain and CPU load."
		refreshRateSeconds >= 3.5f -> "Slow refresh may delay metric updates while gaming."
		else -> null
	}
	val warningColor = when {
		refreshRateSeconds <= 0.25f -> Color(0xFFFFB74D)
		refreshRateSeconds >= 3.5f -> Color(0xFFFF8A80)
		else -> KineticOnSurfaceVariant
	}

	Text("CONFIGURATION / SYSTEM", color = KineticPrimary.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
	Text("SETTINGS", color = KineticOnSurface, style = MaterialTheme.typography.headlineSmall)

	Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		Box(modifier = Modifier.width(3.dp).height(16.dp).background(KineticSecondary))
		Text("PERMISSIONS", color = KineticOnSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.titleSmall)
	}

	PermissionCard(
		title = "Draw Over Apps",
		description = "Required for real-time HUD overlays during gameplay sessions.",
		isGranted = state.canDrawOverlay,
		accent = KineticPrimary,
		icon = Icons.Outlined.Layers,
		onClick = onGrantOverlayPermissionClick
	)
	PermissionCard(
		title = "Usage Stats",
		description = "Needed to track per-app performance and optimization logs.",
		isGranted = state.hasUsageStatsAccess,
		accent = Color(0xFFFF7351),
		icon = Icons.Outlined.BarChart,
		onClick = onGrantUsageAccessClick
	)
	PermissionCard(
		title = "Notifications",
		description = "Lets GamePulse show quick controls while overlay is running.",
		isGranted = state.hasNotificationPermission,
		accent = KineticSecondary,
		icon = Icons.Outlined.Settings,
		onClick = onRequestNotificationPermissionClick
	)

	OverlayPanel(title = "DISPLAY", icon = Icons.Outlined.Monitor, accent = KineticSecondary.copy(alpha = 0.2f)) {
		Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
			Column {
				Text("Refresh Rate", color = KineticOnSurface, style = MaterialTheme.typography.titleSmall)
				Text("Telemetry update frequency (0.1s to 5.0s)", color = KineticOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
			}
			Text("${"%.1f".format(refreshRateSeconds)}s", color = KineticPrimary, style = MaterialTheme.typography.titleMedium)
		}
		Spacer(Modifier.height(10.dp))
		Slider(
			value = refreshRateSeconds,
			onValueChange = { value ->
				val snapped = (value * 10f).roundToInt() / 10f
				onTelemetryIntervalChange((snapped * 1_000f).toLong())
			},
			valueRange = 0.1f..5f,
			steps = 48
		)
		Text(
			text = refreshRateWarning ?: "Recommended: 0.5s for responsive updates.",
			color = warningColor,
			style = MaterialTheme.typography.bodySmall
		)
	}

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(18.dp))
			.background(KineticSurfaceLowest)
			.border(1.dp, Color(0x1345484F), RoundedCornerShape(18.dp))
			.padding(horizontal = 32.dp, vertical = 32.dp),
		contentAlignment = Alignment.Center
	) {
		Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Box(
				modifier = Modifier
					.size(68.dp)
					.clip(RoundedCornerShape(14.dp))
					.background(KineticSurfaceVariant),
				contentAlignment = Alignment.Center
			) {
				Icon(Icons.Outlined.DeveloperBoard, contentDescription = null, tint = KineticPrimary, modifier = Modifier.size(30.dp))
			}
			Text("GamePulse", color = Color(0xFF39FF14), style = MaterialTheme.typography.titleLarge)
			Text("Version 1.0.0", color = KineticOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
			Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(top = 6.dp)) {
				Text(
					text = "PRIVACY POLICY",
					color = KineticSecondary,
					style = MaterialTheme.typography.labelMedium,
					modifier = Modifier.pressFeedbackClickable { onOpenPrivacyPolicyClick() }
				)
				Text(
					text = "OPEN SOURCE LICENSES",
					color = KineticTertiary,
					style = MaterialTheme.typography.labelMedium,
					modifier = Modifier.pressFeedbackClickable { onOpenOpenSourceLicensesClick() }
				)
			}
		}
	}
}

private enum class LegalDocumentType {
	PRIVACY,
	LICENSES
}

private data class LegalSection(
	val title: String,
	val body: String,
	val highlights: List<String>
)

@Composable
private fun LegalDocumentScreen(
	documentType: LegalDocumentType,
	onBack: () -> Unit
) {
	val title = if (documentType == LegalDocumentType.PRIVACY) {
		"PRIVACY POLICY"
	} else {
		"OPEN SOURCE LICENSES"
	}

	val subtitle = if (documentType == LegalDocumentType.PRIVACY) {
		"How GamePulse collects, uses, and protects data"
	} else {
		"Third-party components and license terms used in GamePulse"
	}

	val sections = if (documentType == LegalDocumentType.PRIVACY) {
		privacyPolicySections()
	} else {
		openSourceLicenseSections()
	}

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(18.dp))
			.background(KineticSurfaceLowest)
			.border(1.dp, Color(0x2245484F), RoundedCornerShape(18.dp))
			.padding(20.dp)
	) {
		Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.CenterVertically
			) {
				Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
					Text(title, color = KineticPrimary, style = MaterialTheme.typography.titleMedium)
					Text(subtitle, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
				}
				Text(
					text = "CLOSE",
					color = KineticSecondary,
					style = MaterialTheme.typography.labelLarge,
					modifier = Modifier
						.clip(RoundedCornerShape(50))
						.background(KineticSecondary.copy(alpha = 0.12f))
						.border(1.dp, KineticSecondary.copy(alpha = 0.35f), RoundedCornerShape(50))
						.pressFeedbackClickable { onBack() }
						.padding(horizontal = 12.dp, vertical = 6.dp)
				)
			}

			sections.forEach { section ->
				LegalSectionCard(section = section)
			}
		}
	}
}

@Composable
private fun LegalSectionCard(section: LegalSection) {
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(12.dp))
			.background(KineticSurface)
			.border(1.dp, Color(0x1845484F), RoundedCornerShape(12.dp))
			.padding(14.dp)
	) {
		Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Text(section.title, color = KineticOnSurface, style = MaterialTheme.typography.titleSmall)
			Text(
				text = highlightImportantWords(section.body, section.highlights),
				color = KineticOnSurfaceVariant,
				style = MaterialTheme.typography.bodySmall
			)
		}
	}
}

private fun highlightImportantWords(text: String, highlights: List<String>): AnnotatedString {
	if (highlights.isEmpty()) {
		return AnnotatedString(text)
	}

	val pattern = highlights.joinToString("|") { Regex.escape(it) }
	val regex = Regex(pattern, RegexOption.IGNORE_CASE)

	return buildAnnotatedString {
		var cursor = 0
		regex.findAll(text).forEach { match ->
			append(text.substring(cursor, match.range.first))
			withStyle(
				style = SpanStyle(
					fontWeight = FontWeight.SemiBold,
					color = KineticPrimary
				)
			) {
				append(text.substring(match.range.first, match.range.last + 1))
			}
			cursor = match.range.last + 1
		}

		if (cursor < text.length) {
			append(text.substring(cursor))
		}
	}
}

private fun privacyPolicySections(): List<LegalSection> {
	return listOf(
		LegalSection(
			title = "1. Scope",
			body = "This Privacy Policy applies to the GamePulse Android app. By using GamePulse, you agree to this policy. If you do not agree, stop using the app.",
			highlights = listOf("Privacy Policy", "GamePulse", "agree")
		),
		LegalSection(
			title = "2. Data We Access",
			body = "GamePulse accesses only the minimum device data required for core features: overlay permission status, usage stats access, notification permission state, and on-device performance telemetry such as FPS estimate, CPU, RAM, battery level, battery temperature, and network latency.",
			highlights = listOf("minimum", "overlay permission", "usage stats", "notification permission", "on-device", "FPS", "CPU", "RAM", "battery", "network latency")
		),
		LegalSection(
			title = "3. What We Do Not Collect",
			body = "GamePulse does not collect personal identity data such as name, email, phone number, contacts, messages, photos, microphone content, or precise location. GamePulse does not read app content from other apps.",
			highlights = listOf("does not collect", "personal identity", "name", "email", "phone number", "contacts", "photos", "precise location")
		),
		LegalSection(
			title = "4. Storage and Retention",
			body = "Settings and selected overlay configuration are stored locally on your device using DataStore preferences. Telemetry samples are processed in memory for live HUD display and are not uploaded by default.",
			highlights = listOf("stored locally", "DataStore", "in memory", "not uploaded")
		),
		LegalSection(
			title = "5. How Data Is Used",
			body = "The accessed data is used only to run overlays, render live metrics, optimize update intervals, and support gaming mode behavior. Data is used strictly for app functionality and debugging of your local session.",
			highlights = listOf("only", "run overlays", "live metrics", "app functionality", "local session")
		),
		LegalSection(
			title = "6. Sharing and Third Parties",
			body = "GamePulse does not sell, rent, or share your telemetry as personal data with advertisers. No analytics SDK is bundled by default in this build.",
			highlights = listOf("does not sell", "does not share", "advertisers", "No analytics SDK")
		),
		LegalSection(
			title = "7. Security",
			body = "GamePulse follows least-privilege principles and requests only runtime permissions required for feature execution. You can revoke permissions anytime from Android settings.",
			highlights = listOf("least-privilege", "runtime permissions", "revoke permissions")
		),
		LegalSection(
			title = "8. Your Controls",
			body = "You can stop overlays, disable gaming mode, reset settings, and uninstall the app at any time. Uninstalling removes app-local stored preferences from your device.",
			highlights = listOf("stop overlays", "disable gaming mode", "reset settings", "uninstall")
		),
		LegalSection(
			title = "9. Policy Updates",
			body = "This policy may be updated to reflect feature or legal changes. Updated terms are shown in-app in this Privacy Policy section.",
			highlights = listOf("updated", "in-app")
		)
	)
}

private fun openSourceLicenseSections(): List<LegalSection> {
	return listOf(
		LegalSection(
			title = "License Overview",
			body = "GamePulse includes open-source libraries. Each library remains the property of its respective authors and is used under its original license terms.",
			highlights = listOf("open-source", "original license terms")
		),
		LegalSection(
			title = "AndroidX Core KTX",
			body = "Group: androidx.core:core-ktx. License: Apache License 2.0. Purpose: Android Kotlin extensions and compatibility helpers used across the app.",
			highlights = listOf("androidx.core:core-ktx", "Apache License 2.0")
		),
		LegalSection(
			title = "Jetpack Compose UI + Material3",
			body = "Groups: androidx.compose.* and androidx.compose.material3:material3. License: Apache License 2.0. Purpose: declarative UI engine, components, and design system used for GamePulse screens.",
			highlights = listOf("androidx.compose", "material3", "Apache License 2.0")
		),
		LegalSection(
			title = "Compose Material Icons Extended",
			body = "Group: androidx.compose.material:material-icons-extended. License: Apache License 2.0. Purpose: icon assets used in tabs, permission cards, and status UI.",
			highlights = listOf("material-icons-extended", "Apache License 2.0")
		),
		LegalSection(
			title = "Lifecycle ViewModel + Runtime",
			body = "Groups: androidx.lifecycle:lifecycle-viewmodel-ktx and lifecycle-runtime-ktx. License: Apache License 2.0. Purpose: state management and lifecycle-safe updates.",
			highlights = listOf("lifecycle-viewmodel-ktx", "lifecycle-runtime-ktx", "Apache License 2.0")
		),
		LegalSection(
			title = "Kotlin Coroutines",
			body = "Group: org.jetbrains.kotlinx:kotlinx-coroutines-android. License: Apache License 2.0. Purpose: asynchronous telemetry and background monitoring.",
			highlights = listOf("kotlinx-coroutines-android", "Apache License 2.0")
		),
		LegalSection(
			title = "AndroidX DataStore Preferences",
			body = "Group: androidx.datastore:datastore-preferences. License: Apache License 2.0. Purpose: local persistence for user overlay settings.",
			highlights = listOf("datastore-preferences", "Apache License 2.0")
		),
		LegalSection(
			title = "Warranty Notice",
			body = "Open-source components are provided on an AS IS basis under their respective licenses, without warranties unless required by law.",
			highlights = listOf("AS IS", "without warranties")
		)
	)
}

@Composable
private fun BottomNavBar(currentTab: AppTab, onTabSelected: (AppTab) -> Unit) {
	val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.height(80.dp + navBottom)
			.background(Color(0xF210131A))
			.border(1.dp, Color(0x1A39FF14), RoundedCornerShape(0.dp))
			.padding(top = 8.dp, bottom = navBottom),
		horizontalArrangement = Arrangement.SpaceEvenly,
		verticalAlignment = Alignment.CenterVertically
	) {
		AppTab.entries.forEach { tab ->
			val selected = tab == currentTab
			Column(
				horizontalAlignment = Alignment.CenterHorizontally,
				modifier = Modifier
					.clip(RoundedCornerShape(10.dp))
					.pressFeedbackClickable { onTabSelected(tab) }
					.padding(horizontal = 14.dp, vertical = 4.dp)
			) {
				Icon(tab.icon, contentDescription = tab.label, tint = if (selected) Color(0xFF39FF14) else Color(0x66ECEDF6))
				Text(
					text = tab.label,
					style = MaterialTheme.typography.labelMedium,
					color = if (selected) Color(0xFF39FF14) else Color(0x66ECEDF6)
				)
				Spacer(Modifier.height(2.dp))
				Box(
					modifier = Modifier
						.size(4.dp)
						.clip(CircleShape)
						.background(if (selected) Color(0xFF39FF14) else Color.Transparent)
				)
			}
		}
	}
}

@Composable
private fun NeonButton(text: String, glow: Float, onClick: () -> Unit) {
	val interaction = remember { MutableInteractionSource() }
	val pressed by interaction.collectIsPressedAsState()
	val softHaptic = rememberSoftHapticPerformer()
	val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "button-scale")

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(72.dp)
			.scale(scale)
			.clip(RoundedCornerShape(8.dp))
			.background(
				Brush.horizontalGradient(
					colors = listOf(KineticPrimary, KineticPrimaryContainer)
				)
			)
			.border(1.dp, Color(0x660D6100), RoundedCornerShape(8.dp))
			.clickable(
				interactionSource = interaction,
				indication = null
			) {
				softHaptic()
				onClick()
			}
			.alpha(0.9f + glow * 0.1f),
		contentAlignment = Alignment.Center
	) {
		Text(text = text, color = Color(0xFF0D6100), style = MaterialTheme.typography.titleMedium)
	}
}

@Composable
private fun MetricCard(
	title: String,
	value: String,
	unit: String,
	accent: Color,
	progress: Float,
	modifier: Modifier = Modifier
) {
	Box(
		modifier = modifier
			.height(128.dp)
			.clip(RoundedCornerShape(2.dp))
			.background(KineticSurfaceLow)
			.border(1.dp, Color(0x0FECEDF6), RoundedCornerShape(2.dp))
	) {
		Box(
			modifier = Modifier
				.align(Alignment.CenterStart)
				.width(2.dp)
				.height(128.dp)
				.background(accent)
		)
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = 20.dp, vertical = 20.dp),
			verticalArrangement = Arrangement.SpaceBetween
		) {
			Text(title, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
			Row(verticalAlignment = Alignment.Bottom) {
				Text(value, color = KineticOnSurface, style = MaterialTheme.typography.titleLarge)
				Spacer(Modifier.width(4.dp))
				Text(unit, color = accent, style = MaterialTheme.typography.labelLarge)
			}
			Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(KineticSurfaceVariant)) {
				Box(modifier = Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(4.dp).background(accent))
			}
		}
	}
}

@Composable
private fun ActionCard(
	icon: ImageVector,
	iconTint: Color,
	title: String,
	subtitle: String,
	onClick: (() -> Unit)? = null,
	trailing: @Composable () -> Unit
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(8.dp))
			.background(KineticSurface)
			.pressFeedbackClickable(enabled = onClick != null) { onClick?.invoke() }
			.padding(horizontal = 24.dp, vertical = 24.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically
	) {
		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
			Box(
				modifier = Modifier
					.size(48.dp)
					.clip(RoundedCornerShape(6.dp))
					.background(iconTint.copy(alpha = 0.16f)),
				contentAlignment = Alignment.Center
			) {
				Icon(icon, contentDescription = null, tint = iconTint)
			}
			Column {
				Text(title, color = KineticOnSurface, style = MaterialTheme.typography.titleSmall)
				Text(subtitle, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
			}
		}
		trailing()
	}
}

@Composable
private fun TogglePill(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
	val bias by animateFloatAsState(if (checked) 1f else 0f, label = "toggle")
	val interaction = remember { MutableInteractionSource() }
	val pressed by interaction.collectIsPressedAsState()
	val softHaptic = rememberSoftHapticPerformer()
	val trackColor by animateColorAsState(
		targetValue = if (checked) Color(0x5539FF14) else KineticSurfaceVariant,
		animationSpec = tween(durationMillis = 180),
		label = "toggle-track"
	)
	val thumbColor by animateColorAsState(
		targetValue = if (checked) KineticPrimary else Color(0xFFB3BAC9),
		animationSpec = tween(durationMillis = 180),
		label = "toggle-thumb"
	)
	val thumbScale by animateFloatAsState(
		targetValue = if (pressed) 0.92f else 1f,
		animationSpec = tween(durationMillis = 120),
		label = "toggle-thumb-scale"
	)
	val thumbOffset by animateDpAsState(
		targetValue = (24f * bias).dp,
		animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
		label = "toggle-thumb-offset"
	)

	Box(
		modifier = Modifier
			.width(52.dp)
			.height(28.dp)
			.clip(CircleShape)
			.background(trackColor)
			.clickable(interactionSource = interaction, indication = null) {
				softHaptic()
				onCheckedChange(!checked)
			}
			.padding(4.dp)
	) {
		Box(
			modifier = Modifier
				.align(Alignment.CenterStart)
				.offset(x = thumbOffset)
				.size(20.dp)
				.scale(thumbScale)
				.clip(CircleShape)
				.background(thumbColor)
		)
	}
}

@Composable
private fun StatusDotLabel(dotColor: Color, label: String) {
	Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
		Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
		Text(text = label, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
	}
}

@Composable
private fun MetricToggleCard(item: MetricToggleUi, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
	val interaction = remember { MutableInteractionSource() }
	val pressed by interaction.collectIsPressedAsState()
	val softHaptic = rememberSoftHapticPerformer()
	val cardScale by animateFloatAsState(
		targetValue = if (pressed) 0.988f else 1f,
		animationSpec = tween(durationMillis = 130),
		label = "metric-card-scale"
	)
	val borderColor by animateColorAsState(
		targetValue = if (checked) item.accent.copy(alpha = 0.48f) else Color(0x0FECEDF6),
		animationSpec = tween(durationMillis = 220),
		label = "metric-card-border"
	)
	val cardBackground by animateColorAsState(
		targetValue = if (checked) KineticSurfaceHigh else KineticSurface,
		animationSpec = tween(durationMillis = 220),
		label = "metric-card-bg"
	)

	Row(
		modifier = Modifier
			.fillMaxWidth()
			.scale(cardScale)
			.clip(RoundedCornerShape(7.dp))
			.background(cardBackground)
			.border(1.dp, borderColor, RoundedCornerShape(7.dp))
			.clickable(interactionSource = interaction, indication = null) {
				softHaptic()
				onCheckedChange(!checked)
			}
			.padding(horizontal = 12.dp, vertical = 14.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically
	) {
		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			Box(
				modifier = Modifier
					.size(32.dp)
					.clip(RoundedCornerShape(6.dp))
					.background(item.accent.copy(alpha = 0.14f)),
				contentAlignment = Alignment.Center
			) {
				Icon(item.icon, contentDescription = null, tint = item.accent, modifier = Modifier.size(18.dp))
			}
			Column {
				Text(item.overline, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
				Text(item.title, color = KineticOnSurface, style = MaterialTheme.typography.titleSmall)
			}
		}
		TogglePill(checked = checked, onCheckedChange = onCheckedChange)
	}
}

@Composable
private fun TelemetryPreviewCard(state: MainUiState) {
	val pulse = rememberInfiniteTransition(label = "preview-live-pulse")
	val liveAlpha by pulse.animateFloat(
		initialValue = 0.45f,
		targetValue = 1f,
		animationSpec = infiniteRepeatable(tween(durationMillis = 900), RepeatMode.Reverse),
		label = "live-indicator"
	)

	val metrics = remember(
		state.selectedMetrics,
		state.telemetrySnapshot,
		state.latestPingMs,
		state.latestJitterMs
	) {
		buildPreviewMetrics(state)
	}

	Column(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(14.dp))
			.background(KineticSurfaceLowest)
			.border(1.dp, Color(0x1A39FF14), RoundedCornerShape(14.dp))
			.padding(14.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp)
	) {
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.SpaceBetween,
			verticalAlignment = Alignment.CenterVertically
		) {
			Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text("TELEMETRY PREVIEW", color = KineticOnSurface, style = MaterialTheme.typography.titleMedium)
				Text(
					text = state.selectedProfile.title.uppercase(),
					color = KineticOnSurfaceVariant,
					style = MaterialTheme.typography.labelMedium
				)
			}
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				modifier = Modifier
					.clip(RoundedCornerShape(50))
					.background(KineticPrimary.copy(alpha = 0.12f))
					.border(1.dp, KineticPrimary.copy(alpha = 0.45f), RoundedCornerShape(50))
					.padding(horizontal = 10.dp, vertical = 5.dp)
			) {
				Box(
					modifier = Modifier
						.size(6.dp)
						.clip(CircleShape)
						.background(KineticPrimary.copy(alpha = liveAlpha))
				)
				Text("LIVE", color = KineticPrimary, style = MaterialTheme.typography.labelMedium)
			}
		}

		if (metrics.isEmpty()) {
			Text(
				text = "Enable at least one telemetry sensor to preview the in-game HUD.",
				color = KineticOnSurfaceVariant,
				style = MaterialTheme.typography.bodyMedium
			)
		} else {
			metrics.chunked(2).forEach { rowItems ->
				Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
					rowItems.forEach { item ->
						PreviewMetricChip(
							label = item.label,
							value = item.value,
							accent = item.accent,
							modifier = Modifier.weight(1f)
						)
					}
					if (rowItems.size == 1) {
						Spacer(modifier = Modifier.weight(1f))
					}
				}
			}
		}
	}
}

@Composable
private fun PreviewMetricChip(
	label: String,
	value: String,
	accent: Color,
	modifier: Modifier = Modifier
) {
	Column(
		modifier = modifier
			.clip(RoundedCornerShape(10.dp))
			.background(KineticSurface)
			.border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
			.padding(horizontal = 12.dp, vertical = 10.dp),
		verticalArrangement = Arrangement.spacedBy(4.dp)
	) {
		Text(text = label, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.labelSmall)
		Text(text = value, color = KineticOnSurface, style = MaterialTheme.typography.titleMedium)
	}
}

private data class PreviewMetricUi(
	val label: String,
	val value: String,
	val accent: Color
)

private fun buildPreviewMetrics(state: MainUiState): List<PreviewMetricUi> {
	val snapshot = state.telemetrySnapshot
	val orderedMetrics = listOf(
		OverlayMetric.FPS,
		OverlayMetric.CPU,
		OverlayMetric.TEMPERATURE,
		OverlayMetric.RAM,
		OverlayMetric.BATTERY,
		OverlayMetric.CHARGING
	)

	return orderedMetrics
		.filter { it in state.selectedMetrics }
		.map { metric ->
			when (metric) {
				OverlayMetric.FPS -> PreviewMetricUi(
					label = "FPS",
					value = snapshot?.fps?.let { String.format("%.1f", it) } ?: "--",
					accent = KineticPrimary
				)

				OverlayMetric.CPU -> PreviewMetricUi(
					label = "CPU",
					value = buildString {
						append(snapshot?.cpuUsagePercent?.let { "$it%" } ?: "--")
						snapshot?.gpuUsagePercent?.let { append("  |  GPU $it%") }
					},
					accent = Color(0xFFA9ABB3)
				)

				OverlayMetric.TEMPERATURE -> PreviewMetricUi(
					label = "GPU THERMALS",
					value = buildString {
						val gpuTemp = snapshot?.gpuTempC?.let { "GPU ${it.toInt()}C" }
						val cpuTemp = snapshot?.cpuTempC?.let { "CPU ${it.toInt()}C" }
						val batTemp = snapshot?.batteryTempC?.let { "BAT ${it.toInt()}C" }

						val parts = listOfNotNull(gpuTemp, cpuTemp, batTemp)
						append(if (parts.isNotEmpty()) parts.joinToString("  |  ") else "--")
					},
					accent = KineticPrimary
				)

				OverlayMetric.RAM -> {
					val usedGb = snapshot?.ramUsedMb?.div(1024f)
					val totalGb = snapshot?.ramTotalMb?.div(1024f)
					PreviewMetricUi(
						label = "RAM",
						value = if (usedGb != null && totalGb != null && totalGb > 0f) {
							"${"%.1f".format(usedGb)} / ${"%.1f".format(totalGb)} GB"
						} else {
							"--"
						},
						accent = Color(0xFFA9ABB3)
					)
				}

				OverlayMetric.BATTERY -> PreviewMetricUi(
					label = "BATTERY",
					value = buildString {
						append(snapshot?.batteryLevelPercent?.let { "$it%" } ?: "--")
						snapshot?.batteryCurrentMa?.let { append("  |  ${it}mA") }
					},
					accent = KineticSecondary
				)

				OverlayMetric.CHARGING -> {
					val pingText = state.latestPingMs?.let { "$it ms" } ?: "--"
					val jitterText = state.latestJitterMs?.let { "$it ms" } ?: "--"
					PreviewMetricUi(
						label = "PING / JITTER",
						value = "$pingText / $jitterText",
						accent = KineticTertiary
					)
				}
			}
		}
}

@Composable
private fun ProfileCard(
	icon: ImageVector,
	iconTint: Color,
	border: Color,
	title: String,
	subtitle: String,
	chips: List<String>,
	isActive: Boolean,
	onClick: () -> Unit,
	activeLabel: String? = null
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(8.dp))
			.background(KineticSurfaceLow)
			.border(1.dp, border.copy(alpha = if (isActive) 0.75f else 0.35f), RoundedCornerShape(8.dp))
			.pressFeedbackClickable { onClick() }
			.padding(12.dp),
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			modifier = Modifier
				.size(44.dp)
				.clip(RoundedCornerShape(6.dp))
				.background(iconTint.copy(alpha = 0.16f)),
			contentAlignment = Alignment.Center
		) {
			Icon(icon, contentDescription = null, tint = iconTint)
		}
		Column(modifier = Modifier.weight(1f)) {
			Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
				Text(title, color = KineticOnSurface, style = MaterialTheme.typography.titleSmall)
				if (activeLabel != null && isActive) {
					Text(
						activeLabel,
						style = MaterialTheme.typography.labelSmall,
						color = KineticSecondary,
						modifier = Modifier
							.clip(RoundedCornerShape(4.dp))
							.background(Color(0x2200E3FD))
							.padding(horizontal = 6.dp, vertical = 2.dp)
					)
				}
			}
			Text(subtitle, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
		}
		Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
			chips.forEach {
				Text(
					text = it,
					color = KineticOnSurface,
					style = MaterialTheme.typography.labelSmall,
					modifier = Modifier
						.clip(RoundedCornerShape(4.dp))
						.background(KineticSurfaceVariant)
						.padding(horizontal = 6.dp, vertical = 3.dp)
				)
			}
		}
	}
}

@Composable
private fun OverlayPanel(title: String, icon: ImageVector, accent: Color, content: @Composable ColumnScope.() -> Unit) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(12.dp))
			.background(KineticSurface)
			.border(1.dp, accent, RoundedCornerShape(12.dp))
			.padding(14.dp),
		verticalArrangement = Arrangement.spacedBy(10.dp),
		content = {
			Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				Icon(icon, contentDescription = null, tint = KineticOnSurfaceVariant, modifier = Modifier.size(16.dp))
				Text(title, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.labelLarge)
			}
			content()
		}
	)
}

@Composable
private fun OverlayChoiceButton(
	title: String,
	icon: ImageVector,
	selected: Boolean,
	modifier: Modifier = Modifier,
	onClick: () -> Unit
) {
	Column(
		modifier = modifier
			.clip(RoundedCornerShape(2.dp))
			.background(if (selected) KineticSurfaceHigh else KineticSurfaceLow)
			.border(
				width = if (selected) 1.dp else 0.dp,
				color = if (selected) KineticSecondary else Color.Transparent,
				shape = RoundedCornerShape(2.dp)
			)
			.pressFeedbackClickable { onClick() }
			.padding(vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp)
	) {
		Icon(icon, contentDescription = null, tint = if (selected) KineticOnSurface else KineticOnSurfaceVariant)
		Text(title, color = if (selected) KineticOnSurface else KineticOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
	}
}

@Composable
private fun PaletteOption(label: String, swatch: Color, selected: Boolean, onClick: () -> Unit) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(4.dp))
			.background(if (selected) KineticSurfaceHigh else KineticSurfaceLow)
			.border(1.dp, if (selected) swatch.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(4.dp))
			.pressFeedbackClickable { onClick() }
			.padding(horizontal = 12.dp, vertical = 10.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(label, color = if (selected) swatch else KineticOnSurfaceVariant, style = MaterialTheme.typography.labelLarge)
		Box(modifier = Modifier.size(18.dp).clip(RoundedCornerShape(2.dp)).background(swatch))
	}
}

@Composable
private fun ScaleChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
	Box(
		modifier = modifier
			.clip(RoundedCornerShape(2.dp))
			.background(if (selected) KineticPrimary else KineticSurfaceLowest)
			.pressFeedbackClickable { onClick() }
			.padding(horizontal = 14.dp, vertical = 8.dp)
	) {
		Text(
			text = text,
			color = if (selected) Color(0xFF0D6100) else KineticOnSurfaceVariant,
			style = MaterialTheme.typography.labelLarge
		)
	}
}

@Composable
private fun ActionButton(text: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
	val bgBrush = if (active) {
		Brush.horizontalGradient(listOf(KineticPrimary, KineticPrimaryContainer))
	} else {
		Brush.horizontalGradient(listOf(KineticSurfaceHigh, KineticSurfaceHigh))
	}

	Box(
		modifier = modifier
			.height(56.dp)
			.clip(RoundedCornerShape(2.dp))
			.background(bgBrush)
			.pressFeedbackClickable { onClick() },
		contentAlignment = Alignment.Center
	) {
		Text(
			text = text,
			color = if (active) Color(0xFF0D6100) else KineticOnSurface,
			style = MaterialTheme.typography.labelLarge,
			textAlign = TextAlign.Center
		)
	}
}

@Composable
private fun MiniLiveMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
	Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
		Text(label, color = color, style = MaterialTheme.typography.labelSmall)
		Text(value, color = KineticOnSurface, style = MaterialTheme.typography.titleMedium)
	}
}

private fun colorEngineSwatch(colorEngine: OverlayColorEngine): Color {
	return when (colorEngine) {
		OverlayColorEngine.NEON_GREEN -> KineticPrimary
		OverlayColorEngine.ELECTRIC_BLUE -> KineticSecondary
		OverlayColorEngine.RGB_GRADIENT -> Color(0xFF78FFF7)
	}
}

@Composable
private fun PermissionCard(
	title: String,
	description: String,
	isGranted: Boolean,
	accent: Color,
	icon: ImageVector,
	onClick: () -> Unit
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(8.dp))
			.background(KineticSurface)
			.border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
			.pressFeedbackClickable { onClick() }
			.padding(14.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.Top
	) {
		Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(top = 2.dp))
			Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text(title, color = KineticOnSurface, style = MaterialTheme.typography.titleSmall)
				Text(description, color = KineticOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
			}
		}
		Text(
			text = if (isGranted) "GRANTED" else "PENDING",
			color = accent,
			style = MaterialTheme.typography.labelMedium,
			modifier = Modifier
				.clip(RoundedCornerShape(50))
				.background(accent.copy(alpha = 0.08f))
				.border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50))
				.padding(horizontal = 9.dp, vertical = 4.dp)
		)
	}
}

private data class MetricToggleUi(
	val metric: OverlayMetric,
	val overline: String,
	val title: String,
	val accent: Color,
	val icon: ImageVector
)

private enum class AppTab(val label: String, val icon: ImageVector) {
	Home("HOME", Icons.Outlined.GridView),
	Stats("STATS", Icons.Outlined.Insights),
	Overlay("OVERLAY", Icons.Outlined.Layers),
	Settings("SETTINGS", Icons.Outlined.Settings)
}
