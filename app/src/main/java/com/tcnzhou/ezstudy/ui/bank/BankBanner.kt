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

/** 素材图原始比例（3548×1183），按这个比例留高度。 */
private const val BANNER_ASPECT = 3548f / 1183f

private const val AUTO_SCROLL_MS = 4000L

/**
 * 顶部横幅轮播：批量导入 / 收藏夹 / 错题本 三张图，点了跳对应功能。
 * 自动每 4 秒翻一页；手指滑动期间不自动翻；底部圆点自绘。
 */
@Composable
fun BankBannerCarousel(
    modifier: Modifier = Modifier,
    onOpenImport: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenWrongBook: () -> Unit,
) {
    val pages = listOf(
        BannerPage(R.drawable.banner_import, "批量导入", onOpenImport),
        BannerPage(R.drawable.banner_favorites, "收藏夹", onOpenFavorites),
        BannerPage(R.drawable.banner_wrongbook, "错题本", onOpenWrongBook),
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })

    LaunchedEffect(pages.size) {
        while (true) {
            delay(AUTO_SCROLL_MS)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % pages.size)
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
        ) { page ->
            val item = pages[page]
            Image(
                painter = painterResource(id = item.imageRes),
                contentDescription = item.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = item.onClick),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = EzDimens.s),
            horizontalArrangement = Arrangement.spacedBy(EzDimens.xs),
        ) {
            repeat(pages.size) { index ->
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

private data class BannerPage(
    val imageRes: Int,
    val label: String,
    val onClick: () -> Unit,
)
