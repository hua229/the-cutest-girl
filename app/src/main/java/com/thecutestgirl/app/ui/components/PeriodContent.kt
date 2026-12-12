package com.thecutestgirl.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow

/** 换日或换月时同时丢弃旧的订阅与结果。null 表示新查询尚未返回。 */
@Composable
internal fun <P, T> periodRecords(
    period: P,
    query: (P) -> Flow<List<T>>
): List<T>? = key(period) {
    remember { query(period) }.collectAsStateWithLifecycle(initialValue = null).value
}

/** 仅切换时间范围时淡入，编辑、同步不会重播动画或更改滚动位置。 */
@Composable
internal fun <T> PeriodContent(
    period: Any,
    records: List<T>?,
    content: @Composable (List<T>) -> Unit
) {
    if (records == null) return
    val opacity = remember(period) { Animatable(0f) }
    LaunchedEffect(period) { opacity.animateTo(1f, tween(150)) }
    Box(Modifier.graphicsLayer { alpha = opacity.value }) {
        content(records)
    }
}
