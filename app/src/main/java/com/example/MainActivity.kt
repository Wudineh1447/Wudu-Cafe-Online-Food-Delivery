package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.WuduAiViewModel
import com.example.ai.configureAppCheck
import com.example.data.model.AppNotification
import com.example.data.model.AppPortal
import com.example.data.remote.WuduCafeRepository
import com.example.notifications.WuduNotificationHelper
import com.example.ui.admin.AdminMenuAndRidersScreen
import com.example.ui.admin.AdminOrdersScreen
import com.example.ui.admin.AdminPaymentsScreen
import com.example.ui.auth.AppPreferences
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.BiometricAvailability
import com.example.ui.auth.WelcomeScreen
import com.example.ui.auth.checkBiometricAvailability
import com.example.ui.auth.findActivity
import com.example.ui.auth.launchBiometricPrompt
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.components.LiveNotificationBanner
import com.example.ui.components.NotificationsBottomSheet
import com.example.ui.components.PortalSwitcherSheet
import com.example.ui.components.ThemeToggleCircleButton
import com.example.ui.components.WuduAiBaristaSheet
import com.example.ui.customer.CheckoutBottomSheet
import com.example.ui.customer.CustomerAccountScreen
import com.example.ui.customer.CustomerMenuScreen
import com.example.ui.customer.CustomerOrdersScreen
import com.example.ui.customer.LocalCustomerSessionHost
import com.example.ui.owner.OwnerConsoleHost
import com.example.ui.rider.RiderDashboardScreen
import com.example.ui.state.UiState
import com.example.ui.state.WuduCafeViewModel
import com.example.ui.theme.AdminIndigo
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.RiderTeal
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.WuduCafeTheme
import com.example.update.AppUpdateCheckState
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private var launchedTargetPortal by mutableStateOf<AppPortal?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        handleNotificationIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val appPrefs = AppPreferences(this)
        setContent {
            var useSystemFont by remember { mutableStateOf(appPrefs.isUseSystemFont()) }
            var useBlackTheme by remember { mutableStateOf(appPrefs.isBlackThemeEnabled()) }
            WuduCafeTheme(
                darkTheme = true,
                useBlackTheme = useBlackTheme,
                useSystemFont = useSystemFont
            ) {
                WuduCafeAppRoot(
                    appPrefs = appPrefs,
                    useSystemFont = useSystemFont,
                    onUseSystemFontChanged = { enabled ->
                        useSystemFont = enabled
                        appPrefs.setUseSystemFont(enabled)
                    },
                    useBlackTheme = useBlackTheme,
                    onUseBlackThemeChanged = { enabled ->
                        useBlackTheme = enabled
                        appPrefs.setBlackThemeEnabled(enabled)
                    },
                    launchedTargetPortal = launchedTargetPortal,
                    onConsumedTargetPortal = { launchedTargetPortal = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val portalName = intent?.getStringExtra(WuduNotificationHelper.EXTRA_TARGET_PORTAL) ?: return
        launchedTargetPortal = AppPortal.entries.firstOrNull { it.name == portalName }
    }
}

@Composable
fun WuduCafeAppRoot(
    appPrefs: AppPreferences,
    useSystemFont: Boolean,
    onUseSystemFontChanged: (Boolean) -> Unit,
    useBlackTheme: Boolean,
    onUseBlackThemeChanged: (Boolean) -> Unit,
    launchedTargetPortal: AppPortal? = null,
    onConsumedTargetPortal: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val initialLocalAccount = remember(appPrefs) { appPrefs.getActiveLocalAccount() }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var activeLocalAccount by remember { mutableStateOf(initialLocalAccount) }
    var hasSeenWelcome by remember { mutableStateOf(appPrefs.hasSeenWelcome()) }
    var isBrowsingGuestMenu by remember { mutableStateOf(false) }
    var authStartInSignUp by remember { mutableStateOf(false) }
    var justSignedOut by remember { mutableStateOf(false) }
    var pendingRegName by remember { mutableStateOf("") }
    var pendingRegPhone by remember { mutableStateOf("") }

    var biometricEnabled by remember { mutableStateOf(appPrefs.isBiometricEnabled()) }
    var savedBioLabel by remember {
        mutableStateOf(
            appPrefs.getBiometricAccountEmail()
                .ifBlank { appPrefs.getLastAccountPhone() }
                .ifBlank { appPrefs.getBiometricAccountName() }
        )
    }
    var sessionUnlocked by remember {
        mutableStateOf(
            !biometricEnabled || (currentUser == null && initialLocalAccount == null)
        )
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var updateCheckState by remember { mutableStateOf<AppUpdateCheckState>(AppUpdateCheckState.Idle) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var lastNotifiedVersionCode by remember { mutableIntStateOf(0) }
    var lastCheckElapsedMs by remember { mutableLongStateOf(0L) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    val triggerUpdateCheck: (Boolean) -> Unit = { manual ->
        if (!isCheckingUpdate) {
            val now = System.currentTimeMillis()
            val shouldCheck = manual || lastCheckElapsedMs == 0L || (now - lastCheckElapsedMs >= 180_000L)
            if (shouldCheck) {
                isCheckingUpdate = true
                lastCheckElapsedMs = now
                scope.launch {
                    try {
                        if (manual) updateCheckState = AppUpdateCheckState.Checking
                        val result = AppUpdateChecker.checkLatestStatus()
                        updateCheckState = result
                        if (result is AppUpdateCheckState.UpdateAvailable) {
                            val info = result.info
                            availableUpdate = info
                            if (manual || lastNotifiedVersionCode < info.latestVersionCode) {
                                showUpdateDialog = true
                            }
                            if (lastNotifiedVersionCode < info.latestVersionCode) {
                                lastNotifiedVersionCode = info.latestVersionCode
                                WuduNotificationHelper.showAppUpdateNotification(
                                    context = context,
                                    versionName = info.latestVersionName,
                                    versionCode = info.latestVersionCode,
                                    apkUrl = info.apkUrl,
                                    releaseNotes = info.releaseNotes
                                )
                            }
                        } else if (result is AppUpdateCheckState.UpToDate) {
                            availableUpdate = null
                        }
                    } finally {
                        isCheckingUpdate = false
                    }
                }
            }
        }
    }

    val downloadUpdate: (AppUpdateInfo, Boolean) -> Unit = { info, useMirror ->
        AppUpdateChecker.openApkUpdateDownload(context, info, useMirror)
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            WuduNotificationHelper.ensureChannels(context.applicationContext)
        }
        delay(3000L)
        triggerUpdateCheck(false)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && lastCheckElapsedMs > 0L) {
                triggerUpdateCheck(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val performSignOut: () -> Unit = {
        justSignedOut = true
        sessionUnlocked = true
        isBrowsingGuestMenu = false
        authStartInSignUp = false
        activeLocalAccount = null
        appPrefs.clearActiveLocalAccount()
        signOutUser(credentialManager, scope)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!hasSeenWelcome && currentUser == null && activeLocalAccount == null && !isBrowsingGuestMenu && !justSignedOut) {
            WelcomeScreen(
                useBlackTheme = useBlackTheme,
                onToggleTheme = { onUseBlackThemeChanged(!useBlackTheme) },
                useSystemFont = useSystemFont,
                onGetStarted = {
                    appPrefs.setHasSeenWelcome(true)
                    hasSeenWelcome = true
                }
            )
        } else if (currentUser != null) {
        if (biometricEnabled && !sessionUnlocked) {
            BiometricLockScreen(
                accountLabel = currentUser?.email ?: savedBioLabel,
                useBlackTheme = useBlackTheme,
                onToggleTheme = { onUseBlackThemeChanged(!useBlackTheme) },
                onUnlocked = { sessionUnlocked = true },
                onSignOut = performSignOut
            )
        } else {
            val uid = currentUser!!.uid
            key(uid) {
                WuduCafeConnectedHost(
                    currentUserId = uid,
                    appPrefs = appPrefs,
                    biometricEnabled = biometricEnabled,
                    onBiometricEnabledChanged = { enabled ->
                        biometricEnabled = enabled
                        appPrefs.setBiometricEnabled(enabled)
                        if (enabled) {
                            val name = currentUser?.displayName ?: "Wudu Guest"
                            val email = currentUser?.email ?: ""
                            appPrefs.saveBiometricAccountInfo(name, email)
                            savedBioLabel = email.ifBlank { name }
                        }
                        sessionUnlocked = true
                    },
                    useSystemFont = useSystemFont,
                    onUseSystemFontChanged = onUseSystemFontChanged,
                    useBlackTheme = useBlackTheme,
                    onToggleTheme = onUseBlackThemeChanged,
                    updateCheckState = updateCheckState,
                    onCheckForUpdates = { triggerUpdateCheck(true) },
                    onDownloadUpdate = downloadUpdate,
                    pendingRegName = pendingRegName,
                    pendingRegPhone = pendingRegPhone,
                    onConsumedPendingRegistration = {
                        pendingRegName = ""
                        pendingRegPhone = ""
                    },
                    onSignOut = performSignOut,
                    launchedTargetPortal = launchedTargetPortal,
                    onConsumedTargetPortal = onConsumedTargetPortal
                )
            }
        }
    } else if (activeLocalAccount != null) {
        if (biometricEnabled && !sessionUnlocked) {
            BiometricLockScreen(
                accountLabel = activeLocalAccount?.phoneE164 ?: savedBioLabel,
                useBlackTheme = useBlackTheme,
                onToggleTheme = { onUseBlackThemeChanged(!useBlackTheme) },
                onUnlocked = { sessionUnlocked = true },
                onSignOut = performSignOut
            )
        } else {
            key(activeLocalAccount!!.nineDigits) {
                LocalCustomerSessionHost(
                    localAccount = activeLocalAccount,
                    isGuestMode = false,
                    appPrefs = appPrefs,
                    biometricEnabled = biometricEnabled,
                    onBiometricEnabledChanged = { enabled ->
                        biometricEnabled = enabled
                        appPrefs.setBiometricEnabled(enabled)
                        if (enabled) {
                            val rec = activeLocalAccount!!
                            appPrefs.saveLastUserContact(rec.fullName, "", rec.phoneE164)
                            savedBioLabel = rec.phoneE164
                        }
                        sessionUnlocked = true
                    },
                    useSystemFont = useSystemFont,
                    onUseSystemFontChanged = onUseSystemFontChanged,
                    useBlackTheme = useBlackTheme,
                    onToggleTheme = onUseBlackThemeChanged,
                    updateCheckState = updateCheckState,
                    onCheckForUpdates = { triggerUpdateCheck(true) },
                    onDownloadUpdate = downloadUpdate,
                    onUpdateLocalProfile = { updated -> activeLocalAccount = updated },
                    onConnectGoogleAccount = { onError ->
                        val rec = activeLocalAccount
                        if (rec != null) {
                            pendingRegName = rec.fullName
                            pendingRegPhone = rec.phoneE164
                        }
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                justSignedOut = false
                                sessionUnlocked = true
                                currentUser = Firebase.auth.currentUser
                            },
                            onAuthError = { msg -> onError(msg) },
                            scope = scope,
                            onAuthCancelled = { onError("Google sign-in was cancelled.") }
                        )
                    },
                    onRequestLogin = performSignOut,
                    onSignOut = performSignOut
                )
            }
        }
    } else if (isBrowsingGuestMenu) {
        LocalCustomerSessionHost(
            localAccount = null,
            isGuestMode = true,
            appPrefs = appPrefs,
            biometricEnabled = false,
            onBiometricEnabledChanged = {},
            useSystemFont = useSystemFont,
            onUseSystemFontChanged = onUseSystemFontChanged,
            useBlackTheme = useBlackTheme,
            onToggleTheme = onUseBlackThemeChanged,
            updateCheckState = updateCheckState,
            onCheckForUpdates = { triggerUpdateCheck(true) },
            onDownloadUpdate = downloadUpdate,
            onUpdateLocalProfile = {},
            onRequestLogin = {
                authStartInSignUp = false
                isBrowsingGuestMenu = false
            },
            onRequestCreateAccount = {
                authStartInSignUp = true
                isBrowsingGuestMenu = false
            },
            onSignOut = {
                authStartInSignUp = false
                isBrowsingGuestMenu = false
            }
        )
    } else {
        AuthScreen(
            appPrefs = appPrefs,
            justSignedOut = justSignedOut,
            startInSignUpMode = authStartInSignUp,
            biometricEnabled = biometricEnabled,
            savedAccountLabel = savedBioLabel,
            useSystemFont = useSystemFont,
            onToggleSystemFont = onUseSystemFontChanged,
            useBlackTheme = useBlackTheme,
            onToggleTheme = onUseBlackThemeChanged,
            onSavePendingRegistration = { name, phone ->
                pendingRegName = name
                pendingRegPhone = phone
            },
            onBiometricSignInUnlocked = {
                sessionUnlocked = true
                justSignedOut = false
                authStartInSignUp = false
            },
            onLocalAuthSuccess = { record ->
                justSignedOut = false
                sessionUnlocked = true
                isBrowsingGuestMenu = false
                authStartInSignUp = false
                activeLocalAccount = record
                savedBioLabel = record.phoneE164
            },
            onBrowseHome = {
                authStartInSignUp = false
                isBrowsingGuestMenu = true
            },
            onAuthSuccess = {
                justSignedOut = false
                sessionUnlocked = true
                isBrowsingGuestMenu = false
                authStartInSignUp = false
                val user = Firebase.auth.currentUser
                currentUser = user
                if (user != null) {
                    appPrefs.saveLastUserContact(
                        name = user.displayName.orEmpty(),
                        email = user.email.orEmpty(),
                        phone = pendingRegPhone
                    )
                    savedBioLabel = user.email?.takeIf { it.isNotBlank() }
                        ?: user.displayName?.takeIf { it.isNotBlank() }
                        ?: savedBioLabel
                }
            }
        )
        }

        val pendingUpdate = availableUpdate
        if (pendingUpdate != null && !showUpdateDialog) {
            Surface(
                onClick = { showUpdateDialog = true },
                color = SageSuccess,
                contentColor = Color.White,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp, start = 16.dp, end = 16.dp)
                    .testTag("update_chip_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Update New Version (v${pendingUpdate.latestVersionName})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (pendingUpdate != null && showUpdateDialog) {
            AlertDialog(
                onDismissRequest = { showUpdateDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = SageSuccess,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(stringResource(R.string.update_new_version_title))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "A new improved version of Wudu Cafe (v${pendingUpdate.latestVersionName}) is available for Customers, Admins, and Riders.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (pendingUpdate.releaseNotes.isNotBlank()) {
                            Text(
                                text = pendingUpdate.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val sizePart = pendingUpdate.sizeLabel.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                        Text(
                            text = "Current version: v${BuildConfig.VERSION_NAME}$sizePart",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (pendingUpdate.releaseUrl.isNotBlank() && pendingUpdate.releaseUrl != pendingUpdate.apkUrl) {
                            OutlinedButton(
                                onClick = {
                                    downloadUpdate(pendingUpdate, true)
                                },
                                modifier = Modifier.testTag("update_mirror_button")
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SageSuccess, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Fast Mirror")
                            }
                        }
                        Button(
                            onClick = {
                                downloadUpdate(pendingUpdate, false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = Color.White),
                            modifier = Modifier.testTag("update_now_button")
                        ) {
                            Text("${stringResource(R.string.update_now_button)} (v${pendingUpdate.latestVersionName})")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showUpdateDialog = false },
                        modifier = Modifier.testTag("update_later_button")
                    ) {
                        Text(stringResource(R.string.update_later_button))
                    }
                }
            )
        }
    }
}

@Composable
private fun BiometricLockScreen(
    accountLabel: String,
    useBlackTheme: Boolean,
    onToggleTheme: () -> Unit,
    onUnlocked: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val triggerPrompt: () -> Unit = {
        val activity = context.findActivity() as? FragmentActivity
        if (activity != null) {
            errorMsg = null
            launchBiometricPrompt(
                activity = activity,
                title = "Unlock Wudu Cafe",
                subtitle = if (accountLabel.isNotBlank()) "Verify Fingerprint or Face for $accountLabel" else "Verify Fingerprint or Face to continue",
                onSuccess = onUnlocked,
                onError = { msg -> errorMsg = msg }
            )
        } else {
            onUnlocked()
        }
    }

    LaunchedEffect(Unit) {
        delay(220L)
        triggerPrompt()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ThemeToggleCircleButton(
                isBlackTheme = useBlackTheme,
                onToggle = onToggleTheme,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 16.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
                    .align(Alignment.Center),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Surface(
                color = TerracottaPrimary.copy(alpha = 0.14f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "Biometric verification",
                        tint = TerracottaPrimary,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Wudu Cafe Locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (accountLabel.isNotBlank()) {
                    "Verify Fingerprint or Face Unlock to access $accountLabel"
                } else {
                    "Verify Fingerprint or Face Unlock to continue"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            errorMsg?.let { msg ->
                Spacer(Modifier.height(12.dp))
                Text(msg, style = MaterialTheme.typography.bodySmall, color = CrimsonError, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = triggerPrompt,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("biometric_unlock_button")
            ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Unlock with Fingerprint / Face", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
            }
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector, val badgeCount: Int = 0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WuduCafeConnectedHost(
    currentUserId: String,
    appPrefs: AppPreferences,
    biometricEnabled: Boolean,
    onBiometricEnabledChanged: (Boolean) -> Unit,
    useSystemFont: Boolean,
    onUseSystemFontChanged: (Boolean) -> Unit,
    useBlackTheme: Boolean = false,
    onToggleTheme: (Boolean) -> Unit = {},
    updateCheckState: AppUpdateCheckState = AppUpdateCheckState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (AppUpdateInfo, Boolean) -> Unit = { _, _ -> },
    pendingRegName: String,
    pendingRegPhone: String,
    onConsumedPendingRegistration: () -> Unit,
    onSignOut: () -> Unit,
    launchedTargetPortal: AppPortal? = null,
    onConsumedTargetPortal: () -> Unit = {}
) {
    val context = LocalContext.current
    val biometricAvailability = remember(context) { checkBiometricAvailability(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WuduNotificationHelper.hasNotificationPermission(context)
        ) {
            delay(600L)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val viewModel: WuduCafeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WuduCafeViewModel(
                    repository = WuduCafeRepository(db, Firebase.auth),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val aiViewModel: WuduAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { WuduAiViewModel() }
        }
    )

    LaunchedEffect(currentUserId, pendingRegName, pendingRegPhone) {
        if (pendingRegName.isNotBlank() || pendingRegPhone.isNotBlank()) {
            viewModel.syncPendingRegistration(pendingRegName, pendingRegPhone)
            onConsumedPendingRegistration()
        }
    }

    val activePortal by viewModel.activePortal.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val riderProfile by viewModel.riderProfile.collectAsStateWithLifecycle()

    LaunchedEffect(userProfile?.email, userProfile?.displayName, userProfile?.phone) {
        val profile = userProfile
        val authUser = Firebase.auth.currentUser
        appPrefs.saveLastUserContact(
            name = profile?.displayName?.takeIf { it.isNotBlank() } ?: authUser?.displayName.orEmpty(),
            email = profile?.email?.takeIf { it.isNotBlank() } ?: authUser?.email.orEmpty(),
            phone = profile?.phone.orEmpty()
        )
    }

    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val promotionsState by viewModel.promotions.collectAsStateWithLifecycle()
    val addressesState by viewModel.addresses.collectAsStateWithLifecycle()
    val wishlistState by viewModel.wishlist.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrders.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val adminNotificationsState by viewModel.adminNotifications.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviews.collectAsStateWithLifecycle()

    val adminOrdersState by viewModel.adminOrders.collectAsStateWithLifecycle()
    val adminPaymentsState by viewModel.adminPayments.collectAsStateWithLifecycle()
    val adminRidersState by viewModel.adminRiders.collectAsStateWithLifecycle()
    val adminEmployeesState by viewModel.adminEmployees.collectAsStateWithLifecycle()
    val adminCustomersState by viewModel.adminCustomers.collectAsStateWithLifecycle()

    val availablePickupsState by viewModel.availablePickups.collectAsStateWithLifecycle()
    val riderAssignedState by viewModel.riderAssignedOrders.collectAsStateWithLifecycle()

    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val appliedPromo by viewModel.appliedPromo.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()
    val wishlistItems = (wishlistState as? UiState.Success)?.data.orEmpty()
    val wishlistIds = remember(wishlistItems) { wishlistItems.map { it.productId }.toSet() }
    val customersList = (adminCustomersState as? UiState.Success)?.data.orEmpty()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val aiComboState by aiViewModel.comboState.collectAsStateWithLifecycle()
    val adminBriefState by aiViewModel.adminBriefState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var activeBannerNotification by remember { mutableStateOf<AppNotification?>(null) }
    LaunchedEffect(Unit) {
        viewModel.newNotificationAlerts.collect { alert ->
            WuduNotificationHelper.showNotification(context, alert)
            activeBannerNotification = alert
        }
    }
    LaunchedEffect(activeBannerNotification?.id) {
        if (activeBannerNotification != null) {
            delay(4500L)
            activeBannerNotification = null
        }
    }

    val isOwnerAccount = viewModel.isOwner
    var ownerViewingCafeApp by remember(currentUserId, isOwnerAccount) { mutableStateOf(false) }

    var customerTab by remember { mutableIntStateOf(0) }
    var adminTab by remember { mutableIntStateOf(0) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showPortalSheet by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    if (isOwnerAccount && !ownerViewingCafeApp) {
        val ownerAllOrdersState by viewModel.ownerAllOrders.collectAsStateWithLifecycle()
        val ownerAllPaymentsState by viewModel.ownerAllPayments.collectAsStateWithLifecycle()
        val ownerAllCustomersState by viewModel.ownerAllCustomers.collectAsStateWithLifecycle()
        val ownerAdminsState by viewModel.ownerAdmins.collectAsStateWithLifecycle()
        val isPrimaryAdminRevoked by viewModel.isPrimaryAdminRevoked.collectAsStateWithLifecycle()
        val ownerEmployeesState by viewModel.ownerEmployees.collectAsStateWithLifecycle()
        val ownerExpensesState by viewModel.ownerExpenses.collectAsStateWithLifecycle()
        val ownerManualIncomesState by viewModel.ownerManualIncomes.collectAsStateWithLifecycle()

        val toggleOwnerBiometric: (Boolean) -> Unit = { wantEnabled ->
            if (!wantEnabled) {
                onBiometricEnabledChanged(false)
            } else {
                val activity = context as? FragmentActivity
                if (activity != null) {
                    launchBiometricPrompt(
                        activity = activity,
                        title = "Enable Fingerprint / Face Sign-In",
                        subtitle = "Verify your biometric to lock Owner Console",
                        onSuccess = {
                            val name = userProfile?.displayName ?: "Wudu Owner"
                            val email = Firebase.auth.currentUser?.email ?: WuduCafeRepository.OWNER_EMAIL
                            appPrefs.saveBiometricAccountInfo(name, email)
                            onBiometricEnabledChanged(true)
                        },
                        onError = { /* User cancelled or hardware issue */ }
                    )
                }
            }
        }

        OwnerConsoleHost(
            ownerEmail = Firebase.auth.currentUser?.email ?: WuduCafeRepository.OWNER_EMAIL,
            snackbarHostState = snackbarHostState,
            ordersState = ownerAllOrdersState,
            paymentsState = ownerAllPaymentsState,
            expensesState = ownerExpensesState,
            manualIncomesState = ownerManualIncomesState,
            employeesState = ownerEmployeesState,
            adminsState = ownerAdminsState,
            isPrimaryAdminRevoked = isPrimaryAdminRevoked,
            ridersState = adminRidersState,
            customersState = ownerAllCustomersState,
            isSubmitting = isSubmitting,
            biometricEnabled = biometricEnabled,
            biometricAvailability = biometricAvailability,
            useSystemFont = useSystemFont,
            useBlackTheme = useBlackTheme,
            updateCheckState = updateCheckState,
            onToggleBiometric = toggleOwnerBiometric,
            onToggleSystemFont = onUseSystemFontChanged,
            onToggleTheme = onToggleTheme,
            onCheckForUpdates = onCheckForUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onSaveExpense = { id, title, cat, amount, notes, done ->
                viewModel.ownerSaveExpense(id, title, cat, amount, notes, done)
            },
            onDeleteExpense = { viewModel.ownerDeleteExpense(it) },
            onSaveIncome = { id, title, src, amount, notes, done ->
                viewModel.ownerSaveManualIncome(id, title, src, amount, notes, done)
            },
            onDeleteIncome = { viewModel.ownerDeleteManualIncome(it) },
            onHireAdmin = { uid, email, name, done ->
                viewModel.ownerHireAdmin(uid, email, name, done)
            },
            onRevokeAdmin = { uid, email -> viewModel.ownerRevokeAdmin(uid, email) },
            onOpenCafeView = { ownerViewingCafeApp = true },
            onSignOut = onSignOut
        )
        return
    }

    LaunchedEffect(launchedTargetPortal, isAdmin, riderProfile) {
        val target = launchedTargetPortal ?: return@LaunchedEffect
        val allowed = when (target) {
            AppPortal.CUSTOMER -> true
            AppPortal.ADMIN -> isAdmin
            AppPortal.RIDER -> riderProfile?.approved == true
        }
        if (allowed) {
            viewModel.switchPortal(target)
            if (target == AppPortal.CUSTOMER) customerTab = 1
            if (target == AppPortal.ADMIN) adminTab = 0
        }
        onConsumedTargetPortal()
    }

    BackHandler(
        enabled = showNotificationsSheet || showAiSheet || showCheckoutSheet || showPortalSheet || customerTab != 0 || activePortal != AppPortal.CUSTOMER || (isOwnerAccount && ownerViewingCafeApp)
    ) {
        when {
            showNotificationsSheet -> showNotificationsSheet = false
            showAiSheet -> showAiSheet = false
            showCheckoutSheet -> showCheckoutSheet = false
            showPortalSheet -> showPortalSheet = false
            activePortal == AppPortal.CUSTOMER && customerTab != 0 -> customerTab = 0
            activePortal != AppPortal.CUSTOMER -> viewModel.switchPortal(AppPortal.CUSTOMER)
            isOwnerAccount && ownerViewingCafeApp -> ownerViewingCafeApp = false
        }
    }

    val allUserNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val customerNotifications = remember(allUserNotifications) {
        allUserNotifications.filter { it.parsedPortal() == AppPortal.CUSTOMER }
    }
    val riderNotifications = remember(allUserNotifications) {
        allUserNotifications.filter { it.parsedPortal() == AppPortal.RIDER }
    }
    val adminNotifications = (adminNotificationsState as? UiState.Success)?.data.orEmpty()

    val isRiderUnlocked = riderProfile?.approved == true
    val canSwitchPortals = isAdmin || isRiderUnlocked

    LaunchedEffect(isAdmin, isRiderUnlocked, activePortal) {
        if ((activePortal == AppPortal.ADMIN && !isAdmin) ||
            (activePortal == AppPortal.RIDER && !isRiderUnlocked)
        ) {
            viewModel.switchPortal(AppPortal.CUSTOMER)
        }
    }

    val customerUnread = customerNotifications.count { !it.read }
    val adminUnread = if (isAdmin) adminNotifications.count { !it.read } else 0
    val riderUnread = if (isRiderUnlocked) riderNotifications.count { !it.read } else 0
    val totalUnreadNotifications = customerUnread + adminUnread + riderUnread

    val pendingPaymentsCount = (adminPaymentsState as? UiState.Success)?.data?.count {
        it.status == "PENDING_VERIFICATION"
    } ?: 0

    val navigateForNotification: (AppNotification) -> Unit = { notif ->
        if (!notif.read) viewModel.markNotificationRead(notif)
        val portal = notif.parsedPortal()
        when (portal) {
            AppPortal.CUSTOMER -> {
                viewModel.switchPortal(AppPortal.CUSTOMER)
                customerTab = 1
            }
            AppPortal.ADMIN -> if (isAdmin) {
                viewModel.switchPortal(AppPortal.ADMIN)
                adminTab = if (notif.eventType == "PAYMENT_SUBMITTED") 1 else 0
            }
            AppPortal.RIDER -> if (isRiderUnlocked) {
                viewModel.switchPortal(AppPortal.RIDER)
            }
        }
    }

    val tabs = when (activePortal) {
        AppPortal.CUSTOMER -> listOf(
            NavTab("Menu", Icons.Rounded.Coffee),
            NavTab("Orders", Icons.Rounded.ReceiptLong, badgeCount = customerUnread),
            NavTab("Account", Icons.Rounded.Person)
        )
        AppPortal.ADMIN -> listOf(
            NavTab("Orders", Icons.Rounded.Storefront, badgeCount = adminUnread),
            NavTab("Payments", Icons.Rounded.Payments, badgeCount = pendingPaymentsCount),
            NavTab("Menu & Fleet", Icons.Rounded.Inventory2)
        )
        AppPortal.RIDER -> listOf(
            NavTab("Deliveries", Icons.Rounded.DeliveryDining, badgeCount = riderUnread)
        )
    }

    val selectedIndex = when (activePortal) {
        AppPortal.CUSTOMER -> customerTab
        AppPortal.ADMIN -> adminTab
        AppPortal.RIDER -> 0
    }

    val portalAccent = when (activePortal) {
        AppPortal.CUSTOMER -> TerracottaPrimary
        AppPortal.ADMIN -> AdminIndigo
        AppPortal.RIDER -> RiderTeal
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .testTag("top_notifications_bell")
                            ) {
                                if (totalUnreadNotifications > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text(
                                                    text = if (totalUnreadNotifications > 99) "99+" else "$totalUnreadNotifications"
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = "Notifications",
                                            tint = portalAccent
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Notifications",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (canSwitchPortals && activePortal == AppPortal.RIDER) {
                                ThemeToggleCircleButton(
                                    isBlackTheme = useBlackTheme,
                                    onToggle = { onToggleTheme(!useBlackTheme) }
                                )
                            }
                            if (isOwnerAccount && ownerViewingCafeApp) {
                                Surface(
                                    onClick = { ownerViewingCafeApp = false },
                                    color = SaffronGold.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .padding(start = 2.dp)
                                        .testTag("return_to_owner_console_button")
                                ) {
                                    Text(
                                        text = "Owner",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SaffronGold,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Wudu Cafe",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (canSwitchPortals) {
                                Text(
                                    text = "${activePortal.label} Portal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = portalAccent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (canSwitchPortals) {
                            val pillLabel = when {
                                isAdmin -> activePortal.label
                                activePortal == AppPortal.CUSTOMER -> "Rider"
                                else -> "Customer"
                            }
                            Surface(
                                onClick = {
                                    if (isAdmin) {
                                        showPortalSheet = true
                                    } else {
                                        val nextPortal = if (activePortal == AppPortal.CUSTOMER) {
                                            AppPortal.RIDER
                                        } else {
                                            AppPortal.CUSTOMER
                                        }
                                        viewModel.switchPortal(nextPortal)
                                    }
                                },
                                color = portalAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .testTag("top_portal_switcher_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = "Switch workspace",
                                        tint = portalAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = portalAccent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else if (activePortal == AppPortal.RIDER) {
                            ThemeToggleCircleButton(
                                isBlackTheme = useBlackTheme,
                                onToggle = { onToggleTheme(!useBlackTheme) }
                            )
                        }
                        IconButton(
                            onClick = { showSignOutConfirm = true },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("top_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail && tabs.size > 1) {
                    NavigationBar {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedIndex == idx,
                                onClick = {
                                    when (activePortal) {
                                        AppPortal.CUSTOMER -> customerTab = idx
                                        AppPortal.ADMIN -> adminTab = idx
                                        AppPortal.RIDER -> {}
                                    }
                                },
                                icon = {
                                    if (tab.badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${tab.badgeCount}") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && tabs.size > 1) {
                    NavigationRail {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedIndex == idx,
                                onClick = {
                                    when (activePortal) {
                                        AppPortal.CUSTOMER -> customerTab = idx
                                        AppPortal.ADMIN -> adminTab = idx
                                        AppPortal.RIDER -> {}
                                    }
                                },
                                icon = {
                                    if (tab.badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${tab.badgeCount}") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Top
                    ) {
                        when (activePortal) {
                            AppPortal.CUSTOMER -> when (customerTab) {
                                0 -> CustomerMenuScreen(
                                    categoriesState = categoriesState,
                                    productsState = productsState,
                                    promotionsState = promotionsState,
                                    cartItems = cartItems,
                                    wishlistIds = wishlistIds,
                                    isAdmin = isAdmin,
                                    onSeedMenu = { viewModel.seedCatalog() },
                                    onAddToCart = { product, notes, qty -> viewModel.addToCart(product, notes, qty) },
                                    onBuyNow = { product, qty, notes ->
                                        viewModel.addToCart(product, notes, qty)
                                        showCheckoutSheet = true
                                    },
                                    onToggleWishlist = { product, currentlySaved ->
                                        viewModel.toggleWishlist(product, currentlySaved)
                                    },
                                    onUpdateQty = { id, notes, delta -> viewModel.updateCartQuantity(id, notes, delta) },
                                    onOpenCart = { showCheckoutSheet = true },
                                    onOpenAiAssistant = { showAiSheet = true }
                                )
                                1 -> CustomerOrdersScreen(
                                    ordersState = customerOrdersState,
                                    isSubmitting = isSubmitting,
                                    onCancelOrder = { viewModel.cancelOrder(it) },
                                    onConfirmDelivery = { viewModel.customerConfirmDelivery(it) },
                                    onReorder = { order ->
                                        viewModel.reorderToCart(order)
                                        if (viewModel.cartItems.value.isNotEmpty()) {
                                            showCheckoutSheet = true
                                        }
                                    },
                                    onSubmitReview = { order, rating, comment, done ->
                                        viewModel.submitReview(order, rating, comment, done)
                                    }
                                )
                                else -> {
                                    val toggleBiometricAction: (Boolean) -> Unit = { wantEnabled ->
                                        if (!wantEnabled) {
                                            onBiometricEnabledChanged(false)
                                        } else {
                                            val activity = context as? FragmentActivity
                                            if (activity != null) {
                                                launchBiometricPrompt(
                                                    activity = activity,
                                                    title = "Enable Fingerprint / Face Sign-In",
                                                    subtitle = "Verify your biometric to enable lock & quick sign-in",
                                                    onSuccess = {
                                                        val name = userProfile?.displayName ?: "Wudu Guest"
                                                        val email = userProfile?.email ?: ""
                                                        appPrefs.saveBiometricAccountInfo(name, email)
                                                        onBiometricEnabledChanged(true)
                                                    },
                                                    onError = { /* User cancelled or hardware issue */ }
                                                )
                                            }
                                        }
                                    }
                                    CustomerAccountScreen(
                                        userProfile = userProfile,
                                        addressesState = addressesState,
                                        wishlistItems = wishlistItems,
                                        products = allProducts,
                                        notificationsState = notificationsState,
                                        reviewsState = reviewsState,
                                        isSubmitting = isSubmitting,
                                        isPortalSwitcherVisible = canSwitchPortals,
                                        isAdmin = isAdmin,
                                        isRiderUnlocked = isRiderUnlocked,
                                        biometricEnabled = biometricEnabled,
                                        biometricAvailability = biometricAvailability,
                                        useSystemFont = useSystemFont,
                                        useBlackTheme = useBlackTheme,
                                        updateCheckState = updateCheckState,
                                        onSwitchToRider = {
                                            if (isRiderUnlocked) {
                                                viewModel.switchPortal(AppPortal.RIDER)
                                            }
                                        },
                                        onToggleBiometric = toggleBiometricAction,
                                        onToggleSystemFont = onUseSystemFontChanged,
                                        onToggleTheme = onToggleTheme,
                                        onCheckForUpdates = onCheckForUpdates,
                                        onDownloadUpdate = onDownloadUpdate,
                                        onSaveAddress = { label, sub, street, land, phone, def, lat, lng, done ->
                                            viewModel.saveAddress(label, sub, street, land, phone, def, lat, lng, done)
                                        },
                                        onDeleteAddress = { viewModel.deleteAddress(it) },
                                        onAddToCart = { product -> viewModel.addToCart(product) },
                                        onRemoveFromWishlist = { product -> viewModel.toggleWishlist(product, true) },
                                        onUpdateProfile = { name, phone -> viewModel.updateProfileContact(name, phone) },
                                        onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                        onOpenPortalSwitcher = { showPortalSheet = true },
                                        onSignOut = { showSignOutConfirm = true }
                                    )
                                }
                            }

                            AppPortal.ADMIN -> {
                                val toggleAdminBiometric: (Boolean) -> Unit = { wantEnabled ->
                                    if (!wantEnabled) {
                                        onBiometricEnabledChanged(false)
                                    } else {
                                        val activity = context as? FragmentActivity
                                        if (activity != null) {
                                            launchBiometricPrompt(
                                                activity = activity,
                                                title = "Enable Fingerprint / Face Sign-In",
                                                subtitle = "Verify your biometric to enable lock & quick sign-in",
                                                onSuccess = {
                                                    val name = userProfile?.displayName ?: "Wudu Admin"
                                                    val email = userProfile?.email ?: ""
                                                    appPrefs.saveBiometricAccountInfo(name, email)
                                                    onBiometricEnabledChanged(true)
                                                },
                                                onError = { /* User cancelled or hardware issue */ }
                                            )
                                        }
                                    }
                                }
                                when (adminTab) {
                                    0 -> AdminOrdersScreen(
                                        ordersState = adminOrdersState,
                                        ridersState = adminRidersState,
                                        productsCount = allProducts.size,
                                        customersCount = customersList.size,
                                        briefState = adminBriefState,
                                        isSubmitting = isSubmitting,
                                        biometricEnabled = biometricEnabled,
                                        biometricAvailability = biometricAvailability,
                                        useSystemFont = useSystemFont,
                                        useBlackTheme = useBlackTheme,
                                        updateCheckState = updateCheckState,
                                        onToggleBiometric = toggleAdminBiometric,
                                        onToggleSystemFont = onUseSystemFontChanged,
                                        onToggleTheme = onToggleTheme,
                                        onCheckForUpdates = onCheckForUpdates,
                                        onDownloadUpdate = onDownloadUpdate,
                                        onGenerateBrief = { orders -> aiViewModel.generateAdminBrief(orders) },
                                        onAdvanceOrder = { order, nextStatus, rider ->
                                            viewModel.adminAdvanceOrder(order, nextStatus, rider)
                                        },
                                        onSendLocationToRider = { order, lat, lng, done ->
                                            viewModel.adminSendLocationToRider(order, lat, lng, done)
                                        }
                                    )
                                    1 -> AdminPaymentsScreen(
                                        paymentsState = adminPaymentsState,
                                        onVerifyPayment = { pay, approved -> viewModel.adminVerifyPayment(pay, approved) }
                                    )
                                    else -> AdminMenuAndRidersScreen(
                                        categoriesState = categoriesState,
                                        productsState = productsState,
                                        promotionsState = promotionsState,
                                        ridersState = adminRidersState,
                                        employeesState = adminEmployeesState,
                                        customersState = adminCustomersState,
                                        isSubmitting = isSubmitting,
                                        isSelfRider = riderProfile?.approved == true,
                                        biometricEnabled = biometricEnabled,
                                        biometricAvailability = biometricAvailability,
                                        useSystemFont = useSystemFont,
                                        useBlackTheme = useBlackTheme,
                                        updateCheckState = updateCheckState,
                                        onToggleBiometric = toggleAdminBiometric,
                                        onToggleSystemFont = onUseSystemFontChanged,
                                        onToggleTheme = onToggleTheme,
                                        onCheckForUpdates = onCheckForUpdates,
                                        onDownloadUpdate = onDownloadUpdate,
                                        onSeedMenu = { viewModel.seedCatalog() },
                                        onCreateCategory = { name, desc, done ->
                                            viewModel.adminCreateCategory(name, desc, done)
                                        },
                                        onSaveProduct = { pid, cid, cname, name, desc, price, prep, img, imgBase64, feat, act, done ->
                                            viewModel.adminSaveProduct(pid, cid, cname, name, desc, price, prep, img, imgBase64, feat, act, done)
                                        },
                                        onToggleProduct = { viewModel.adminToggleProduct(it) },
                                        onDeleteProduct = { prod, done -> viewModel.adminDeleteProduct(prod, done) },
                                        onSavePromotion = { code, title, desc, pct, minOrder, done ->
                                            viewModel.adminSavePromotion(code, title, desc, pct, minOrder, done)
                                        },
                                        onTogglePromotion = { viewModel.adminTogglePromotion(it) },
                                        onDeletePromotion = { viewModel.adminDeletePromotion(it) },
                                        onRegisterRider = { uid, name, phone, veh, plate, done ->
                                            viewModel.adminRegisterRider(uid, name, phone, veh, plate, done)
                                        },
                                        onToggleRiderApproved = { viewModel.adminToggleRiderApproved(it) },
                                        onActivateSelfRider = { viewModel.adminActivateSelfAsRider() },
                                        onSaveEmployee = { id, name, role, phone, salary, active, notes, done ->
                                            viewModel.adminSaveEmployee(id, name, role, phone, salary, active, notes, done)
                                        },
                                        onToggleEmployeeActive = { viewModel.adminToggleEmployeeActive(it) },
                                        onDeleteEmployee = { viewModel.adminDeleteEmployee(it) }
                                    )
                                }
                            }

                            AppPortal.RIDER -> {
                                val toggleRiderBiometric: (Boolean) -> Unit = { wantEnabled ->
                                    if (!wantEnabled) {
                                        onBiometricEnabledChanged(false)
                                    } else {
                                        val activity = context as? FragmentActivity
                                        if (activity != null) {
                                            launchBiometricPrompt(
                                                activity = activity,
                                                title = "Enable Fingerprint / Face Sign-In",
                                                subtitle = "Verify your biometric to enable lock & quick sign-in",
                                                onSuccess = {
                                                    val name = userProfile?.displayName ?: riderProfile?.name ?: "Wudu Rider"
                                                    val email = userProfile?.email ?: ""
                                                    appPrefs.saveBiometricAccountInfo(name, email)
                                                    onBiometricEnabledChanged(true)
                                                },
                                                onError = { /* User cancelled or hardware issue */ }
                                            )
                                        }
                                    }
                                }
                                RiderDashboardScreen(
                                    riderProfile = riderProfile,
                                    availablePickupsState = availablePickupsState,
                                    assignedOrdersState = riderAssignedState,
                                    biometricEnabled = biometricEnabled,
                                    biometricAvailability = biometricAvailability,
                                    useSystemFont = useSystemFont,
                                    updateCheckState = updateCheckState,
                                    onToggleBiometric = toggleRiderBiometric,
                                    onToggleSystemFont = onUseSystemFontChanged,
                                    onCheckForUpdates = onCheckForUpdates,
                                    onDownloadUpdate = onDownloadUpdate,
                                    onToggleDuty = { viewModel.riderToggleDuty(it) },
                                    onPickUpOrder = { order, lat, lng -> viewModel.riderPickUpOrder(order, lat, lng) },
                                    onUpdateLiveLocation = { order, lat, lng -> viewModel.riderUpdateLiveLocation(order, lat, lng) },
                                    onMarkDelivered = { viewModel.riderMarkDelivered(it) },
                                    onSignOut = { showSignOutConfirm = true }
                                )
                            }
                        }
                    }

                    LiveNotificationBanner(
                        notification = activeBannerNotification,
                        onOpen = { notif ->
                            activeBannerNotification = null
                            navigateForNotification(notif)
                        },
                        onDismiss = { activeBannerNotification = null },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out?") },
            text = { Text("Sign out of Wudu Cafe on this device?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        val promos = (promotionsState as? UiState.Success)?.data.orEmpty()
        val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
        CheckoutBottomSheet(
            cartItems = cartItems,
            promotions = promos,
            appliedPromo = appliedPromo,
            addresses = addresses,
            userProfile = userProfile,
            isSubmitting = isSubmitting,
            onUpdateQty = { id, notes, delta -> viewModel.updateCartQuantity(id, notes, delta) },
            onApplyPromo = { code -> viewModel.applyPromoCode(code, promos) },
            onRemovePromo = { viewModel.removePromo() },
            onPlaceOrder = { name, phone, label, sub, street, land, lat, lng, payMethod, payRef, payerAcc, notes ->
                viewModel.placeOrder(
                    customerName = name,
                    customerPhone = phone,
                    addressLabel = label,
                    subCity = sub,
                    streetDetails = street,
                    landmark = land,
                    deliveryLat = lat,
                    deliveryLng = lng,
                    paymentMethod = payMethod,
                    paymentReference = payRef,
                    payerAccount = payerAcc,
                    orderNotes = notes,
                    onSuccess = {
                        showCheckoutSheet = false
                        customerTab = 1
                    }
                )
            },
            onDismiss = { showCheckoutSheet = false }
        )
    }

    if (showPortalSheet && canSwitchPortals) {
        PortalSwitcherSheet(
            currentPortal = activePortal,
            currentUid = currentUserId,
            isAdminUnlocked = isAdmin,
            isRiderUnlocked = isRiderUnlocked,
            onSelectPortal = { portal -> viewModel.switchPortal(portal) },
            onUnlockSelfAsRider = { viewModel.adminActivateSelfAsRider() },
            onSignOut = { showSignOutConfirm = true },
            onDismiss = { showPortalSheet = false }
        )
    }

    if (showAiSheet) {
        val activeProducts = (productsState as? UiState.Success)?.data.orEmpty()
        WuduAiBaristaSheet(
            messages = aiMessages,
            chatState = aiChatState,
            comboState = aiComboState,
            products = activeProducts,
            onSendMessage = { msg -> aiViewModel.sendBaristaMessage(msg, activeProducts) },
            onGenerateCombo = { mood -> aiViewModel.generateSmartCombo(mood, activeProducts) },
            onAddComboToBag = { comboProducts ->
                comboProducts.forEach { prod -> viewModel.addToCart(prod, "AI Combo") }
            },
            onClearChat = { aiViewModel.clearChat() },
            onDismiss = { showAiSheet = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            activePortal = activePortal,
            isAdminUnlocked = isAdmin,
            isRiderUnlocked = isRiderUnlocked,
            customerNotifications = customerNotifications,
            adminNotifications = adminNotifications,
            riderNotifications = riderNotifications,
            onNotificationClick = { notif ->
                navigateForNotification(notif)
                showNotificationsSheet = false
            },
            onMarkAllRead = { list -> viewModel.markAllNotificationsRead(list) },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}
