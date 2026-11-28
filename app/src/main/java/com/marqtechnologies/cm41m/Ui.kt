package com.marqtechnologies.cm41m

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// ------------------------------------------------------------------ button layout
// ids are the SAME as the original app (0..13). Rename labels here if you like.

private data class Axis(val label: String, val upId: Int, val downId: Int)
private data class Extra(val label: String, val id: Int, val icon: ImageVector, val critical: Boolean)

private val axes = listOf(
    Axis("Back", 0, 1),
    Axis("Knee", 2, 3),
    Axis("Auto", 4, 5),
    Axis("Height", 6, 7),
    Axis("Trend", 8, 9),
)

private val extras = listOf(
    Extra("Floor Light", 10, Icons.Filled.Lightbulb, false),
    Extra("Shock", 11, Icons.Filled.FlashOn, true),
    Extra("Chair", 12, Icons.Filled.EventSeat, false),
    Extra("CPR", 13, Icons.Filled.Favorite, true),
)

// ------------------------------------------------------------------ root

@Composable
fun AppRoot(vm: RemoteViewModel, onPickBluetooth: () -> Unit) {
    val mode = vm.mode
    BackHandler(enabled = mode != null) { vm.disconnect() }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (mode == null) {
                HomeScreen(
                    notice = vm.notice,
                    onWifi = { vm.select(RemoteController.Mode.WIFI) },
                    onBluetooth = onPickBluetooth,
                )
            } else {
                ControlScreen(controller = vm.controller, mode = mode, onBack = { vm.disconnect() })
            }
        }
    }
}

// ------------------------------------------------------------------ home

@Composable
private fun HomeScreen(notice: String?, onWifi: () -> Unit, onBluetooth: () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.marq_logo),
            contentDescription = "Marq Technologies",
            modifier = Modifier.height(72.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "MARQ TECHNOLOGIES",
            color = Brand.Bronze,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
        )
        Text(
            text = "Smart Motion. Smooth Movement. Better Life.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(40.dp))
        Text(
            text = "CM41M Remote",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Choose how to connect to your control box",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        ModeCard(
            icon = Icons.Filled.Wifi,
            title = "Wi-Fi",
            subtitle = "Join the controller's Wi-Fi network in your phone settings first, then tap here.",
            onClick = onWifi,
        )
        Spacer(Modifier.height(14.dp))
        ModeCard(
            icon = Icons.Filled.Bluetooth,
            title = "Bluetooth",
            subtitle = "Pair with ${Protocol.BT_DEVICE_NAME} in your phone's Bluetooth settings first, then tap here.",
            onClick = onBluetooth,
        )
        if (notice != null) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = notice,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ModeCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Brand.Green),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ------------------------------------------------------------------ control

@Composable
private fun ControlScreen(controller: RemoteController, mode: RemoteController.Mode, onBack: () -> Unit) {
    val status by controller.status.collectAsStateWithLifecycle()
    KeepScreenOn()

    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
        TopBar(mode = mode, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StatusCard(status = status, onRetry = { controller.retry() })

            SectionCard(title = "Positioning") {
                axes.forEach { axis -> AxisRow(axis, controller) }
            }

            SectionCard(title = "Extras") {
                extras.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { extra ->
                            ExtraTile(Modifier.weight(1f), extra, controller)
                        }
                    }
                }
            }

            Text(
                text = "Press and hold to move. Let go to stop. One button works at a time.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun TopBar(mode: RemoteController.Mode, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text(
            text = "CM41M Remote",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Brand.Green)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (mode == RemoteController.Mode.WIFI) Icons.Filled.Wifi else Icons.Filled.Bluetooth,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (mode == RemoteController.Mode.WIFI) "Wi-Fi" else "Bluetooth",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
private fun StatusCard(status: RemoteController.Status, onRetry: () -> Unit) {
    val tint = when (status.link) {
        RemoteController.Link.CONNECTED -> Brand.Green
        RemoteController.Link.CONNECTING -> Brand.Amber
        RemoteController.Link.FAILED -> Brand.Danger
        RemoteController.Link.IDLE -> Brand.Muted
    }
    val showRetry = status.link == RemoteController.Link.FAILED || status.link == RemoteController.Link.IDLE
    Surface(shape = RoundedCornerShape(20.dp), color = tint.copy(alpha = 0.12f)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(tint))
            Spacer(Modifier.width(12.dp))
            Text(
                text = status.message,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (showRetry) {
                TextButton(onClick = onRetry) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title.uppercase(),
                color = Brand.Bronze,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
            content()
        }
    }
}

@Composable
private fun AxisRow(axis: Axis, controller: RemoteController) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = axis.label,
            modifier = Modifier.width(64.dp),
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
        )
        ArrowButton(Modifier.weight(1f), Icons.Filled.KeyboardArrowUp, "Up", axis.upId, controller)
        ArrowButton(Modifier.weight(1f), Icons.Filled.KeyboardArrowDown, "Down", axis.downId, controller)
    }
}

@Composable
private fun ArrowButton(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    id: Int,
    controller: RemoteController,
) {
    HoldButton(
        modifier = modifier.height(60.dp),
        container = MaterialTheme.colorScheme.surfaceVariant,
        pressedContainer = Brand.Green,
        contentColor = Brand.Green,
        pressedContentColor = Color.White,
        onPress = { controller.press(id) },
        onRelease = { controller.release(id) },
    ) { tint ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = tint, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ExtraTile(modifier: Modifier, extra: Extra, controller: RemoteController) {
    val container = if (extra.critical) Brand.DangerSoft else MaterialTheme.colorScheme.surfaceVariant
    val pressedContainer = if (extra.critical) Brand.Danger else Brand.Green
    val content = if (extra.critical) Brand.Danger else Brand.Green
    HoldButton(
        modifier = modifier.height(84.dp),
        container = container,
        pressedContainer = pressedContainer,
        contentColor = content,
        pressedContentColor = Color.White,
        onPress = { controller.press(extra.id) },
        onRelease = { controller.release(extra.id) },
    ) { tint ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(extra.icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(4.dp))
            Text(extra.label, color = tint, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
    }
}

// ------------------------------------------------------------------ press-and-hold button

/**
 * Calls [onPress] when a finger goes down and [onRelease] when it lifts, is cancelled
 * (e.g. the user starts scrolling) or the button leaves the screen. If [onPress] returns
 * false (another button is already held) nothing happens and no release is sent.
 */
@Composable
private fun HoldButton(
    modifier: Modifier,
    container: Color,
    pressedContainer: Color,
    contentColor: Color,
    pressedContentColor: Color,
    onPress: () -> Boolean,
    onRelease: () -> Unit,
    content: @Composable (tint: Color) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val pressState = rememberUpdatedState(onPress)
    val releaseState = rememberUpdatedState(onRelease)
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "scale")
    val background by animateColorAsState(if (pressed) pressedContainer else container, label = "bg")

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val doPress = pressState.value
                        val doRelease = releaseState.value
                        if (doPress()) {
                            pressed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            try {
                                awaitRelease()
                            } finally {
                                pressed = false
                                doRelease()
                            }
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        content(if (pressed) pressedContentColor else contentColor)
    }
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
