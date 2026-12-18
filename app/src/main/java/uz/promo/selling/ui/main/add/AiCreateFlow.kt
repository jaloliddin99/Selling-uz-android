package uz.promo.selling.ui.main.add

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import uz.promo.selling.R
import uz.promo.selling.data.remote.models.category.CategoryItem
import uz.promo.selling.utils.localizedError
import uz.promo.selling.data.remote.models.post.toPostDto
import uz.promo.selling.ui.main.add.dynamic.DynamicView
import uz.promo.selling.ui.main.add.dynamic.requiredFieldsReady
import uz.promo.selling.ui.map.MapScreenData
import uz.promo.selling.ui.theme.PremiumGold

/** Only photos are required for an AI draft. Location is collected during review. */
@Composable
fun AiCreateFlow(
    viewModel: AddProductScreenViewModel,
    item: CategoryItem?,
    map: MapScreenData?,
    onLocationClick: () -> Unit,
    onChangeCategory: () -> Unit,
    onGoPremium: () -> Unit,
    onBack: () -> Unit,
    onPublished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = viewModel.state.value
    val images = viewModel.imageList
    var showSourceSheet by remember { mutableStateOf(false) }
    var showCamera by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        viewModel.accept(DraftIntent.PhotosChanged(images + uris.map { it.toImageUrl(isFromCamera = false, it) }))
    }

    when {
        showCamera -> CameraCaptureScreen(
            onImageCaptured = { uri ->
                val photo = ImageUrl(isFromCamera = true, uri = uri, fakeUri = uri)
                viewModel.accept(DraftIntent.PhotosChanged(images + photo))
                showCamera = false
            },
            onClose = { showCamera = false },
            modifier = modifier
        )

        state.aiDraft != null -> AiReviewScreen(
            viewModel = viewModel,
            item = item,
            images = images,
            map = map,
            onChangeCategory = onChangeCategory,
            onLocationClick = onLocationClick,
            onBack = { viewModel.accept(DraftIntent.EditPhotos) },
            onPublished = onPublished,
            modifier = modifier
        )

        else -> Column(
            modifier = modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.ai_add_photos_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))

            ShowSelectedImages(
                imagesList = images,
                onAddButtonClicked = { showSourceSheet = true },
                cancelClicked = { removed ->
                    viewModel.accept(DraftIntent.PhotosChanged(images - removed))
                },
                enabled = !state.isAiLoading
            )

            Spacer(Modifier.height(20.dp))

            AiAutoFillButton(
                isLoading = state.isAiLoading,
                enabled = images.isNotEmpty(),
                onClick = { viewModel.accept(DraftIntent.Generate) },
                modifier = Modifier.fillMaxWidth(),
                idleText = "✨ " + stringResource(R.string.ai_generate_listing),
                loadingText = stringResource(R.string.ai_analyzing_photos)
            )

            // The quota case gets the Premium sheet instead of red error text.
            if (state.error.isNotEmpty() && !state.aiLimitReached) {
                Spacer(Modifier.height(8.dp))
                Text(
                    localizedError(LocalContext.current, state.error),
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.back))
            }
        }
    }

    if (showSourceSheet) {
        PhotoSourceSheet(
            onCamera = {
                showSourceSheet = false
                showCamera = true
            },
            onGallery = {
                showSourceSheet = false
                galleryLauncher.launch("image/*")
            },
            onDismiss = { showSourceSheet = false }
        )
    }

    // Full-screen magic overlay while the AI generates the listing.
    if (state.isAiLoading) {
        AiGeneratingOverlay()
    }

    // Running out of free drafts is a moment of intent, not a failure - the
    // seller just asked for AI. Shown over the current stage so nothing they
    // entered is lost if they dismiss it.
    if (state.aiLimitReached) {
        AiLimitPremiumSheet(
            message = state.error,
            onGoPremium = {
                viewModel.dismissAiLimit()
                onGoPremium()
            },
            onDismiss = { viewModel.dismissAiLimit() }
        )
    }
}

/** Premium upsell shown when the free daily AI quota is spent. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiLimitPremiumSheet(
    message: String,
    onGoPremium: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_premium_crown),
                contentDescription = null,
                tint = PremiumGold,
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.ai_limit_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (message.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(24.dp))
            AiLimitFeature(Icons.Rounded.AutoAwesome, stringResource(R.string.premium_feature_ai))
            AiLimitFeature(Icons.Rounded.RocketLaunch, stringResource(R.string.premium_feature_boosts))
            AiLimitFeature(Icons.Rounded.Verified, stringResource(R.string.premium_feature_badge))
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onGoPremium,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PremiumGold,
                    contentColor = Color.Black
                )
            ) {
                Text(stringResource(R.string.get_premium), fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ai_limit_later))
            }
        }
    }
}

@Composable
private fun AiLimitFeature(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AiReviewScreen(
    viewModel: AddProductScreenViewModel,
    item: CategoryItem?,
    images: List<ImageUrl>,
    map: MapScreenData?,
    onChangeCategory: () -> Unit,
    onLocationClick: () -> Unit,
    onBack: () -> Unit,
    onPublished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = viewModel.state.value
    val draft = state.aiDraft?.draft
    // A manually-changed category (item) wins over the AI's detected one.
    val categoryId = item?.id ?: draft?.categoryId?.toInt()
    val categoryLabel = item?.title ?: draft?.categoryLabel ?: "—"

    // Same success dialog as the manual flow; leave once the user dismisses it.
    if (state.showSuccessDialog) {
        NotifyDialog(onDismiss = {
            viewModel.updateShowSuccessDialog(false)
            onPublished()
        })
    }

    // Load the chosen category's detail so its fields render.
    LaunchedEffect(categoryId) {
        if (categoryId != null) viewModel.loadCategoryDetails(categoryId)
    }

    // Held in the VM: this composable is disposed while the map / category
    // screens are on top, so local state would lose the AI pre-fills and any
    // user edits (price etc.).
    var dynamicViewData by viewModel::dynamicViewData

    val canPublish = viewModel.titleValue.text.length > 3 &&
            viewModel.descriptionVM.text.length > 10 &&
            images.isNotEmpty() && map?.lat != null && map.lon != null && categoryId != null &&
            state.categoryDetail?.id == categoryId &&
            dynamicViewData.requiredFieldsReady(viewModel.negotiable)

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.ai_review_publish),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(16.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(images) { image ->
                AsyncImage(image.uri, stringResource(R.string.cd_photo),
                    Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
            }
        }
        Spacer(Modifier.height(16.dp))

        // Category (AI-selected, changeable). The change button sits below the
        // label — beside it, long uz/ru category names squeezed the button text
        // into multiple lines.
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.category), fontWeight = FontWeight.SemiBold)
            Text(categoryLabel)
            TextButton(
                onClick = onChangeCategory,
                contentPadding = PaddingValues(0.dp)
            ) { Text(stringResource(R.string.change)) }
        }
        Spacer(Modifier.height(12.dp))

        Text(stringResource(R.string.title), fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = viewModel.titleValue.text,
            onValueChange = { viewModel.titleValue.text = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        Text(stringResource(R.string.description), fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = viewModel.descriptionVM.text,
            onValueChange = { viewModel.descriptionVM.text = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        )
        Spacer(Modifier.height(12.dp))

        // Detail fields incl. price — pre-filled by AI (price stays empty for the user).
        // Gate on a built map so the widgets' first composition already has the AI
        // values; key by category so changing it rebuilds with fresh pre-fills.
        val detail = state.categoryDetail
        if (detail != null && detail.id == categoryId && dynamicViewData.isNotEmpty()) {
            key(categoryId) {
                DynamicView(
                    detail.parameters,
                    dynamicViewData,
                    onSuggestPrice = { currency, onResult ->
                        viewModel.suggestPrice(categoryId.toLong(), currency, onResult)
                    },
                    negotiableEnabled = viewModel.negotiableEnabled,
                    negotiable = viewModel.negotiable,
                    onNegotiableChange = viewModel::onNegotiableChange
                ) { dynamicViewData = it }
            }
        }
        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = onLocationClick,
            enabled = !state.isLoading && !state.draftBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(map?.addressName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.select_location))
        }
        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { viewModel.accept(DraftIntent.Save(categoryId, categoryLabel, map)) },
            enabled = images.isNotEmpty() && !state.isLoading && !state.draftBusy && !state.isAiLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(if (state.draftSaved) R.string.draft_saved else R.string.draft_save))
        }
        if (state.draftBusy) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.draftFailed) Text(stringResource(R.string.draft_failed), color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))

        AiAutoFillButton(
            isLoading = state.isLoading,
            enabled = canPublish && !state.isLoading && !state.draftBusy,
            onClick = {
                if (categoryId != null && map != null) {
                    viewModel.postNewProduct(
                        titleProduct = viewModel.titleValue.text,
                        descriptionProduct = viewModel.descriptionVM.text,
                        categoryId = categoryId,
                        images = images,
                        mapData = map,
                        postParams = dynamicViewData.values.filter { it.isValid }.map { it.toPostDto() }
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            idleText = stringResource(R.string.publish),
            loadingText = stringResource(R.string.publishing)
        )

        if (state.error.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                localizedError(LocalContext.current, state.error),
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.ai_back_to_photos))
        }
    }
}
