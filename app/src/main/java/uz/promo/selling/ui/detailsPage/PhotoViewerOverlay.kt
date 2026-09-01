package uz.promo.selling.ui.detailsPage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import uz.promo.selling.BuildConfig
import kotlin.math.abs

/**
 * Full-screen photo viewer: the images centred on black, swipeable, dismissed by
 * dragging up or down.
 *
 * The drag is scrubbed rather than triggered — the photo follows the finger and
 * the backdrop fades with it, so easing off returns to where you were instead of
 * committing to a transition you did not finish. Release springs to whichever end
 * state is nearer.
 */
@Composable
fun PhotoViewerOverlay(
    imagePaths: List<String>,
    initialPage: Int,
    /**
     * How far the carousel sat above the screen centre when the pull was
     * released, in pixels. The viewer starts there and travels the rest of the
     * way, so the photo continues the gesture instead of appearing in place.
     */
    startOffsetY: Float,
    onDismiss: () -> Unit
) {
    if (imagePaths.isEmpty()) return

    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, imagePaths.lastIndex)
    ) { imagePaths.size }

    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val dismissPx = with(LocalDensity.current) { 120.dp.toPx() }

    // 0 = still at the carousel's released position, 1 = centred.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
    }
    val enterOffset = startOffsetY * (1f - enter.value)

    // 0 at rest, 1 once the drag has gone far enough that releasing dismisses.
    val progress = (abs(dragY.value) / dismissPx).coerceIn(0f, 1f)

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Color.Black.copy(alpha = (1f - 0.45f * progress) * enter.value)
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (abs(dragY.value) >= dismissPx) {
                            onDismiss()
                        } else {
                            scope.launch {
                                dragY.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                )
                            }
                        }
                    },
                    onDragCancel = { scope.launch { dragY.animateTo(0f) } }
                ) { _, delta ->
                    scope.launch { dragY.snapTo(dragY.value + delta) }
                }
            }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            AsyncImage(
                model = "${BuildConfig.BASE_URL}post/image/${imagePaths[page]}?size=mid",
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragY.value + enterOffset
                        // Shrinking as it leaves reads as "putting it back",
                        // which is what releasing past the threshold does.
                        val shrink = 1f - 0.18f * progress
                        scaleX = shrink
                        scaleY = shrink
                    }
            )
        }

        IconButton(
            onClick = onDismiss,
            enabled = enter.value > 0.5f,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp)
        ) {
            Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
        }

        if (imagePaths.size > 1) {
            Text(
                text = "${pagerState.currentPage + 1} / ${imagePaths.size}",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 16.dp)
            )
        }
    }
}
