package com.qingning.sweetlime.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.DecelerateEasing
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.noiseDither
import top.yukonga.miuix.kmp.glass.GlassColorLayer
import top.yukonga.miuix.kmp.glass.GlassDefaults
import top.yukonga.miuix.kmp.glass.GlassMaterial
import top.yukonga.miuix.kmp.glass.GlassMaterials
import top.yukonga.miuix.kmp.glass.GlassShape
import top.yukonga.miuix.kmp.glass.GlassStroke
import top.yukonga.miuix.kmp.glass.GlassStrokes
import top.yukonga.miuix.kmp.glass.internal.ScrimBackdrop
import top.yukonga.miuix.kmp.glass.internal.colorBlendEffect
import top.yukonga.miuix.kmp.glass.internal.drawGlassStroke
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout
import kotlin.math.max
import kotlin.math.roundToInt

private val DialogScrimColor = Color(0x33000000)

private val DialogBlurRadius: Dp = 35.dp

private const val DialogTintStrength = 0.7f

private const val ProgressThreshold = 0.001f

private val ClassicDecelerate = DecelerateEasing(1.5f)

private fun enterSpec(largeScreen: Boolean): AnimationSpec<Float> = if (largeScreen) {
    folmeSpring(damping = 0.8f, response = 0.3f, visibilityThreshold = ProgressThreshold)
} else {
    folmeSpring(damping = 0.84f, response = 0.3f, visibilityThreshold = ProgressThreshold)
}

private fun exitSpec(largeScreen: Boolean, interrupted: Boolean): AnimationSpec<Float> = when {
    largeScreen -> tween(durationMillis = 200, easing = ClassicDecelerate)
    interrupted -> folmeSpring(damping = 0.97f, response = 0.45f, visibilityThreshold = ProgressThreshold)
    else -> folmeSpring(damping = 0.97f, response = 0.33f, visibilityThreshold = ProgressThreshold)
}

private fun centeredStartScale(widthPx: Int, heightPx: Int): Float {
    val longerSide = max(widthPx, heightPx)
    if (longerSide <= 0) return 0.8f
    return max(0.8f, 1f - 60f / longerSide)
}

private fun findExitThresholdMillis(
    animationSpec: AnimationSpec<Float>,
    initialValue: Float,
    targetThreshold: Float,
    initialVelocity: Float = 0f,
): Int {
    if (initialValue <= targetThreshold) return 0
    val anim = TargetBasedAnimation(
        animationSpec = animationSpec,
        typeConverter = Float.VectorConverter,
        initialValue = initialValue,
        targetValue = 0f,
        initialVelocity = initialVelocity,
    )
    val totalNanos = anim.durationNanos
    if (totalNanos <= 0L) return 0
    var hi = totalNanos
    if (anim.getValueFromNanos(hi) > targetThreshold) {
        return (totalNanos / 1_000_000L).toInt().coerceAtLeast(1)
    }
    var lo = 0L
    repeat(16) {
        val mid = (lo + hi) ushr 1
        if (anim.getValueFromNanos(mid) <= targetThreshold) {
            hi = mid
        } else {
            lo = mid
        }
    }
    return ((hi + 999_999L) / 1_000_000L).toInt().coerceAtLeast(1)
}

@Composable
fun GlassDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalGlassBackdrop.current,
    blurred: Boolean = true,
    cornerRadius: Dp = 34.dp,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val slide = remember { Animatable(0f, visibilityThreshold = ProgressThreshold) }
    val alphaProgress = remember { Animatable(0f, visibilityThreshold = ProgressThreshold) }
    val dimProgress = remember { Animatable(0f) }
    val backProgress = remember { Animatable(0f) }
    val dimAlpha = remember { mutableFloatStateOf(1f) }
    val internalVisible = remember { mutableStateOf(false) }
    val enterSettled = remember { mutableStateOf(false) }
    val panelHeightPx = remember { mutableIntStateOf(0) }
    val panelWidthPx = remember { mutableIntStateOf(0) }
    val latestDismissFinished by rememberUpdatedState(onDismissFinished)
    val latestDismissRequest by rememberUpdatedState(onDismissRequest)
    val localDensity = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val navBarInsets = WindowInsets.navigationBars
    val windowDpSize = LocalWindowInfo.current.containerDpSize
    val isLargeScreen = windowDpSize.height >= 480.dp && windowDpSize.width >= 840.dp

    LaunchedEffect(show) {
        val largeAtStart = isLargeScreen
        if (show) {
            internalVisible.value = true
            enterSettled.value = false
            backProgress.snapTo(0f)
            dimAlpha.floatValue = 1f
            launch { dimProgress.animateTo(1f, tween(durationMillis = 100, easing = LinearEasing)) }
            val spec = enterSpec(largeAtStart)
            if (largeAtStart) {
                launch { alphaProgress.animateTo(1f, spec) }
            } else {
                alphaProgress.snapTo(1f)
            }
            slide.animateTo(targetValue = 1f, animationSpec = spec)
            enterSettled.value = true
        } else {
            if (!internalVisible.value) return@LaunchedEffect
            val spec = exitSpec(largeScreen = largeAtStart, interrupted = !enterSettled.value)
            val offScreenTarget = if (!largeAtStart && panelHeightPx.intValue > 0) {
                val insetBottom = max(
                    imeInsets.getBottom(localDensity),
                    navBarInsets.getBottom(localDensity),
                )
                val offScreen = panelHeightPx.intValue + with(localDensity) { outsideMargin.height.toPx() } + insetBottom
                val oneDpPx = with(localDensity) { 1.dp.toPx() }
                if (offScreen > 0f) (backProgress.value + oneDpPx / offScreen).coerceIn(0f, 1f) else null
            } else {
                null
            }
            val exitMs = if (offScreenTarget != null) {
                findExitThresholdMillis(
                    animationSpec = spec,
                    initialValue = slide.value,
                    targetThreshold = offScreenTarget,
                    initialVelocity = slide.velocity,
                )
            } else {
                100
            }
            val dimJob = launch { dimProgress.animateTo(0f, tween(durationMillis = exitMs, easing = LinearEasing)) }
            coroutineScope {
                when {
                    largeAtStart -> {
                        launch { alphaProgress.animateTo(0f, spec) }
                        slide.animateTo(0f, spec)
                    }

                    offScreenTarget != null -> {
                        val slideJob = launch { slide.animateTo(0f, spec) }
                        snapshotFlow { slide.value <= offScreenTarget }.first { it }
                        slideJob.cancel()
                    }

                    else -> slide.animateTo(0f, spec)
                }
            }
            dimJob.cancel()
            dimProgress.snapTo(0f)
            slide.snapTo(0f)
            alphaProgress.snapTo(0f)
            backProgress.snapTo(0f)
            dimAlpha.floatValue = 1f
            internalVisible.value = false
            latestDismissFinished?.invoke()
        }
    }

    if (!show && !internalVisible.value) return

    val scope = rememberCoroutineScope()
    val scrimColor = remember {
        derivedStateOf {
            DialogScrimColor.copy(
                alpha = (DialogScrimColor.alpha * dimAlpha.floatValue * dimProgress.value).coerceIn(0f, 1f),
            )
        }
    }
    val enterScale = remember(isLargeScreen) {
        derivedStateOf {
            if (isLargeScreen) {
                val start = centeredStartScale(panelWidthPx.intValue, panelHeightPx.intValue)
                start + (1f - start) * slide.value
            } else {
                1f
            }
        }
    }
    val outsideBottomPx = remember(localDensity, outsideMargin.height, isLargeScreen) {
        if (isLargeScreen) 0f else with(localDensity) { outsideMargin.height.toPx() }
    }
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val shape = remember(cornerRadius) { GlassShape(cornerRadius) }
    val material = remember(isDark) {
        GlassMaterials.dialogGlass(isDark).copy(blurRadius = DialogBlurRadius).scaleLayers(DialogTintStrength)
    }
    val stroke = remember(isDark) {
        GlassStrokes.forTheme(isDark = isDark, light = GlassStrokes.SmallLight, dark = GlassStrokes.SmallDark)
    }
    val containerColor = MiuixTheme.colorScheme.background
    val effectiveBackdrop = if (blurred && backdrop != null) {
        remember(backdrop, scrimColor, enterScale) { ScrimBackdrop(backdrop, scrimColor, enterScale) }
    } else {
        null
    }
    val surfaceModifier = if (effectiveBackdrop != null) {
        Modifier.drawBackdrop(
            backdrop = effectiveBackdrop,
            shape = { shape },
            effects = {
                noiseDither(GlassDefaults.NoiseCoefficient)
                blur(material.blurRadius.value.coerceIn(0f, BlurDefaults.MaxBlurRadius) * density)
                colorBlendEffect(material, 1f)
            },
            onDrawFront = {
                drawGlassStroke(shape, layoutDirection, stroke, 1f)
            },
        )
    } else {
        Modifier
            .clip(shape)
            .background(containerColor)
    }
    val contentAlignment = if (isLargeScreen) Alignment.Center else Alignment.BottomCenter

    PopupLayout(
        visible = internalVisible,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
        enableWindowDim = false,
        enableBackHandler = false,
        renderInRootScaffold = true,
    ) {
        val navigationEventState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navigationEventState,
            isBackEnabled = show,
            onBackCancelled = {
                scope.launch {
                    backProgress.animateTo(0f, tween(durationMillis = 150))
                    dimAlpha.floatValue = 1f
                }
            },
            onBackCompleted = { latestDismissRequest() },
        )
        LaunchedEffect(Unit) {
            snapshotFlow { navigationEventState.transitionState }
                .collect { state ->
                    if (
                        state is NavigationEventTransitionState.InProgress &&
                        state.direction == NavigationEventTransitionState.TRANSITIONING_BACK
                    ) {
                        val progress = state.latestEvent.progress
                        backProgress.snapTo(progress)
                        dimAlpha.floatValue = 1f - progress
                    }
                }
        }

        val panelModifier = Modifier
            .then(
                if (isLargeScreen) {
                    Modifier.graphicsLayer {
                        val scale = enterScale.value * (1f - 0.2f * backProgress.value)
                        scaleX = scale
                        scaleY = scale
                        alpha = alphaProgress.value.coerceIn(0f, 1f)
                    }
                } else {
                    Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            val anim = slide.value
                            val back = backProgress.value
                            val offsetY = if (anim == 1f && back <= 0f) {
                                0
                            } else {
                                val insetBottom = max(
                                    imeInsets.getBottom(localDensity),
                                    navBarInsets.getBottom(localDensity),
                                )
                                val offScreen = placeable.height + outsideBottomPx + insetBottom
                                ((1f - anim) * offScreen + back * offScreen).roundToInt()
                            }
                            placeable.placeRelative(0, offsetY)
                        }
                    }
                },
            )
            .then(modifier)
            .widthIn(max = DialogDefaults.MaxWidth)
            .onSizeChanged {
                panelHeightPx.intValue = it.height
                panelWidthPx.intValue = it.width
            }
            .pointerInput(Unit) {
                detectTapGestures { }
            }
            .then(surfaceModifier)
            .padding(horizontal = insideMargin.width, vertical = insideMargin.height)

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(scrimColor.value) },
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .navigationBarsPadding()
                    .pointerInput(Unit) {
                        detectTapGestures { latestDismissRequest() }
                    }
                    .padding(horizontal = outsideMargin.width)
                    .padding(bottom = outsideMargin.height),
            ) {
                Column(modifier = panelModifier.align(contentAlignment)) {
                    if (title != null) {
                        Text(
                            text = title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            fontSize = MiuixTheme.textStyles.title4.fontSize,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            color = MiuixTheme.colorScheme.onBackground,
                        )
                    }
                    content()
                }
            }
        }
    }
}

private fun GlassMaterial.scaleLayers(strength: Float): GlassMaterial = copy(
    first = first.scaled(strength),
    second = second?.scaled(strength),
    third = third?.scaled(strength),
)

private fun GlassColorLayer.scaled(strength: Float): GlassColorLayer =
    copy(color = color.copy(alpha = color.alpha * strength))
