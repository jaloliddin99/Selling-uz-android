package uz.promo.selling.ui.main.profile

import androidx.compose.material3.TextButton
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.VerifiedUser
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToPhotos
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import uz.promo.selling.ui.auth.prompt.LocalSession
import uz.promo.selling.ui.auth.prompt.ReloadOnSessionChange
import uz.promo.selling.ui.isUserLoggedIn
import uz.promo.selling.BuildConfig
import uz.promo.selling.R
import uz.promo.selling.data.remote.models.getProfile.User
import uz.promo.selling.ui.TopAppBar
import uz.promo.selling.ui.main.add.DialogCameraOrGallery
import uz.promo.selling.ui.main.add.ImageUrl
import uz.promo.selling.ui.main.add.TextBold16
import uz.promo.selling.ui.main.add.TextNormal16
import uz.promo.selling.ui.main.add.TextThin
import uz.promo.selling.ui.main.home.GetProfileState
import uz.promo.selling.ui.theme.PremiumGold
import uz.promo.selling.ui.theme.PremiumGoldDark
import uz.promo.selling.ui.theme.robotoFontFamily
import uz.promo.selling.ui.theme.spacing
import uz.promo.selling.utils.ComposeFileProvider
import uz.promo.selling.utils.FreeLoading
import uz.promo.selling.utils.LocaleManager
import uz.promo.selling.utils.SharedPref
import uz.promo.selling.ui.phone.PhoneVerifySheet
import uz.promo.selling.utils.appLanguageName
import uz.promo.selling.utils.appLanguageNameRes
import uz.promo.selling.utils.endSession
import uz.promo.selling.utils.reverseAppLanguageName
import uz.promo.selling.utils.runTimePermission.RunTimePermission

@Composable
fun ProfileRoute(
    modifier: Modifier = Modifier,
    toMyProducts: () -> Unit,
    toUpdateProfile: () -> Unit,
    toUpdatePassword: () -> Unit,
    refreshProfile: Boolean = false,
    toForgotPassword: (Boolean) -> Unit,
    onLogin: () -> Unit,
    onLoggedOut: () -> Unit,
    restartApp: () -> Unit,
    toNotifications: () -> Unit = {},
    toNotificationSettings: () -> Unit = {},
    toHelp: () -> Unit = {},
    toPremium: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel = hiltViewModel<ProfileViewModel>()
    val state = viewModel.state.value
    LaunchedEffect(refreshProfile) {
        if (refreshProfile) {
            viewModel.refresh()
        }
    }
    ReloadOnSessionChange { viewModel.refresh() }
    val signedIn = remember(LocalSession.current) { isUserLoggedIn() }
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = stringResource(R.string.profile),
            actionIcon = Icons.Filled.Settings,
            onActionClick = onSettingsClick,
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Transparent
            )
        )
        if (!signedIn) {
            GuestProfile(
                onLogin = onLogin,
                onAppearance = onSettingsClick,
                onNotificationSettings = toNotificationSettings,
                onHelp = toHelp,
                onLanguageChanged = restartApp,
                modifier = modifier.weight(1f)
            )
            return@Column
        }
        ProfileScreen(
            modifier = modifier.weight(1f),
            state = state,
            toMyProducts = toMyProducts,
            toUpdateProfile = toUpdateProfile,
            toUpdatePassword = toUpdatePassword,
            toForgotPassword = toForgotPassword,
            onLogOut = {
                // Preferences AND device-local history — otherwise the next
                // account inherits this one's recent searches.
                viewModel.clearLocalUserData()
                endSession(context)
                onLoggedOut()
            },
            uploadImage = {
                viewModel.updateProfileImage(it)
            },
            restartApp = restartApp,
            toNotifications = toNotifications,
            toNotificationSettings = toNotificationSettings,
            toHelp = toHelp,
            toPremium = toPremium
        )
    }
}

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    state: GetProfileState,
    toMyProducts: () -> Unit,
    toUpdateProfile: () -> Unit,
    toUpdatePassword: () -> Unit,
    toForgotPassword: (Boolean) -> Unit,
    onLogOut: () -> Unit = {},
    uploadImage: (ImageUrl) -> Unit,
    restartApp: () -> Unit,
    toNotifications: () -> Unit = {},
    toNotificationSettings: () -> Unit = {},
    toHelp: () -> Unit = {},
    toPremium: () -> Unit = {}
) {
    val context = LocalContext.current

    var showGalleryOrCameraDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var capturedImageUri by remember {
        mutableStateOf<Uri>(Uri.EMPTY)
    }


    val galleryLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { uploadImage(ImageUrl(isFromCamera = true, uri, uri)) }
        }


    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            uploadImage(ImageUrl(isFromCamera = true, capturedImageUri, capturedImageUri))
        }
    )

    if (showGalleryOrCameraDialog) {
        DialogCameraOrGallery(onDismiss = {
            showGalleryOrCameraDialog = false
        }, onCameraSelected = {
            RunTimePermission().permissionListForCamera(
                cameraPermission = {
                    if (it) {
                        val uri = ComposeFileProvider.getImageUri(context)
                        capturedImageUri = uri
                        cameraLauncher.launch(uri)
                    }
                }, context
            )
            showGalleryOrCameraDialog = false
        }, onGallerySelected = {
            RunTimePermission().permissionForGallery(
                galleryPermission = {
                    if (it) {
                        galleryLauncher.launch("image/*")
                    }
                }, context
            )
            showGalleryOrCameraDialog = false
        })
    }

    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    // Snap the collapse: if the user stops scrolling while the avatar is mid-flight,
    // spring the scroll position (and with it the avatar + content, which are all
    // driven by the same offset) to either the expanded or the docked state.
    LaunchedEffect(scrollState, density) {
        val collapseRangePx = with(density) { 130.dp.roundToPx() }
        snapshotFlow { scrollState.isScrollInProgress }.collect { inProgress ->
            if (!inProgress) {
                val value = scrollState.value
                if (value in 1 until collapseRangePx) {
                    val target = if (value > collapseRangePx / 2) collapseRangePx else 0
                    try {
                        scrollState.animateScrollTo(
                            target,
                            spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    } catch (_: CancellationException) {
                        // A new user gesture interrupted the snap — that's fine; the
                        // gesture's own release will re-trigger it. Keep listening.
                    }
                    // If the effect itself was torn down (screen left), stop properly.
                    ensureActive()
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Spacer(modifier = Modifier.height(MaterialTheme.spacing.dimen24Dp))
            // Slot the avatar occupies while expanded — the avatar itself is drawn
            // in the floating overlay below so it can fly into the app bar on scroll.
            Spacer(modifier = Modifier.height(100.dp))

            if (state.getProfile != null) {
                val user = state.getProfile
                val isPremium = user.premiumUntil?.let {
                    runCatching {
                        java.time.LocalDateTime.parse(it, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                            .isAfter(java.time.LocalDateTime.now())
                    }.getOrDefault(false)
                } ?: false
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextBold16(title = user.name)
                    // The promised premium badge on the member's own profile.
                    if (isPremium) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(PremiumGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_premium_crown_flat),
                                contentDescription = stringResource(R.string.premium_title),
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
                TextNormal16(title = user.phoneNumber ?: "")
            }

            // Premium upsell / status — only for a logged-in user.
            if (state.getProfile != null) {
                PremiumProfileCard(
                    premiumUntil = state.getProfile.premiumUntil,
                    boostCredits = state.getProfile.boostCredits,
                    onClick = toPremium,
                )
            }

            Spacer(modifier = modifier.height(MaterialTheme.spacing.dimen12Dp))
            ProfileSection(title = stringResource(id = R.string.section_general)) {
                AppLanguage(restartApp)
            }
            ProfileSection(title = stringResource(id = R.string.section_my_content)) {
                ProfileColumnItem(
                    imageVector = Icons.Filled.AddToPhotos,
                    title = stringResource(id = R.string.my_orders),
                    onItemClicked = toMyProducts
                )
            }
            ProfileSection(title = stringResource(id = R.string.section_account)) {
                ProfileUpdatePasswordAndProfile(
                    updateProfile = toUpdateProfile,
                    updatePassword = toUpdatePassword,
                    toNotifications = toNotifications,
                    toNotificationSettings = toNotificationSettings
                )
            }
            ProfileSection(title = stringResource(id = R.string.section_support)) {
                AboutAppAndContactWithUs(toHelp = toHelp)
            }
            ProfileSection(title = stringResource(id = R.string.section_log_out)) {
                LogOut(
                    logOut = onLogOut,
                    forgotPassword = { toForgotPassword(false) }
                )
            }
            // Content scrolls under the floating glass bottom bar — keep the tail reachable.
            Spacer(modifier = Modifier.height(96.dp))

        }

        // Floating avatar — sits in its header slot while expanded and flies into the
        // app bar's top-left corner as the user scrolls down (and back on scroll up).
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    val progress = collapseProgress(scrollState.value)
                    val scale = lerp(1f, 0.4f, progress)
                    scaleX = scale
                    scaleY = scale
                    // Expanded center: (width/2, 36dp + 50dp - scroll) — matches the header slot.
                    // Docked center: 16dp from the left, vertically centered in the 64dp app bar above.
                    val startCy = 86.dp.toPx() - scrollState.value
                    val endCy = -32.dp.toPx()
                    val endCx = 16.dp.toPx() + 50.dp.toPx() * 0.4f
                    translationX = (endCx - widthPx / 2f) * progress
                    translationY = lerp(startCy, endCy, progress) - 50.dp.toPx()
                }
        ) {
            RoundImage(
                user = state.getProfile,
                onImageClicked = { showGalleryOrCameraDialog = true }
            )
        }
        FreeLoading(state.isLoading)
    }
}

/** 0 = expanded header avatar, 1 = docked in the app bar; eased over the 130dp collapse range. */
private fun Density.collapseProgress(scroll: Int): Float =
    FastOutSlowInEasing.transform((scroll / 130.dp.toPx()).coerceIn(0f, 1f))

/**
 * Premium upsell / status card on the Profile screen. Shows a "Get Premium" CTA
 * for standard users, or the active-until + remaining credits for members.
 */
@Composable
private fun PremiumProfileCard(
    premiumUntil: String?,
    boostCredits: Int,
    onClick: () -> Unit,
) {
    val isPremium = premiumUntil?.let {
        runCatching {
            java.time.LocalDateTime.parse(it, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .isAfter(java.time.LocalDateTime.now())
        }.getOrDefault(false)
    } ?: false

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    if (isPremium) listOf(PremiumGold, PremiumGoldDark)
                    else listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.78f))
                )
            )
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(
            painter = painterResource(R.drawable.ic_premium_crown_flat),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            androidx.compose.material3.Text(
                text = stringResource(if (isPremium) R.string.premium_title else R.string.get_premium),
                fontFamily = robotoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.White
            )
            androidx.compose.material3.Text(
                text = if (isPremium) stringResource(R.string.premium_credits_left, boostCredits)
                else stringResource(R.string.premium_tagline),
                fontFamily = robotoFontFamily,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
        androidx.compose.material3.Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White
        )
    }
}

@Composable
fun RoundImage(
    modifier: Modifier = Modifier,
    user: User?,
    onImageClicked: () -> Unit
) {
    var isLoading by remember {
        mutableStateOf(true)
    }
    var isError by remember {
        mutableStateOf(false)
    }
    val url = "${BuildConfig.BASE_URL}user/image/${user?.profileUrl}"
    val imageLoader = rememberAsyncImagePainter(model = url,
        onState = { state ->
            isLoading = state is AsyncImagePainter.State.Loading
            isError = state is AsyncImagePainter.State.Error
        })
    Box(
        modifier = modifier
            .width(100.dp)
            .height(100.dp)
            .clickable {
                onImageClicked.invoke()
            },
    ) {

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(50.dp),
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Image(
            painter = if (isError.not()) imageLoader else painterResource(id = R.drawable.user),
            contentDescription = null,
            modifier = modifier
                .fillMaxSize()
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                .border(
                    width = 2.dp,
                    color = Color.LightGray,
                    shape = CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )

        Image(
            imageVector = Icons.Filled.Edit,
            contentDescription = null,
            modifier = modifier
                .height(37.dp)
                .width(37.dp)
                .padding(4.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(color = MaterialTheme.colorScheme.primary)
                .padding(4.dp),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary)
        )
    }
}


@Composable
fun AboutAppAndContactWithUs(toHelp: () -> Unit = {}) {
    var showAbout by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        ProfileColumnItem(
            imageVector = Icons.Filled.Warning,
            title = stringResource(id = R.string.about_app),
            onItemClicked = { showAbout = true }
        )
        Divider(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(CircleShape),
            thickness = 0.5.dp
        )
        ProfileColumnItem(
            imageVector = Icons.Filled.Help,
            title = stringResource(id = R.string.technical_assistance),
            onItemClicked = toHelp
        )
    }

    if (showAbout) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(stringResource(id = R.string.app_name)) },
            text = {
                Text(
                    stringResource(id = R.string.about_version) +
                            ": " + uz.promo.selling.BuildConfig.VERSION_NAME +
                            "\nselling.uz"
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showAbout = false }) {
                    Text(stringResource(id = R.string.ok))
                }
            }
        )
    }
}

@Composable
fun ProfileUpdatePasswordAndProfile(
    updateProfile: () -> Unit,
    updatePassword: () -> Unit,
    toNotifications: () -> Unit,
    toNotificationSettings: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        ProfileColumnItem(
            imageVector = Icons.Filled.Settings,
            title = stringResource(id = R.string.update_profile),
            onItemClicked = updateProfile
        )
        Divider(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(CircleShape),
            thickness = 0.5.dp
        )
        ProfileColumnItem(
            imageVector = Icons.Filled.Password,
            title = stringResource(id = R.string.password_update),
            onItemClicked = updatePassword
        )
        Divider(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(CircleShape),
            thickness = 0.5.dp
        )
        ProfileColumnItem(
            imageVector = Icons.Filled.Notifications,
            title = stringResource(id = R.string.notifications),
            onItemClicked = toNotifications
        )
        Divider(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(CircleShape),
            thickness = 0.5.dp
        )
        ProfileColumnItem(
            imageVector = Icons.Filled.NotificationsActive,
            title = stringResource(id = R.string.notif_settings),
            onItemClicked = toNotificationSettings
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogOut(
    logOut: () -> Unit,
    forgotPassword: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showBottomSheet by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshDeletionRequest()
        viewModel.refreshPhoneAbility()
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        ProfileColumnItem(
            imageVector = Icons.Filled.Password,
            title = stringResource(id = R.string.forgot_password),
            onItemClicked = forgotPassword
        )
        Divider(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(CircleShape),
            thickness = 0.5.dp
        )
        ProfileColumnItem(
            imageVector = Icons.Filled.Logout,
            title = stringResource(id = R.string.logout),
            onItemClicked = {
                showBottomSheet = true
            }
        )
        Divider(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(CircleShape),
            thickness = 0.5.dp
        )
        // Only while there is something to gain: hidden once the number is
        // proved, and hidden when Telegram cannot reach it, so the row never
        // opens a sheet that has to fail.
        if (!viewModel.phoneVerified && !viewModel.phone.verified &&
            viewModel.phone.available == true
        ) {
            ProfileColumnItem(
                imageVector = Icons.Filled.VerifiedUser,
                title = stringResource(id = R.string.phone_verify_profile),
                onItemClicked = { viewModel.phone.open() }
            )
            Divider(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .clip(CircleShape),
                thickness = 0.5.dp
            )
        }
        // Required by both stores. Nothing is erased on tap: the request is
        // reviewed first, and the account keeps working until it is approved.
        ProfileColumnItem(
            imageVector = Icons.Filled.DeleteForever,
            title = stringResource(
                id = if (viewModel.deletionPending) R.string.delete_account_pending
                else R.string.delete_account
            ),
            onItemClicked = { showDeleteAccountDialog = true }
        )

    }

    val phone = viewModel.phone
    if (phone.sheetVisible) {
        val ctx = context
        PhoneVerifySheet(
            initialPhone = SharedPref.phoneNumber,
            isSending = phone.sending,
            isVerifying = phone.verifying,
            codeSent = phone.codeSent,
            error = phone.error,
            onSendCode = phone::sendCode,
            onVerify = {
                phone.verify(it) {
                    Toast.makeText(
                        ctx, ctx.getString(R.string.phone_verified_done), Toast.LENGTH_LONG
                    ).show()
                }
            },
            onDismiss = phone::dismiss
        )
    }

    if (showDeleteAccountDialog) {
        val pending = viewModel.deletionPending
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = {
                Text(
                    stringResource(
                        if (pending) R.string.delete_account_pending_title
                        else R.string.delete_account_title
                    )
                )
            },
            text = {
                Text(
                    stringResource(
                        if (pending) R.string.delete_account_pending_body
                        else R.string.delete_account_body
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAccountDialog = false
                    val ctx = context
                    if (pending) {
                        viewModel.withdrawAccountDeletion { ok ->
                            if (ok) Toast.makeText(
                                ctx, ctx.getString(R.string.delete_account_withdrawn),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        viewModel.requestAccountDeletion { ok ->
                            if (ok) Toast.makeText(
                                ctx, ctx.getString(R.string.delete_account_requested),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }) {
                    Text(
                        stringResource(
                            if (pending) R.string.delete_account_withdraw
                            else R.string.delete_account_confirm
                        ),
                        color = if (pending) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(stringResource(R.string.chat_cancel))
                }
            }
        )
    }

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showBottomSheet = false
            },
            sheetState = sheetState
        ) {
            Text(
                text = stringResource(id = R.string.log_out),
                fontWeight = FontWeight.Normal,
                fontFamily = robotoFontFamily,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            Spacer(modifier = Modifier.height(MaterialTheme.spacing.dimen12Dp))

            Button(
                onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            showBottomSheet = false
                            logOut.invoke()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = MaterialTheme.spacing.dimen16Dp)
            ) {
                Text(
                    text = stringResource(id = R.string.logout),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(modifier = Modifier.height(MaterialTheme.spacing.dimen24Dp))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLanguage(
    restartApp: () -> Unit
) {

    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var showBottomSheet by remember { mutableStateOf(false) }

    ProfileColumnItem(
        imageVector = ImageVector.vectorResource(id = appLanguageNameRes(SharedPref.language)),
        title = stringResource(id = R.string.app_language),
        desc = appLanguageName(SharedPref.language),
        onItemClicked = {
            showBottomSheet = true
        },
        language = true
    )

    val context = LocalContext.current
    val languageSelectListener = remember {
        mutableStateOf(SharedPref.language)
    }
    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showBottomSheet = false
            },
            sheetState = sheetState
        ) {
            RadioGroupExample(
                onLanguageSelected = {
                    languageSelectListener.value = it
                }
            )
            Spacer(modifier = Modifier.height(MaterialTheme.spacing.dimen12Dp))
            Button(
                onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            showBottomSheet = false
                            if (SharedPref.language != languageSelectListener.value) {
                                SharedPref.language = languageSelectListener.value
                                LocaleManager.setLocale(context, languageSelectListener.value)
                                restartApp.invoke()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = MaterialTheme.spacing.dimen16Dp)
            ) {
                Text(
                    text = stringResource(id = R.string.continuee),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(modifier = Modifier.height(MaterialTheme.spacing.dimen24Dp))
        }
    }
}

@Composable
fun RadioGroupExample(
    onLanguageSelected: (String) -> Unit
) {
    val options = listOf("O'zbekcha", "Русский", "English")
    val selectedOption = remember { mutableStateOf(appLanguageName(SharedPref.language)) }

    Column {
        options.forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .selectable(
                        selected = (option == selectedOption.value),
                        onClick = {
                            selectedOption.value = option
                            onLanguageSelected(reverseAppLanguageName(selectedOption.value))
                        }

                    )
                    .padding(8.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = (option == selectedOption.value),
                    onClick = {}
                )
                Text(
                    text = option,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
    }
}

@Composable
fun ProfileColumnItem(
    imageVector: ImageVector,
    title: String,
    desc: String = "",
    onItemClicked: () -> Unit,
    language: Boolean = false
) {
    Row(
        modifier = Modifier
            .clickable { onItemClicked() }
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = MaterialTheme.spacing.dimen16Dp),
        verticalAlignment = Alignment.CenterVertically) {
        // Icon in a tinted rounded box — same chip style as the premium
        // screen's feature list.
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            if (language) {
                Image(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape),
                    imageVector = imageVector, contentDescription = null,
                )
            } else {
                Image(
                    modifier = Modifier.size(18.dp),
                    imageVector = imageVector, contentDescription = null,
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
                )
            }
        }
        Spacer(modifier = Modifier.width(MaterialTheme.spacing.dimen12Dp))
        TextThin(title = title)
        Spacer(modifier = Modifier.weight(1f))
        TextNormal16(title = desc)
        Spacer(modifier = Modifier.width(MaterialTheme.spacing.dimen12Dp))
        Image(
            imageVector = Icons.Filled.KeyboardArrowRight, contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)

        )
    }
}

@Composable
fun ProfileSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.spacing.dimen16Dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = 4.dp,
                    bottom = MaterialTheme.spacing.dimen8Dp
                )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(color = MaterialTheme.colorScheme.surface),
            content = content
        )
    }
}
