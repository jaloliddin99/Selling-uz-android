package uz.promo.selling.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight

internal val MarketLime = Color(0xFFB9E926)
internal val MarketInk = Color(0xFF03251B)
internal val MarketForest = Color(0xFF07422F)

/** The cord is the pivot. Only the graphics layer changes while the spring settles. */
@Composable
fun MarketTag(modifier: Modifier = Modifier) {
    val swing = remember { Animatable(8f) }
    LaunchedEffect(swing) {
        swing.animateTo(0f, spring(dampingRatio = .42f, stiffness = 36f))
    }
    BoxWithConstraints(
        modifier.aspectRatio(.77f).clearAndSetSemantics { }.graphicsLayer {
            transformOrigin = TransformOrigin(.5f, 0f)
            rotationZ = -4f + swing.value
            rotationY = -17f + swing.value * 1.4f
            rotationX = 4f
            cameraDistance = 6f * size.width
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        val w = maxWidth
        val face = RoundedCornerShape(w * .17f)
        Box(Modifier.offset(x = w * .05f, y = w * .22f).size(w * .9f, w * 1.05f).background(MarketForest, face))
        Box(
            Modifier.offset(y = w * .2f).size(w * .9f, w * 1.05f)
                .background(Brush.linearGradient(listOf(Color(0xFF0BA66F), Color(0xFF00764C))), face),
            contentAlignment = Alignment.Center,
        ) {
            val labelSize = with(LocalDensity.current) { (w * .69f).toSp() }
            Text("S", Modifier.offset(y = w * .06f), color = Color.White,
                fontSize = labelSize, lineHeight = labelSize, fontWeight = FontWeight.Black)
            Box(Modifier.align(Alignment.TopCenter).offset(y = w * .075f)
                .size(w * .19f).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(w * .105f).background(MarketInk, CircleShape))
            }
        }
        Box(Modifier.size(w * .019f, w * .38f).background(MarketInk))
    }
}
