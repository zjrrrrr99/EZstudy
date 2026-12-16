package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.tcnzhou.ezstudy.R
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import kotlinx.coroutines.delay

/** 素材图原始比例（1142×360），按这个比例留高度。 */
private const val BANNER_ASPECT = 1142f / 360f

private const val BANNER_PAGES = 2
private const val AUTO_SCROLL_MS = 4000L

/**
 * 顶部横幅轮播。
 *
 * - 自动每 4 秒翻一页；手指滑动期间不自动翻
 * - 两张目前用同一张素材图（按需求先做滚动效果）
 * - 点击统一走 [onClick]（当前指向「批量导入」）
 * - 底部圆点是自绘的，素材图自带的圆点不管
 */
@Composable
fun BankBannerCarousel(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { BANNER_PAGES })

    LaunchedEffect(Unit) {
        while (true) {
            delay(AUTO_SCROLL_MS)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % BANNER_PAGES
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(BANNER_ASPECT)
            .clip(RoundedCornerShape(EzDimens.cardRadius)),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) {
            Image(
                painter = painterResource(id = R.drawable.banner_demo),
                contentDescription = "题库横幅",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onClick),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = EzDimens.s),
            horizontalArrangement = Arrangement.spacedBy(EzDimens.xs),
        ) {
            repeat(BANNER_PAGES) { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .size(EzDimens.s)
                        .clip(CircleShape)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            },
                        ),
                )
            }
        }
    }
}
