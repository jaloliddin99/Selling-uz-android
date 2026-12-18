package uz.promo.selling.ui.main.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import uz.promo.selling.BuildConfig
import uz.promo.selling.R
import uz.promo.selling.data.remote.models.getPublicProducts.Content
import uz.promo.selling.ui.theme.LocalCustomColors
import uz.promo.selling.ui.theme.MarketInk
import uz.promo.selling.ui.theme.MarketLime
import uz.promo.selling.ui.theme.PremiumGold
import uz.promo.selling.ui.theme.robotoFontFamily
import uz.promo.selling.utils.convertDate
import uz.promo.selling.utils.formatNumberWithSpaces

@Composable
fun ProductItem(
    data: Content,
    onItemClicked: (Int) -> Unit,
    paddingValues: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    isLiked: Boolean = false,
    isMyPosts: Boolean = false,
    onItemLongLicked: (Int) -> Unit,
    imageModifier: Modifier = Modifier,
    onLikeClicked: ((Int) -> Unit)? = null,
    layout: FeedLayout = FeedLayout.Grid,
    favoritePending: Boolean = false,
    distance: String? = null,
) {
    val modifier = Modifier.padding(paddingValues).fillMaxWidth()
        .combinedClickable(onClick = { onItemClicked(data.id) }, onLongClick = { onItemLongLicked(data.id) })
    val list = layout == FeedLayout.List
    val favorite: @Composable () -> Unit = {
        if (onLikeClicked != null) {
            IconToggleButton(
                checked = isLiked,
                enabled = !favoritePending,
                onCheckedChange = { onLikeClicked(data.id) },
                modifier = Modifier.size(48.dp),
            ) {
                Box(Modifier.size(32.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(if (isLiked) R.drawable.heart_filled else R.drawable.heart_unfilled),
                        contentDescription = stringResource(if (isLiked) R.string.browse_remove else R.string.browse_save),
                        tint = if (isLiked) Color(0xFFD4384F) else MarketInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
    if (list) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ListingPhoto(data, imageModifier.fillMaxWidth(.33f).aspectRatio(1.12f), isMyPosts)
            ListingCaption(data, distance, isMyPosts, Modifier.weight(1f))
            favorite()
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box {
                ListingPhoto(data, imageModifier.fillMaxWidth().aspectRatio(1.3f), isMyPosts)
                Box(Modifier.align(Alignment.TopEnd)) { favorite() }
                if (onLikeClicked == null && isLiked) {
                    Icon(painterResource(R.drawable.heart_filled), stringResource(R.string.cd_like),
                        Modifier.align(Alignment.TopEnd).padding(10.dp).size(20.dp), tint = Color(0xFFD4384F))
                }
            }
            ListingCaption(data, distance, isMyPosts)
        }
    }
}

@Composable
private fun ListingPhoto(data: Content, modifier: Modifier, isMyPosts: Boolean) {
    val context = LocalContext.current
    val path = data.image?.imagePath
    val request = remember(context, path) {
        ImageRequest.Builder(context).data(path?.let { "${BuildConfig.BASE_URL}post/image/$it?size=thumb" })
            .crossfade(true).build()
    }
    Box(modifier.clip(RoundedCornerShape(19.dp)).background(LocalCustomColors.current.imageBackgroundColor)) {
        AsyncImage(request, stringResource(R.string.cd_photo), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (data.isPrioritized) {
            Label(stringResource(R.string.top), MarketLime, MarketInk, Modifier.align(Alignment.TopStart))
        }
        if (data.sellerIsPremium && !isMyPosts) {
            Icon(
                painterResource(R.drawable.ic_premium_crown_flat), stringResource(R.string.cd_premium),
                Modifier.align(Alignment.BottomEnd).padding(7.dp).size(23.dp)
                    .background(PremiumGold, CircleShape).padding(4.dp), tint = Color.White,
            )
        }
        val status = when (data.status) {
            0 -> R.string.pending
            2 -> R.string.rejected
            3 -> R.string.sold
            else -> R.string.expired
        }
        val label = if (isMyPosts && data.status != 1) stringResource(status) else data.condition
        if (!label.isNullOrBlank()) {
            Label(label, MarketInk, Color.White, Modifier.align(Alignment.BottomStart).fillMaxWidth(.78f))
        }
    }
}

@Composable
private fun Label(text: String, background: Color, ink: Color, modifier: Modifier) {
    Box(modifier.padding(7.dp)) {
        Text(text, Modifier.background(background, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
            color = ink, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ListingCaption(data: Content, distance: String?, isMyPosts: Boolean, modifier: Modifier = Modifier) {
    val price = if (data.negotiable) stringResource(R.string.price_negotiable_label)
    else remember(data.price, data.priceUnit) {
        listOfNotNull(formatNumberWithSpaces(data.price), data.priceUnit).joinToString(" ").trim()
    }
    val date = remember(data.createdDate) { convertDate(data.createdDate) }
    val place = listOfNotNull(distance, data.addressName?.takeIf { it.isNotBlank() }, date.takeIf { it.isNotBlank() && distance == null })
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (price.isNotBlank()) {
            Text(price, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, fontFamily = robotoFontFamily)
        }
        Text(data.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, lineHeight = 18.sp)
        if (place.isNotEmpty()) {
            Text(place.joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isMyPosts) {
            val unit = stringResource(if (data.likes == 1) R.string.likeSingular else R.string.likePulural)
            Text("${data.likes} $unit · ${data.viewCount} ${stringResource(R.string.views_count)}",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ProductItemForDetailsPage(
    data: Content,
    onItemClicked: (Int) -> Unit,
    paddingValues: PaddingValues = PaddingValues(start = 16.dp, top = 16.dp),
) {
    Box(Modifier.width((LocalConfiguration.current.screenWidthDp.dp / 2) - 8.dp)) {
        ProductItem(data, onItemClicked, paddingValues, onItemLongLicked = {})
    }
}
