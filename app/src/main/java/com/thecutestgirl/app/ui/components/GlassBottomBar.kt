package com.thecutestgirl.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import android.view.HapticFeedbackConstants
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thecutestgirl.app.ui.theme.PinkSoft
import com.thecutestgirl.app.ui.theme.TextPrimary
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState

/** 玻璃栏每个 tab 的数据 */
data class GlassTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val iconSelected: ImageVector
)

// 只缩小可见玻璃，保留原 80dp 热区和 Scaffold 的底部留白。
private val BarGlassHeight = 60.dp
private val BarTouchHeight = 80.dp
private val LabelSpacing = 2.dp

/** 滑块最大拉伸比例（液态形变上限） */
private const val MAX_STRETCH = 0.30f
private const val MAX_SQUASH = 0.20f

/** 拖出边界后的橡皮筋跟随系数：拉得动，但越拉越沉 */
private const val RUBBER_BAND = 0.16f

/** 形变的速度敏感度：手指越快，滑块被拉得越长 */
private const val VELOCITY_FULL = 2400f

/** 点按切页，或长按拖动图案背后的淡粉滑块，松手时吸附到目标标签。 */
@Composable
fun GlassBottomBar(
    hazeState: HazeState,
    tabs: List<GlassTab>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val labelStyle = MaterialTheme.typography.labelSmall
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val lastIndex = (tabs.size - 1).coerceAtLeast(0)

    // 拖动阶段：滑块位置和形变直接跟手，用 State 直驱（在 draw 里读，不触发重组）
    var dragPos by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragSquish by remember { mutableFloatStateOf(0f) }
    // 吸附 / 切 tab 阶段：走弹性动画
    val settlePos = remember { Animatable(selectedIndex.toFloat()) }
    val settleSquish = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }

    val currentTabs by rememberUpdatedState(tabs)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentLastIndex by rememberUpdatedState(lastIndex)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)

    // 外部切换 tab（点按 / 返回）时滑过去；拖动期间不打断手指
    LaunchedEffect(selectedIndex) {
        if (!dragging) {
            settlePos.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f)
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val fontScale = LocalDensity.current.fontScale
        val extraHeight = 12.dp * (fontScale - 1f).coerceIn(0f, 1f)
        val barHeight = BarGlassHeight + extraHeight
        val touchHeight = BarTouchHeight + extraHeight
        val labelHeight = with(LocalDensity.current) { labelStyle.lineHeight.toDp() }
        val barWidth = minOf(maxWidth, 360.dp)
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(touchHeight)
                .pointerInput(tabs.size, currentTabs.size) {
                    detectLongPressDrag(
                        onLongPress = {
                            dragPos = settlePos.value
                            dragSquish = settleSquish.value
                            dragging = true
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        },
                        onDrag = { x, velocityX ->
                            val itemWidth = size.width.toFloat() / currentTabs.size
                            val raw = (x - itemWidth / 2f) / itemWidth
                            val clamped = raw.coerceIn(0f, currentLastIndex.toFloat())
                            val overshoot = raw - clamped

                            val byVelocity = (abs(velocityX) / VELOCITY_FULL).coerceIn(0f, 1f)
                            val byEdge = (abs(overshoot) / 0.8f).coerceIn(0f, 1f) * 0.85f

                            dragPos = clamped + overshoot * RUBBER_BAND
                            dragSquish = maxOf(byVelocity, byEdge).coerceIn(0f, 1f)

                            // 跟手切页：划过哪个 tab 就实时切到哪个
                            val nearest = clamped.roundToInt().coerceIn(0, currentLastIndex)
                            if (nearest != currentSelectedIndex) {
                                currentOnSelect(currentTabs[nearest].route)
                            }
                        },
                        onRelease = {
                            val target = dragPos.roundToInt().coerceIn(0, currentLastIndex)
                            if (target != currentSelectedIndex) {
                                currentOnSelect(currentTabs[target].route)
                            }
                            scope.launch {
                                settlePos.snapTo(dragPos)
                                settleSquish.snapTo(dragSquish)
                                dragging = false
                                launch {
                                    settleSquish.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.32f, stiffness = 420f)
                                    )
                                }
                                settlePos.animateTo(
                                    targetValue = target.toFloat(),
                                    animationSpec = spring(dampingRatio = 0.45f, stiffness = 380f)
                                )
                            }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(barHeight)
                    .glassMaterial(hazeState)
                    .drawBehind {
                        drawLiquidSlider(
                            tabCount = currentTabs.size,
                            sliderPos = if (dragging) dragPos else settlePos.value,
                            squish = if (dragging) dragSquish else settleSquish.value,
                            iconCenterY = (size.height - (labelHeight + LabelSpacing).toPx()) / 2f
                        )
                    }
            )
            // 独立的前景层占满热区，图案始终使用原始资源和颜色。
            Row(modifier = Modifier.fillMaxSize().selectableGroup()) {
                tabs.forEach { tab ->
                    val selected = tab.route == currentRoute
                    val interactionSource = remember { MutableInteractionSource() }
                    val focused by interactionSource.collectIsFocusedAsState()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelect(tab.route) },
                                role = Role.Tab
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (focused) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .border(2.dp, TextPrimary, CircleShape)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(LabelSpacing)) {
                            ArtworkIcon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(tab.label, style = labelStyle,
                                color = GlassSecondary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 长按 → 连续拖动手势：长按成立后每个移动事件都回调 [onDrag]（带 x 与横向速度），
 * 松手回调 [onRelease]；未长按则交还子控件的 clickable 走「点按切 tab」。
 */
@OptIn(ExperimentalFoundationApi::class)
private suspend fun PointerInputScope.detectLongPressDrag(
    onLongPress: () -> Unit,
    onDrag: (x: Float, velocityX: Float) -> Unit,
    onRelease: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val timeout = viewConfiguration.longPressTimeoutMillis
        val slop = viewConfiguration.touchSlop

        val settled = withTimeoutOrNull(timeout) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (dx * dx + dy * dy > slop * slop) break
            }
            true
        }
        if (settled != null) return@awaitEachGesture

        onLongPress()

        var lastX = down.position.x
        var lastT = down.uptimeMillis
        while (true) {
            // 先于子项的 selectable 消费拖动和抬手事件。
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            change.consume()
            if (!change.pressed) break
            val now = change.uptimeMillis
            val dt = (now - lastT).coerceAtLeast(1L)
            val velocityX = (change.position.x - lastX) / dt * 1000f
            lastX = change.position.x
            lastT = now
            onDrag(change.position.x, velocityX)
        }
        onRelease()
    }
}

/**
 * 液态滑块绘制：只画滑块本体（玻璃体由 [glassMaterial] 负责），
 * 集中在 draw 阶段做，避免每帧重组。
 */
private fun DrawScope.drawLiquidSlider(
    tabCount: Int,
    sliderPos: Float,
    squish: Float,
    iconCenterY: Float
) {
    if (tabCount <= 0) return
    val itemWidth = size.width / tabCount
    val centerX = itemWidth * (sliderPos + 0.5f)

    val width = minOf(52.dp.toPx(), itemWidth * 0.65f) * (1f + MAX_STRETCH * squish)
    val height = 30.dp.toPx() * (1f - MAX_SQUASH * squish)
    drawRoundRect(
        color = PinkSoft,
        topLeft = Offset(centerX - width / 2f, iconCenterY - height / 2f),
        size = Size(width, height),
        cornerRadius = CornerRadius(height / 2f)
    )
}
