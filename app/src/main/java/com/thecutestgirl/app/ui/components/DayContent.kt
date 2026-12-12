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
import java.time.LocalDate

/** 换日时同时丢弃旧的订阅与结果。null 表示新查询尚未返回，空列表才是当天无记录。 */
@Composable
internal fun <T> dayRecords(
    date: LocalDate,
    query: (LocalDate) -> Flow<List<T>>
): List<T>? = key(date) {
    remember { query(date) }.collectAsStateWithLifecycle(initialValue = null).value
}

/** 仅选日时淡入，同日编辑、同步不会重播动画或更改滚动位置。 */
@Composable
internal fun <T> DayContent(
    date: LocalDate,
    records: List<T>?,
    content: @Composable (List<T>) -> Unit
) {
    if (records == null) return
    val opacity = remember(date) { Animatable(0f) }
    LaunchedEffect(date) { opacity.animateTo(1f, tween(150)) }
    Box(Modifier.graphicsLayer { alpha = opacity.value }) {
        content(records)
    }
}
