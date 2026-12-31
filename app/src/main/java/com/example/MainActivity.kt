package com.example

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.AppLockConfig
import com.example.data.AppLockManager
import com.example.data.AppThemeMode
import com.example.data.FinanceRepository
import com.example.data.GoogleSheetsSyncManager
import com.example.model.DebtEntry
import com.example.model.DebtType
import com.example.model.FinanceTransaction
import com.example.model.NoteEntry
import com.example.model.TaskEntry
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.reminder.NoteReminderScheduler
import com.example.reminder.ReminderReceiver
import com.example.reminder.SuvicharScheduler
import com.example.ui.components.AppLockSettingsSheet
import com.example.ui.components.DebtFormSheet
import com.example.ui.components.GoogleSheetsSettingsSheet
import com.example.ui.components.MandatoryUpdateScreen
import com.example.ui.components.NoteFormSheet
import com.example.ui.components.PersistentSuvicharBanner
import com.example.ui.components.SectionColorsSheet
import com.example.ui.components.TaskFormSheet
import com.example.ui.components.TransactionFormSheet
import com.example.ui.components.UnifiedEntryKind
import com.example.ui.components.UnifiedEntrySheet
import com.example.ui.screens.AppLockSetupScreen
import com.example.ui.screens.AppLockUnlockScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WelcomeSplashScreen
import com.example.ui.theme.PersonalFinanceTheme
import com.example.util.AppUpdateCheckState
import com.example.util.AppUpdateHelper
import com.example.util.AppWallpaperState
import com.example.util.CustomIconHelper
import com.example.util.CustomWallpaperBackground
import com.example.util.DailyThoughts
import com.example.util.LocalAppWallpaper
import com.example.util.RemoteApkInfo
import com.example.util.SuvicharStore
import com.example.util.WallpaperHelper
import com.example.widget.SuvicharWidgetProvider
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import com.example.viewmodel.FinanceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

enum class FinanceTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    REPORTS(R.string.nav_reports, Icons.Filled.Assessment, Icons.Outlined.Assessment),
    HISTORY(R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    SAVINGS(R.string.nav_savings, Icons.Filled.Savings, Icons.Outlined.Savings),
    CATEGORIES(R.string.nav_categories, Icons.Filled.Category, Icons.Outlined.Category)
}

class MainActivity : FragmentActivity() {
    private val pendingOpenScreen = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SuvicharScheduler.scheduleIfEnabled(applicationContext)
        pendingOpenScreen.value = intent?.getStringExtra(ReminderReceiver.EXTRA_OPEN_SCREEN)
        setContent {
            val appLockManager = remember(applicationContext) {
                AppLockManager(applicationContext)
            }
            val lockConfig by appLockManager.configFlow
                .collectAsStateWithLifecycle(initialValue = AppLockConfig())
            val useDarkTheme = when (lockConfig.themeMode) {
                AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            PersonalFinanceTheme(
                darkTheme = useDarkTheme,
                colorPalette = lockConfig.colorPalette,
                customColors = lockConfig.customColors,
                appFontScale = lockConfig.appFontScale
            ) {
                CompositionLocalProvider(
                    LocalAppWallpaper provides AppWallpaperState(
                        path = lockConfig.wallpaperPath,
                        version = lockConfig.wallpaperVersion,
                        dimAlpha = lockConfig.wallpaperDimAlpha
                    )
                ) {
                    AppContent(
                        appLockManager = appLockManager,
                        lockConfig = lockConfig,
                        openScreenRequest = pendingOpenScreen.value,
                        onConsumeOpenScreen = { pendingOpenScreen.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(ReminderReceiver.EXTRA_OPEN_SCREEN)?.let { screen ->
            pendingOpenScreen.value = screen
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AppContent(
    appLockManager: AppLockManager,
    lockConfig: AppLockConfig,
    openScreenRequest: String? = null,
    onConsumeOpenScreen: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var splashTimerDone by rememberSaveable { mutableStateOf(false) }
    var isAppUnlocked by rememberSaveable { mutableStateOf(false) }
    var skippedSetupThisSession by rememberSaveable { mutableStateOf(false) }
    var wentToBackground by rememberSaveable { mutableStateOf(false) }
    var isPickingWallpaper by rememberSaveable { mutableStateOf(false) }
    var availableUpdate by remember {
        mutableStateOf<RemoteApkInfo?>(AppUpdateHelper.loadPendingUpdate(context))
    }
    var isRecheckingUpdate by remember { mutableStateOf(false) }

    val recheckForUpdate: () -> Unit = {
        if (!isRecheckingUpdate) {
            isRecheckingUpdate = true
            scope.launch {
                val result = AppUpdateHelper.checkForUpdate(context)
                when (result) {
                    is AppUpdateCheckState.UpdateAvailable -> {
                        availableUpdate = result.remote
                    }
                    is AppUpdateCheckState.UpToDate -> {
                        availableUpdate = null
                    }
                    else -> {
                        availableUpdate = AppUpdateHelper.loadPendingUpdate(context)
                    }
                }
                isRecheckingUpdate = false
            }
        }
    }

    val restartApp: () -> Unit = {
        val activity = context.findActivity()
        if (activity != null) {
            val restartIntent = Intent(activity, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            activity.startActivity(restartIntent)
            activity.finish()
        } else {
            recheckForUpdate()
        }
    }

    LaunchedEffect(Unit) {
        recheckForUpdate()
        while (true) {
            delay(60_000L)
            recheckForUpdate()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, lockConfig.isLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            val changingConfig = context.findActivity()?.isChangingConfigurations == true
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!changingConfig && lockConfig.isLockEnabled && !isPickingWallpaper) {
                        wentToBackground = true
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (isPickingWallpaper) {
                        isPickingWallpaper = false
                        wentToBackground = false
                    } else {
                        if (wentToBackground && lockConfig.isLockEnabled) {
                            wentToBackground = false
                            isAppUnlocked = false
                            splashTimerDone = false
                        }
                        recheckForUpdate()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val mandatoryUpdate = availableUpdate
    val triggerUpdate: () -> Unit = {
        val url = mandatoryUpdate?.downloadUrl ?: AppUpdateHelper.LATEST_APK_URL
        AppUpdateHelper.openDownloadUrl(context, url)
    }

    if (mandatoryUpdate != null) {
        val installedLabel = remember(context) {
            AppUpdateHelper.formatLocalTime(AppUpdateHelper.getInstalledUpdateTimeMillis(context))
        }
        MandatoryUpdateScreen(
            remote = mandatoryUpdate,
            installedAtFormatted = installedLabel,
            isChecking = isRecheckingUpdate,
            onUpdateNow = triggerUpdate,
            onRecheck = recheckForUpdate,
            onExitApp = {
                context.findActivity()?.finish()
            }
        )
    } else if (!splashTimerDone || !lockConfig.isLoaded) {
        WelcomeSplashScreen(
            greetingName = lockConfig.greetingName,
            onFinished = { splashTimerDone = true },
            wallpaperPath = lockConfig.wallpaperPath,
            wallpaperVersion = lockConfig.wallpaperVersion,
            wallpaperDimAlpha = lockConfig.wallpaperDimAlpha
        )
    } else if (lockConfig.isLockEnabled && !isAppUnlocked) {
        AppLockUnlockScreen(
            greetingName = lockConfig.greetingName,
            isSignedIn = currentUser != null,
            biometricEnabled = lockConfig.biometricEnabled,
            onVerifyPassword = { attempt -> appLockManager.verifyPassword(attempt) },
            onForgotPasswordReset = {
                appLockManager.disablePassword()
                signOut(credentialManager = credentialManager, scope = scope)
                isAppUnlocked = true
            },
            onUnlocked = { isAppUnlocked = true },
            wallpaperPath = lockConfig.wallpaperPath,
            wallpaperVersion = lockConfig.wallpaperVersion,
            wallpaperDimAlpha = lockConfig.wallpaperDimAlpha,
            availableUpdate = null,
            onInstallUpdate = triggerUpdate
        )
    } else if (!lockConfig.isLockEnabled && !lockConfig.setupSkipped && !skippedSetupThisSession) {
        AppLockSetupScreen(
            greetingName = lockConfig.greetingName,
            onSetPassword = { password ->
                appLockManager.setPassword(password)
                isAppUnlocked = true
            },
            onSkip = {
                appLockManager.markSetupSkipped()
                skippedSetupThisSession = true
                isAppUnlocked = true
            },
            wallpaperPath = lockConfig.wallpaperPath,
            wallpaperVersion = lockConfig.wallpaperVersion,
            wallpaperDimAlpha = lockConfig.wallpaperDimAlpha,
            availableUpdate = null,
            onInstallUpdate = triggerUpdate
        )
    } else {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = {})
        } else {
            key(user.uid) {
                FinanceAppShell(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    appLockManager = appLockManager,
                    lockConfig = lockConfig,
                    availableUpdate = null,
                    onInstallUpdate = triggerUpdate,
                    onDismissUpdate = {},
                    onRefreshUpdate = recheckForUpdate,
                    onRestartApp = restartApp,
                    onLockNow = {
                        isAppUnlocked = false
                        splashTimerDone = false
                    },
                    onWallpaperPickerStarted = { isPickingWallpaper = true },
                    onWallpaperPickerFinished = { isPickingWallpaper = false },
                    openScreenRequest = openScreenRequest,
                    onConsumeOpenScreen = onConsumeOpenScreen
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceAppShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    appLockManager: AppLockManager,
    lockConfig: AppLockConfig,
    availableUpdate: RemoteApkInfo? = null,
    onInstallUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    onRefreshUpdate: () -> Unit = {},
    onRestartApp: () -> Unit = {},
    onLockNow: () -> Unit,
    onWallpaperPickerStarted: () -> Unit = {},
    onWallpaperPickerFinished: () -> Unit = {},
    openScreenRequest: String? = null,
    onConsumeOpenScreen: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: FinanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FinanceViewModel(
                    repository = FinanceRepository(db),
                    currentUserId = currentUserId,
                    sheetsSyncManager = GoogleSheetsSyncManager(app),
                    reminderScheduler = NoteReminderScheduler(app)
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isSyncingSheet by viewModel.isSyncingSheet.collectAsStateWithLifecycle()
    val sheetSyncConfig by viewModel.sheetSyncConfig.collectAsStateWithLifecycle()
    var isSigningOutWithSync by remember { mutableStateOf(false) }

    val performSignOut: () -> Unit = {
        if (!isSigningOutWithSync) {
            scope.launch {
                val shouldSync = sheetSyncConfig.isConfigured &&
                    sheetSyncConfig.autoSyncEnabled &&
                    uiState is UiState.Success
                if (shouldSync) {
                    isSigningOutWithSync = true
                    try {
                        viewModel.syncAllBeforeSignOut()
                    } catch (_: Exception) {
                        // Proceed with sign-out even if sync fails/times out
                    }
                }
                signOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onBeforeSignOut = { viewModel.prepareForSignOut() },
                    onSignOutComplete = { isSigningOutWithSync = false }
                )
            }
        }
    }

    LaunchedEffect(currentUserId, viewModel) {
        viewModel.resumeSession()
    }

    DisposableEffect(context, viewModel) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                viewModel.flushOfflineSheetQueue()
            }
        }
        val registered = runCatching {
            cm?.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)
        onDispose {
            if (registered) {
                runCatching { cm?.unregisterNetworkCallback(callback) }
            }
        }
    }
    val reportYear by viewModel.reportYear.collectAsStateWithLifecycle()
    val reportMonth by viewModel.reportMonth.collectAsStateWithLifecycle()
    val savingsYear by viewModel.savingsYear.collectAsStateWithLifecycle()
    val savingsMonth by viewModel.savingsMonth.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(FinanceTab.HOME) }
    var showDebtsScreen by rememberSaveable { mutableStateOf(false) }
    var showNotesScreen by rememberSaveable { mutableStateOf(false) }
    var showTasksScreen by rememberSaveable { mutableStateOf(false) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    var debtsInitialFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    var showTransactionSheet by remember { mutableStateOf(false) }
    var sheetInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showUnifiedEntrySheet by remember { mutableStateOf(false) }
    var unifiedEntryInitialKind by remember { mutableStateOf(UnifiedEntryKind.EXPENSE) }
    var showDebtFormSheet by remember { mutableStateOf(false) }
    var debtInitialType by remember { mutableStateOf(DebtType.PAYABLE) }
    var editingDebtEntry by remember { mutableStateOf<DebtEntry?>(null) }
    var showNoteFormSheet by remember { mutableStateOf(false) }
    var editingNoteEntry by remember { mutableStateOf<NoteEntry?>(null) }
    var showTaskFormSheet by remember { mutableStateOf(false) }
    var editingTaskEntry by remember { mutableStateOf<TaskEntry?>(null) }
    var showSheetSettings by remember { mutableStateOf(false) }
    var showLockSettings by remember { mutableStateOf(false) }
    var showSectionColorsSheet by remember { mutableStateOf(false) }
    var isSuvichar10mEnabled by remember { mutableStateOf(SuvicharStore.isScreenOnEnabled(context)) }
    var suvicharIndex by remember { mutableIntStateOf(SuvicharStore.currentIndex(context)) }
    var suvicharProgress by remember {
        mutableStateOf(
            SuvicharStore.currentProgress(context).let { (p, t) -> "$p / $t" }
        )
    }

    val refreshSuvicharFromStore: () -> Unit = {
        suvicharIndex = SuvicharStore.currentIndex(context)
        val (p, t) = SuvicharStore.currentProgress(context)
        suvicharProgress = "$p / $t"
    }

    val advanceSuvichar: () -> Unit = {
        suvicharIndex = SuvicharStore.nextIndex(context)
        val (p, t) = SuvicharStore.currentProgress(context)
        suvicharProgress = "$p / $t"
        SuvicharWidgetProvider.updateAllWidgets(context)
    }

    DisposableEffect(context) {
        val screenReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (ctx == null) return
                when (intent?.action) {
                    Intent.ACTION_SCREEN_ON -> {
                        SuvicharScheduler.triggerOnScreenOn(ctx)
                        refreshSuvicharFromStore()
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        refreshSuvicharFromStore()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            screenReceiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(screenReceiver) }
        }
    }

    val shellLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(shellLifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSuvicharFromStore()
                SuvicharScheduler.scheduleIfEnabled(context)
            }
        }
        shellLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { shellLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openScreenRequest) {
        when (openScreenRequest) {
            ReminderReceiver.SCREEN_TASKS -> {
                showDebtsScreen = false
                showNotesScreen = false
                showSettingsScreen = false
                showTasksScreen = true
                onConsumeOpenScreen()
            }
            ReminderReceiver.SCREEN_NOTES -> {
                showDebtsScreen = false
                showTasksScreen = false
                showSettingsScreen = false
                showNotesScreen = true
                onConsumeOpenScreen()
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var wallpaperErrorMessage by remember { mutableStateOf<String?>(null) }

    val handleSelectedWallpaperUri: (android.net.Uri?, Boolean) -> Unit = { uri, allowFallbackDialog ->
        onWallpaperPickerFinished()
        if (uri != null) {
            val activityContext = context.findActivity() ?: context
            scope.launch {
                val res = WallpaperHelper.saveWallpaperFromUri(activityContext, uri)
                res.onSuccess { (path, version) ->
                    appLockManager.updateWallpaper(path, version)
                    snackbarHostState.showSnackbar("તમારો ફોટો વોલપેપર સેટ થઈ ગયો!")
                }.onFailure { err ->
                    val message = err.localizedMessage ?: "ફોટો ખોલી શકાયો નહીં."
                    if (allowFallbackDialog) {
                        wallpaperErrorMessage = message
                    } else {
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        handleSelectedWallpaperUri(uri, true)
    }
    val wallpaperDocumentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        handleSelectedWallpaperUri(uri, false)
    }
    val launchWallpaperPicker: () -> Unit = {
        onWallpaperPickerStarted()
        try {
            wallpaperPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            try {
                wallpaperDocumentFallbackLauncher.launch(arrayOf("image/*"))
            } catch (_: Exception) {
                onWallpaperPickerFinished()
                Toast.makeText(context, "ફોટો પિકર ખોલી શકાયું નહીં.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val handleSelectedCustomIconUri: (android.net.Uri?) -> Unit = { uri ->
        onWallpaperPickerFinished()
        if (uri != null) {
            val activityContext = context.findActivity() ?: context
            scope.launch {
                val res = CustomIconHelper.saveCustomIconFromUri(activityContext, uri)
                res.onSuccess { (path, version) ->
                    appLockManager.updateCustomIcon(path, version)
                    snackbarHostState.showSnackbar("તમારો કસ્ટમ ફોટો આઇકોન સેટ થઈ ગયો!")
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "ફોટો ખોલી શકાયો નહીં.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val customIconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleSelectedCustomIconUri(uri) }
    val customIconDocFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handleSelectedCustomIconUri(uri) }
    val launchCustomIconPicker: () -> Unit = {
        onWallpaperPickerStarted()
        try {
            customIconPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            try {
                customIconDocFallbackLauncher.launch(arrayOf("image/*"))
            } catch (_: Exception) {
                onWallpaperPickerFinished()
                Toast.makeText(context, "ફોટો પિકર ખોલી શકાયું નહીં.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    wallpaperErrorMessage?.let { errText ->
        AlertDialog(
            onDismissRequest = { wallpaperErrorMessage = null },
            title = { Text("ફોટો ખોલી શકાયો નહીં") },
            text = {
                Text(
                    "$errText\n\nકૃપા કરીને નીચેના બટનથી ફોનની ગેલેરી અથવા ફાઇલ મેનેજરમાંથી ફોટો પસંદ કરો."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        wallpaperErrorMessage = null
                        onWallpaperPickerStarted()
                        try {
                            wallpaperDocumentFallbackLauncher.launch(arrayOf("image/*"))
                        } catch (_: Exception) {
                            onWallpaperPickerFinished()
                            Toast.makeText(context, "ફાઇલ મેનેજર ખોલી શકાયું નહીં.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("wallpaper_fallback_open_doc_btn")
                ) {
                    Text("ગેલેરી / ફાઇલમાંથી લો")
                }
            },
            dismissButton = {
                TextButton(onClick = { wallpaperErrorMessage = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentTab != FinanceTab.HOME && !showDebtsScreen && !showNotesScreen && !showTasksScreen && !showSettingsScreen) {
        BackHandler {
            currentTab = FinanceTab.HOME
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        if (lockConfig.hasWallpaper) {
            CustomWallpaperBackground(
                wallpaperPath = lockConfig.wallpaperPath,
                wallpaperVersion = lockConfig.wallpaperVersion,
                dimAlpha = lockConfig.wallpaperDimAlpha
            )
        }

        val isOnHomeDashboard = currentTab == FinanceTab.HOME &&
            !showDebtsScreen && !showNotesScreen && !showTasksScreen && !showSettingsScreen

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = if (lockConfig.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isOnHomeDashboard) {
                    PersistentSuvicharBanner(
                        thought = DailyThoughts.getAt(suvicharIndex),
                        progressText = suvicharProgress,
                        onNextThought = advanceSuvichar
                    )
                }
            },
            floatingActionButton = {
                if (showSettingsScreen) {
                    // No FAB on Settings screen
                } else if (showTasksScreen) {
                    FloatingActionButton(
                        onClick = {
                            editingTaskEntry = null
                            showTaskFormSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_task")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.tasks_add)
                        )
                    }
                } else if (showNotesScreen) {
                    FloatingActionButton(
                        onClick = {
                            editingNoteEntry = null
                            showNoteFormSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_note")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.notes_add)
                        )
                    }
                } else if (showDebtsScreen) {
                    FloatingActionButton(
                        onClick = {
                            editingDebtEntry = null
                            debtInitialType = if (debtsInitialFilterName == DebtType.RECEIVABLE.name) {
                                DebtType.RECEIVABLE
                            } else {
                                DebtType.PAYABLE
                            }
                            showDebtFormSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_debt")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.debts_add_entry)
                        )
                    }
                } else if (currentTab == FinanceTab.HOME || currentTab == FinanceTab.HISTORY) {
                    FloatingActionButton(
                        onClick = {
                            unifiedEntryInitialKind = UnifiedEntryKind.EXPENSE
                            showUnifiedEntrySheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "નવી એન્ટ્રી કરો"
                        )
                    }
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = if (lockConfig.hasWallpaper) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        FinanceTab.entries.forEach { tab ->
                            val selected = !showDebtsScreen && !showNotesScreen && !showTasksScreen && !showSettingsScreen && currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    showDebtsScreen = false
                                    showNotesScreen = false
                                    showTasksScreen = false
                                    showSettingsScreen = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = if (lockConfig.hasWallpaper) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        FinanceTab.entries.forEach { tab ->
                            val selected = !showDebtsScreen && !showNotesScreen && !showTasksScreen && !showSettingsScreen && currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    showDebtsScreen = false
                                    showNotesScreen = false
                                    showTasksScreen = false
                                    showSettingsScreen = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                var isPullRefreshing by remember { mutableStateOf(false) }

                PullToRefreshBox(
                    isRefreshing = isPullRefreshing,
                    onRefresh = {
                        if (!isPullRefreshing) {
                            isPullRefreshing = true
                            advanceSuvichar()
                            scope.launch {
                                viewModel.retry()
                                onRefreshUpdate()
                                delay(350L)
                                isPullRefreshing = false
                                onRestartApp()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .testTag("global_pull_to_refresh")
                ) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "તમારો ફાઇનાન્સ ડેટા લોડ થઈ રહ્યો છે…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Button(
                                            onClick = { viewModel.retry() },
                                            modifier = Modifier.testTag("error_retry_btn")
                                        ) {
                                            Text(stringResource(R.string.action_retry))
                                        }
                                        OutlinedButton(
                                            onClick = performSignOut,
                                            modifier = Modifier.testTag("error_sign_out_btn")
                                        ) {
                                            Text(stringResource(R.string.auth_sign_out))
                                        }
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            if (showSettingsScreen) {
                                SettingsScreen(
                                    lockConfig = lockConfig,
                                    sheetSyncConfig = sheetSyncConfig,
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    onBack = { showSettingsScreen = false },
                                    onOpenLockSettings = { showLockSettings = true },
                                    onLockNow = {
                                        showSettingsScreen = false
                                        onLockNow()
                                    },
                                    onBiometricToggled = { enabled -> appLockManager.updateBiometricEnabled(enabled) },
                                    onThemeModeChanged = { mode -> appLockManager.updateThemeMode(mode) },
                                    onColorPaletteChanged = { palette -> appLockManager.updateColorPalette(palette) },
                                    onOpenSectionColors = { showSectionColorsSheet = true },
                                    onFontScaleChanged = { scale -> appLockManager.updateFontScale(scale) },
                                    onPickWallpaper = launchWallpaperPicker,
                                    onRemoveWallpaper = {
                                        WallpaperHelper.deleteWallpaper(context, lockConfig.wallpaperPath)
                                        appLockManager.clearWallpaper()
                                        snackbarHostState.showSnackbar("ફોટો વોલપેપર હટાવી દેવામાં આવ્યો")
                                    },
                                    onWallpaperDimChanged = { alpha -> appLockManager.updateWallpaperDim(alpha) },
                                    onPickCustomIcon = launchCustomIconPicker,
                                    onRemoveCustomIcon = {
                                        CustomIconHelper.deleteCustomIcon(lockConfig.customIconPath)
                                        appLockManager.clearCustomIcon()
                                        snackbarHostState.showSnackbar("કસ્ટમ આઇકોન હટાવી દેવામાં આવ્યો")
                                    },
                                    onPinCustomIconShortcut = {
                                        val res = CustomIconHelper.pinCustomHomeShortcut(
                                            context = context,
                                            iconPath = lockConfig.customIconPath,
                                            customLabel = context.getString(R.string.app_name)
                                        )
                                        scope.launch {
                                            res.onSuccess { msg -> snackbarHostState.showSnackbar(msg) }
                                                .onFailure { err -> snackbarHostState.showSnackbar(err.localizedMessage ?: "શોર્ટકટ બન્યો નહીં.") }
                                        }
                                    },
                                    isSuvichar10mEnabled = isSuvichar10mEnabled,
                                    onSuvichar10mToggled = { enabled ->
                                        isSuvichar10mEnabled = enabled
                                        SuvicharScheduler.setEnabled(context, enabled)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (enabled) "સ્ક્રીન ઓન થતા નવો સુવિચાર ચાલુ થઈ ગયો!" else "સ્ક્રીન ઓન સુવિચાર બંધ કરાયું."
                                            )
                                        }
                                    },
                                    onSendSuvicharNow = {
                                        SuvicharScheduler.sendNow(context)
                                        suvicharIndex = SuvicharStore.currentIndex(context)
                                        val (p, t) = SuvicharStore.currentProgress(context)
                                        suvicharProgress = "$p / $t"
                                    },
                                    onPinSuvicharWidget = {
                                        val ok = SuvicharWidgetProvider.requestPinWidget(context)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) "હોમ સ્ક્રીન પર સુવિચાર વિજેટ ઉમેરવા વિનંતી મોકલી!" else "હોમ સ્ક્રીન પર લાંબો સમય દબાવી Widgets માંથી 'આજનો સુવિચાર' ઉમેરો."
                                            )
                                        }
                                    },
                                    onNotificationsToggled = { enabled ->
                                        appLockManager.updateNotificationsEnabled(enabled)
                                        viewModel.setGlobalRemindersEnabled(enabled)
                                    },
                                    onSendTestNotification = {
                                        viewModel.sendTestTaskNotification(
                                            "ટાસ્ક રિમાઇન્ડર ટેસ્ટ",
                                            "Welcome ${lockConfig.greetingName}! તમારા નોટિફિકેશન બરાબર કામ કરી રહ્યા છે."
                                        )
                                    },
                                    onOpenSheetSettings = { showSheetSettings = true },
                                    onSignOut = performSignOut
                                )
                            } else if (showTasksScreen) {
                                TasksScreen(
                                    tasks = data.tasks,
                                    onBack = { showTasksScreen = false },
                                    onAddTask = {
                                        editingTaskEntry = null
                                        showTaskFormSheet = true
                                    },
                                    onEditTask = { task ->
                                        editingTaskEntry = task
                                        showTaskFormSheet = true
                                    },
                                    onToggleCompleted = viewModel::toggleTaskCompleted,
                                    onDeleteTask = viewModel::deleteTask
                                )
                            } else if (showNotesScreen) {
                                NotesScreen(
                                    notes = data.notes,
                                    onBack = { showNotesScreen = false },
                                    onAddNote = {
                                        editingNoteEntry = null
                                        showNoteFormSheet = true
                                    },
                                    onEditNote = { note ->
                                        editingNoteEntry = note
                                        showNoteFormSheet = true
                                    },
                                    onToggleCompleted = viewModel::toggleNoteCompleted,
                                    onTogglePinned = viewModel::toggleNotePinned,
                                    onDeleteNote = viewModel::deleteNote
                                )
                            } else if (showDebtsScreen) {
                                DebtsScreen(
                                    debtEntries = data.debtEntries,
                                    initialTypeFilter = debtsInitialFilterName?.let { DebtType.fromRaw(it) },
                                    totalPayablePaise = data.dashboard.totalPayablePaise,
                                    totalReceivablePaise = data.dashboard.totalReceivablePaise,
                                    isSaving = isSaving,
                                    onBack = { showDebtsScreen = false },
                                    onAddDebt = { type ->
                                        editingDebtEntry = null
                                        debtInitialType = type
                                        showDebtFormSheet = true
                                    },
                                    onEditDebt = { entry ->
                                        editingDebtEntry = entry
                                        debtInitialType = entry.parsedType
                                        showDebtFormSheet = true
                                    },
                                    onRecordPayment = { entry, addedPaise ->
                                        viewModel.recordDebtPayment(entry, addedPaise)
                                    },
                                    onMarkSettled = viewModel::markDebtSettled,
                                    onDeleteDebt = viewModel::deleteDebtEntry
                                )
                            } else when (currentTab) {
                                FinanceTab.HOME -> {
                                    DashboardScreen(
                                        state = data,
                                        userDisplayName = userDisplayName,
                                        sheetSyncConfig = sheetSyncConfig,
                                        customIconPath = lockConfig.customIconPath,
                                        customIconVersion = lockConfig.customIconVersion,
                                        suvicharProgressText = suvicharProgress,
                                        onOpenUnifiedEntry = { kind ->
                                            unifiedEntryInitialKind = kind
                                            showUnifiedEntrySheet = true
                                        },
                                        onAddIncome = {
                                            editingTransaction = null
                                            sheetInitialType = TransactionType.INCOME
                                            showTransactionSheet = true
                                        },
                                        onAddExpense = {
                                            editingTransaction = null
                                            sheetInitialType = TransactionType.EXPENSE
                                            showTransactionSheet = true
                                        },
                                        onAddTransfer = {
                                            editingTransaction = null
                                            sheetInitialType = TransactionType.TRANSFER
                                            showTransactionSheet = true
                                        },
                                        onOpenCashHistory = {
                                            viewModel.clearHistoryFilters()
                                            viewModel.updateHistoryPaymentFilter(
                                                com.example.viewmodel.HistoryPaymentFilter.CASH
                                            )
                                            currentTab = FinanceTab.HISTORY
                                        },
                                        onOpenBankHistory = {
                                            viewModel.clearHistoryFilters()
                                            viewModel.updateHistoryPaymentFilter(
                                                com.example.viewmodel.HistoryPaymentFilter.BANK_UPI
                                            )
                                            currentTab = FinanceTab.HISTORY
                                        },
                                        onOpenDebts = { filterType ->
                                            debtsInitialFilterName = filterType?.name
                                            showDebtsScreen = true
                                        },
                                        onAddDebt = { type ->
                                            editingDebtEntry = null
                                            debtInitialType = type
                                            showDebtFormSheet = true
                                        },
                                        onOpenNotes = {
                                            showNotesScreen = true
                                        },
                                        onAddNote = {
                                            editingNoteEntry = null
                                            showNoteFormSheet = true
                                        },
                                        onOpenTasks = {
                                            showTasksScreen = true
                                        },
                                        onAddTask = {
                                            editingTaskEntry = null
                                            showTaskFormSheet = true
                                        },
                                        onOpenSheetSettings = {
                                            showSheetSettings = true
                                        },
                                        isAppLockEnabled = lockConfig.isLockEnabled,
                                        hasWallpaper = lockConfig.hasWallpaper,
                                        onPickWallpaper = launchWallpaperPicker,
                                        availableUpdate = availableUpdate,
                                        onInstallUpdate = onInstallUpdate,
                                        onDismissUpdate = onDismissUpdate,
                                        dailyThought = DailyThoughts.getAt(suvicharIndex),
                                        onNextThought = advanceSuvichar,
                                        onRestartApp = onRestartApp,
                                        onOpenLockSettings = {
                                            showLockSettings = true
                                        },
                                        onOpenSettings = {
                                            showSettingsScreen = true
                                        },
                                        onEditTransaction = { tx ->
                                            editingTransaction = tx
                                            sheetInitialType = tx.parsedType
                                            showTransactionSheet = true
                                        },
                                        onViewAllHistory = {
                                            viewModel.clearHistoryFilters()
                                            currentTab = FinanceTab.HISTORY
                                        },
                                        onSignOut = performSignOut
                                    )
                                }

                                FinanceTab.REPORTS -> {
                                    val report = remember(
                                        data.transactions,
                                        data.categories,
                                        reportYear,
                                        reportMonth
                                    ) {
                                        viewModel.buildMonthlyReport(
                                            transactions = data.transactions,
                                            categories = data.categories,
                                            year = reportYear,
                                            month = reportMonth
                                        )
                                    }
                                    ReportsScreen(
                                        selectedYear = reportYear,
                                        selectedMonth = reportMonth,
                                        report = report,
                                        onMonthYearChanged = viewModel::setReportMonthYear
                                    )
                                }

                                FinanceTab.HISTORY -> {
                                    val filtered = remember(data.transactions, historyFilter) {
                                        viewModel.filterTransactions(data.transactions, historyFilter)
                                    }
                                    HistoryScreen(
                                        transactions = filtered,
                                        categories = data.categories,
                                        filterState = historyFilter,
                                        onSearchChanged = viewModel::updateHistorySearch,
                                        onTypeFilterChanged = viewModel::updateHistoryTypeFilter,
                                        onPaymentFilterChanged = viewModel::updateHistoryPaymentFilter,
                                        onDateFilterChanged = viewModel::updateHistoryDateFilter,
                                        onClearFilters = viewModel::clearHistoryFilters,
                                        onEditTransaction = { tx ->
                                            editingTransaction = tx
                                            sheetInitialType = tx.parsedType
                                            showTransactionSheet = true
                                        },
                                        onDeleteTransaction = viewModel::deleteTransaction
                                    )
                                }

                                FinanceTab.SAVINGS -> {
                                    SavingsScreen(
                                        selectedYear = savingsYear,
                                        selectedMonth = savingsMonth,
                                        transactions = data.transactions,
                                        savingsTargets = data.savingsTargets,
                                        savingsEntries = data.savingsEntries,
                                        isSaving = isSaving,
                                        onMonthYearChanged = viewModel::setSavingsMonthYear,
                                        onSaveMonthlyTarget = { y, m, paise, note, exists ->
                                            viewModel.saveMonthlySavingsTarget(y, m, paise, note, exists)
                                        },
                                        onAddSavingsEntry = { title, paise, dateKey, note ->
                                            viewModel.addSavingsEntry(title, paise, dateKey, note)
                                        },
                                        onDeleteSavingsEntry = viewModel::deleteSavingsEntry
                                    )
                                }

                                FinanceTab.CATEGORIES -> {
                                    CategoriesScreen(
                                        categories = data.categories,
                                        transactions = data.transactions,
                                        isSaving = isSaving,
                                        onSaveCategory = { editId, name, type, iconKey, colorHex ->
                                            viewModel.saveCategory(editId, name, type, iconKey, colorHex)
                                        },
                                        onDeleteCategory = viewModel::deleteCategory
                                    )
                                }
                            }

                            if (showUnifiedEntrySheet) {
                                UnifiedEntrySheet(
                                    initialKind = unifiedEntryInitialKind,
                                    categories = data.categories,
                                    debtEntries = data.debtEntries,
                                    isSaving = isSaving,
                                    onDismiss = { showUnifiedEntrySheet = false },
                                    onSaveTransaction = { code, type, paise, cat, mode, dKey, tText, rem, linkedDebt ->
                                        viewModel.saveTransaction(
                                            editingId = null,
                                            transactionCode = code,
                                            type = type,
                                            amountPaise = paise,
                                            category = cat,
                                            paymentMode = mode,
                                            dateKey = dKey,
                                            timeText = tText,
                                            remark = rem,
                                            linkedDebtEntry = linkedDebt,
                                            onComplete = { showUnifiedEntrySheet = false }
                                        )
                                    },
                                    onSaveDebt = { dType, personName, amountPaise, paidPaise, dKey, dueKey, note ->
                                        viewModel.saveDebtEntry(
                                            editingId = null,
                                            type = dType,
                                            personName = personName,
                                            amountPaise = amountPaise,
                                            paidPaise = paidPaise,
                                            dateKey = dKey,
                                            dueDateKey = dueKey,
                                            note = note,
                                            onComplete = { showUnifiedEntrySheet = false }
                                        )
                                    },
                                    onSaveTask = { title, desc, prio, dKey, tText, remEnabled, repDaily ->
                                        viewModel.saveTask(
                                            editingId = null,
                                            title = title,
                                            description = desc,
                                            priority = prio,
                                            completed = false,
                                            dueDateKey = dKey,
                                            dueTimeText = tText,
                                            reminderEnabled = remEnabled,
                                            repeatDaily = repDaily,
                                            onComplete = { showUnifiedEntrySheet = false }
                                        )
                                    },
                                    onTestTaskNotification = { title, body ->
                                        viewModel.sendTestTaskNotification(title, body)
                                    }
                                )
                            }

                            if (showTransactionSheet) {
                                TransactionFormSheet(
                                    initialType = sheetInitialType,
                                    editingTransaction = editingTransaction,
                                    categories = data.categories,
                                    debtEntries = data.debtEntries,
                                    isSaving = isSaving,
                                    onDismiss = {
                                        showTransactionSheet = false
                                        editingTransaction = null
                                    },
                                    onSave = { editId, code, type, paise, cat, mode, dKey, tText, rem, linkedDebt ->
                                        viewModel.saveTransaction(
                                            editingId = editId,
                                            transactionCode = code,
                                            type = type,
                                            amountPaise = paise,
                                            category = cat,
                                            paymentMode = mode,
                                            dateKey = dKey,
                                            timeText = tText,
                                            remark = rem,
                                            linkedDebtEntry = linkedDebt,
                                            onComplete = {
                                                showTransactionSheet = false
                                                editingTransaction = null
                                            }
                                        )
                                    },
                                    onQuickAddCategory = { name, type, iconKey, colorHex ->
                                        viewModel.saveCategory(null, name, type, iconKey, colorHex)
                                    }
                                )
                            }

                            if (showDebtFormSheet) {
                                DebtFormSheet(
                                    initialType = debtInitialType,
                                    editingEntry = editingDebtEntry,
                                    isSaving = isSaving,
                                    onDismiss = {
                                        showDebtFormSheet = false
                                        editingDebtEntry = null
                                    },
                                    onSave = { editId, type, personName, amountPaise, paidPaise, dKey, dueKey, rem ->
                                        viewModel.saveDebtEntry(
                                            editingId = editId,
                                            type = type,
                                            personName = personName,
                                            amountPaise = amountPaise,
                                            paidPaise = paidPaise,
                                            dateKey = dKey,
                                            dueDateKey = dueKey,
                                            note = rem,
                                            onComplete = {
                                                showDebtFormSheet = false
                                                editingDebtEntry = null
                                            }
                                        )
                                    }
                                )
                            }

                            if (showNoteFormSheet) {
                                NoteFormSheet(
                                    editingNote = editingNoteEntry,
                                    isSaving = isSaving,
                                    onDismiss = {
                                        showNoteFormSheet = false
                                        editingNoteEntry = null
                                    },
                                    onSave = { editId, title, content, pinned, completed, remEnabled, remDate, remTime ->
                                        viewModel.saveNote(
                                            editingId = editId,
                                            title = title,
                                            content = content,
                                            pinned = pinned,
                                            completed = completed,
                                            reminderEnabled = remEnabled,
                                            reminderDateKey = remDate,
                                            reminderTimeText = remTime,
                                            onComplete = {
                                                showNoteFormSheet = false
                                                editingNoteEntry = null
                                            }
                                        )
                                    }
                                )
                            }

                            if (showTaskFormSheet) {
                                TaskFormSheet(
                                    editingTask = editingTaskEntry,
                                    isSaving = isSaving,
                                    onDismiss = {
                                        showTaskFormSheet = false
                                        editingTaskEntry = null
                                    },
                                    onTestNotification = { title, body ->
                                        viewModel.sendTestTaskNotification(title, body)
                                    },
                                    onSave = { editId, title, desc, prio, completed, dKey, tText, remEnabled, repDaily ->
                                        viewModel.saveTask(
                                            editingId = editId,
                                            title = title,
                                            description = desc,
                                            priority = prio,
                                            completed = completed,
                                            dueDateKey = dKey,
                                            dueTimeText = tText,
                                            reminderEnabled = remEnabled,
                                            repeatDaily = repDaily,
                                            onComplete = {
                                                showTaskFormSheet = false
                                                editingTaskEntry = null
                                            }
                                        )
                                    }
                                )
                            }

                            if (showSheetSettings) {
                                GoogleSheetsSettingsSheet(
                                    config = sheetSyncConfig,
                                    isSyncing = isSyncingSheet,
                                    totalItemsCount = data.transactions.size + data.debtEntries.size + data.savingsEntries.size + data.notes.size + data.tasks.size,
                                    onDismiss = { showSheetSettings = false },
                                    onSaveAndTest = { url, autoSync ->
                                        viewModel.saveAndTestGoogleSheet(
                                            webhookUrl = url,
                                            autoSyncEnabled = autoSync
                                        )
                                    },
                                    onSyncAllNow = { url ->
                                        viewModel.syncAllToGoogleSheet(webhookUrlOverride = url)
                                    },
                                    onDisconnect = {
                                        viewModel.disconnectGoogleSheet()
                                    }
                                )
                            }

                            if (showLockSettings) {
                                AppLockSettingsSheet(
                                    lockConfig = lockConfig,
                                    onDismiss = { showLockSettings = false },
                                    onVerifyCurrentPassword = { pwd -> appLockManager.verifyPassword(pwd) },
                                    onSetOrChangePassword = { pwd -> appLockManager.setPassword(pwd) },
                                    onDisablePassword = { appLockManager.disablePassword() },
                                    onUpdateGreetingName = { name -> appLockManager.updateGreetingName(name) },
                                    onUpdateBiometricEnabled = { enabled -> appLockManager.updateBiometricEnabled(enabled) },
                                    onLockNow = onLockNow
                                )
                            }

                            if (showSectionColorsSheet) {
                                SectionColorsSheet(
                                    customColors = lockConfig.customColors,
                                    onUpdateColors = { updated ->
                                        scope.launch { appLockManager.updateCustomColors(updated) }
                                    },
                                    onResetColors = {
                                        scope.launch { appLockManager.resetCustomColors() }
                                    },
                                    onDismiss = { showSectionColorsSheet = false }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isSigningOutWithSync) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Google Sheet માં બધો ડેટા ઓટો-સિંક થઈ રહ્યો છે…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
