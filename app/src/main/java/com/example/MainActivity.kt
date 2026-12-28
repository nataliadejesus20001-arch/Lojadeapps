package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.LibraryAddCheck
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.STORE_OWNER_EMAIL
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.ui.AppDownloadDialogState
import com.example.ui.StoreDestination
import com.example.ui.StoreTab
import com.example.ui.StoreViewModel
import com.example.ui.screens.AdminAppEditorScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.CategoryListScreen
import com.example.ui.screens.DeveloperPortalScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StoreHomeScreen
import com.example.ui.theme.NexoStoreTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexoStoreTheme {
                NexoStoreRoot()
            }
        }
    }
}

@Composable
fun NexoStoreRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Silent check if user already has an authorized Google account on device (non-blocking)
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    // Always open straight into the Play Store home screen (no login wall!)
    val sessionKey = currentUser?.uid ?: "guest"
    key(sessionKey) {
        StoreShell(
            user = currentUser,
            onAuthChanged = { currentUser = Firebase.auth.currentUser }
        )
    }
}

@Composable
private fun StoreShell(
    user: FirebaseUser?,
    onAuthChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isSignedIn = user != null
    val isAdmin = remember(user?.email, user?.isEmailVerified) {
        user != null && user.isEmailVerified && user.email.equals(STORE_OWNER_EMAIL, ignoreCase = true)
    }
    val sessionKey = user?.uid ?: "guest"

    val viewModel: StoreViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(
                    repository = StoreRepository(db),
                    currentUserId = user?.uid,
                    isAdmin = isAdmin
                )
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val backStack by viewModel.backStack.collectAsStateWithLifecycle()
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val wishlistEntries by viewModel.wishlistState.collectAsStateWithLifecycle()
    val reports by viewModel.reportsState.collectAsStateWithLifecycle()
    val activeReviewsState by viewModel.activeReviewsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val selectedAppsCategory by viewModel.selectedAppsCategory.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val downloadStatus by viewModel.downloadStatus.collectAsStateWithLifecycle()
    val activeAppDialog by viewModel.activeAppDialog.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val storeSettings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val myDeveloperAccount by viewModel.myDeveloperAccount.collectAsStateWithLifecycle()
    val developerApps by viewModel.developerApps.collectAsStateWithLifecycle()
    val allDeveloperAccounts by viewModel.allDeveloperAccounts.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAccountDialog by remember { mutableStateOf(false) }
    var accountDialogReason by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.requestSignIn.collect { reason ->
            accountDialogReason = reason
            showAccountDialog = true
        }
    }

    val currentDestination = backStack.lastOrNull() ?: StoreDestination.Home
    val catalogApps = (catalogState as? UiState.Success)?.data.orEmpty()
    val libraryEntries = (libraryState as? UiState.Success)?.data.orEmpty()
    val userDisplayName = user?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.email?.substringBefore("@")
        ?: "Visitante"
    val userPhotoUrl = user?.photoUrl?.toString()

    BackHandler(
        enabled = currentDestination is StoreDestination.Home &&
            (selectedTab != StoreTab.APPS || selectedAppsCategory != null)
    ) {
        viewModel.navigateBackFromHome()
    }

    val tabs = remember(isAdmin) {
        if (isAdmin) listOf(StoreTab.GAMES, StoreTab.APPS, StoreTab.LIBRARY, StoreTab.ADMIN)
        else listOf(StoreTab.GAMES, StoreTab.APPS, StoreTab.LIBRARY, StoreTab.PUBLISH)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val showChrome = currentDestination is StoreDestination.Home

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 3.dp
                    ) {
                        tabs.forEach { tab ->
                            val selected = selectedTab == tab
                            val (label, icon) = tabInfo(tab, selected)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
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
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        tabs.forEach { tab ->
                            val selected = selectedTab == tab
                            val (label, icon) = tabInfo(tab, selected)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Crossfade(
                        targetState = currentDestination,
                        label = "destination_crossfade"
                    ) { destination ->
                        when (destination) {
                            StoreDestination.Home -> {
                                when (selectedTab) {
                                    StoreTab.GAMES -> StoreHomeScreen(
                                        isGamesTab = true,
                                        catalogState = catalogState,
                                        libraryEntries = libraryEntries,
                                        selectedCategory = null,
                                        downloadProgress = downloadProgress,
                                        isSignedIn = isSignedIn,
                                        userDisplayName = userDisplayName,
                                        userPhotoUrl = userPhotoUrl,
                                        isAdmin = isAdmin,
                                        isMutating = isMutating,
                                        onSelectCategoryChip = {},
                                        onOpenSearch = { viewModel.openSearch() },
                                        onOpenProfile = {
                                            accountDialogReason = null
                                            showAccountDialog = true
                                        },
                                        onOpenCategory = { viewModel.openCategory(it) },
                                        onAppClick = { viewModel.openAppDetail(it.id) },
                                        onInstallOrOpen = { app, isInstalled ->
                                            if (isInstalled) {
                                                viewModel.openInstalledApp(context, app.title, app.downloadUrl)
                                            } else {
                                                viewModel.installOrDownloadApp(context, app)
                                            }
                                        },
                                        onSeedCatalog = { viewModel.seedInitialCatalog() },
                                        onOpenAdminPanel = { viewModel.selectTab(StoreTab.ADMIN) },
                                        onBack = { viewModel.navigateBackFromHome() }
                                    )

                                    StoreTab.APPS -> StoreHomeScreen(
                                        isGamesTab = false,
                                        catalogState = catalogState,
                                        libraryEntries = libraryEntries,
                                        selectedCategory = selectedAppsCategory,
                                        downloadProgress = downloadProgress,
                                        isSignedIn = isSignedIn,
                                        userDisplayName = userDisplayName,
                                        userPhotoUrl = userPhotoUrl,
                                        isAdmin = isAdmin,
                                        isMutating = isMutating,
                                        onSelectCategoryChip = { viewModel.selectAppsCategory(it) },
                                        onOpenSearch = { viewModel.openSearch() },
                                        onOpenProfile = {
                                            accountDialogReason = null
                                            showAccountDialog = true
                                        },
                                        onOpenCategory = { viewModel.openCategory(it) },
                                        onAppClick = { viewModel.openAppDetail(it.id) },
                                        onInstallOrOpen = { app, isInstalled ->
                                            if (isInstalled) {
                                                viewModel.openInstalledApp(context, app.title, app.downloadUrl)
                                            } else {
                                                viewModel.installOrDownloadApp(context, app)
                                            }
                                        },
                                        onSeedCatalog = { viewModel.seedInitialCatalog() },
                                        onOpenAdminPanel = { viewModel.selectTab(StoreTab.ADMIN) }
                                    )

                                    StoreTab.LIBRARY -> LibraryScreen(
                                        libraryState = libraryState,
                                        wishlistEntries = wishlistEntries,
                                        catalogApps = catalogApps,
                                        downloadProgress = downloadProgress,
                                        isSignedIn = isSignedIn,
                                        onSignInClick = {
                                            accountDialogReason = "Entre com sua conta Google para sincronizar sua Biblioteca em qualquer dispositivo."
                                            showAccountDialog = true
                                        },
                                        onExploreClick = { viewModel.selectTab(StoreTab.APPS) },
                                        onAppClick = { viewModel.openAppDetail(it) },
                                        onOpenEntry = {
                                            viewModel.openInstalledApp(context, it.appTitle, it.downloadUrl)
                                        },
                                        onUpdateApp = { viewModel.installOrDownloadApp(context, it) },
                                        onUpdateAllApps = { viewModel.updateAllApps(context, it) },
                                        onRemoveEntry = { viewModel.removeFromLibrary(it.appId, it.appTitle) },
                                        onInstallWishlistApp = { viewModel.installOrDownloadApp(context, it) },
                                        onRemoveWishlist = { viewModel.toggleWishlist(it) },
                                        onBack = { viewModel.navigateBackFromHome() }
                                    )

                                    StoreTab.PUBLISH -> DeveloperPortalScreen(
                                        isSignedIn = isSignedIn,
                                        userEmail = user?.email.orEmpty(),
                                        storeSettings = storeSettings,
                                        developerAccount = myDeveloperAccount,
                                        developerApps = developerApps,
                                        isMutating = isMutating,
                                        onRequestSignIn = {
                                            accountDialogReason = "Entre com sua conta Google para solicitar sua licença vitalícia e publicar apps."
                                            showAccountDialog = true
                                        },
                                        onSubmitLicenseRequest = { studio, email, paymentRef ->
                                            viewModel.submitDeveloperLicenseRequest(studio, email, paymentRef)
                                        },
                                        onCreateNewApp = { viewModel.openDeveloperEditor(null) },
                                        onEditApp = { viewModel.openDeveloperEditor(it) },
                                        onOpenAppDetail = { viewModel.openAppDetail(it.id) },
                                        onCopyPaymentInstructions = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Instruções de pagamento copiadas!")
                                            }
                                        },
                                        onBack = { viewModel.navigateBackFromHome() }
                                    )

                                    StoreTab.ADMIN -> AdminDashboardScreen(
                                        catalogState = catalogState,
                                        developerAccounts = allDeveloperAccounts,
                                        reports = reports,
                                        storeSettings = storeSettings,
                                        isMutating = isMutating,
                                        ownerEmail = user?.email.orEmpty(),
                                        onCreateNewApp = { viewModel.openAdminEditor(null) },
                                        onEditApp = { viewModel.openAdminEditor(it) },
                                        onOpenAppDetail = { viewModel.openAppDetail(it.id) },
                                        onTogglePublished = { viewModel.togglePublished(it) },
                                        onToggleFeatured = { viewModel.toggleFeatured(it) },
                                        onDeleteApp = { viewModel.deleteApp(it) },
                                        onSeedCatalog = { viewModel.seedInitialCatalog() },
                                        onApproveApp = { viewModel.approveApp(it) },
                                        onRejectApp = { viewModel.rejectApp(it) },
                                        onUpdateDeveloperStatus = { uid, status ->
                                            viewModel.updateDeveloperStatus(uid, status)
                                        },
                                        onResolveReport = { viewModel.resolveReport(it) },
                                        onDeleteReport = { viewModel.deleteReport(it) },
                                        onSaveStoreSettings = { viewModel.saveStoreSettings(it) },
                                        onClearLegacyGitHubLinks = { viewModel.clearLegacyGitHubLinks(it) },
                                        onBack = { viewModel.navigateBackFromHome() }
                                    )
                                }
                            }

                            StoreDestination.Search -> SearchScreen(
                                query = searchQuery,
                                recentSearches = recentSearches,
                                allApps = catalogApps,
                                libraryEntries = libraryEntries,
                                downloadProgress = downloadProgress,
                                onQueryChange = { viewModel.setSearchQuery(it) },
                                onSubmitQuery = { viewModel.saveRecentSearch(it) },
                                onRemoveRecentSearch = { viewModel.removeRecentSearch(it) },
                                onClearRecentSearches = { viewModel.clearRecentSearches() },
                                onOpenCategory = { viewModel.openCategory(it) },
                                onAppClick = { viewModel.openAppDetail(it.id) },
                                onInstallOrOpen = { app, isInstalled ->
                                    if (isInstalled) {
                                        viewModel.openInstalledApp(context, app.title, app.downloadUrl)
                                    } else {
                                        viewModel.installOrDownloadApp(context, app)
                                    }
                                },
                                onBack = { viewModel.navigateBack() }
                            )

                            is StoreDestination.CategoryList -> CategoryListScreen(
                                category = destination.category,
                                allApps = catalogApps,
                                libraryEntries = libraryEntries,
                                sortOrder = sortOrder,
                                downloadProgress = downloadProgress,
                                onSortOrderChange = { viewModel.setSortOrder(it) },
                                onAppClick = { viewModel.openAppDetail(it.id) },
                                onInstallOrOpen = { app, isInstalled ->
                                    if (isInstalled) {
                                        viewModel.openInstalledApp(context, app.title, app.downloadUrl)
                                    } else {
                                        viewModel.installOrDownloadApp(context, app)
                                    }
                                },
                                onBack = { viewModel.navigateBack() }
                            )

                            is StoreDestination.AppDetail -> {
                                val app = catalogApps.firstOrNull { it.id == destination.appId }
                                    ?: developerApps.firstOrNull { it.id == destination.appId }
                                if (app != null) {
                                    AppDetailScreen(
                                        app = app,
                                        allApps = catalogApps,
                                        libraryEntry = libraryEntries.firstOrNull { it.appId == app.id },
                                        reviewsState = activeReviewsState,
                                        downloadProgress = downloadProgress[app.id],
                                        downloadStatusText = downloadStatus[app.id],
                                        isWishlisted = wishlistEntries.any { it.appId == app.id },
                                        currentUserId = user?.uid,
                                        isAdmin = isAdmin,
                                        isMutating = isMutating,
                                        onInstallClick = { viewModel.installOrDownloadApp(context, app) },
                                        onOpenClick = {
                                            viewModel.openInstalledApp(context, app.title, app.downloadUrl)
                                        },
                                        onRemoveFromLibrary = {
                                            viewModel.removeFromLibrary(app.id, app.title)
                                        },
                                        onToggleWishlist = { viewModel.toggleWishlist(app) },
                                        onReportApp = { reason, details ->
                                            viewModel.submitAppReport(app, reason, details)
                                        },
                                        onSubmitReview = { rating, comment ->
                                            viewModel.submitReview(app, rating, comment)
                                        },
                                        onDeleteReview = { viewModel.deleteReview(app, it) },
                                        onRequestSignIn = { reason -> viewModel.promptSignIn(reason) },
                                        onSimilarAppClick = { viewModel.openAppDetail(it.id) },
                                        onAdminEditClick = { viewModel.openAdminEditor(app) },
                                        onBack = { viewModel.navigateBack() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) {
                                        viewModel.navigateBack()
                                    }
                                }
                            }

                            is StoreDestination.AdminEditor -> AdminAppEditorScreen(
                                initialDraft = destination.draft,
                                isSaving = isMutating,
                                isDeveloperSubmission = destination.isDeveloperSubmission,
                                onSave = { draft ->
                                    if (destination.isDeveloperSubmission) {
                                        viewModel.submitDeveloperApp(draft) { viewModel.navigateBack() }
                                    } else {
                                        viewModel.saveApp(draft) { viewModel.navigateBack() }
                                    }
                                },
                                onBack = { viewModel.navigateBack() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountAccessDialog(
            user = user,
            userDisplayName = userDisplayName,
            userPhotoUrl = userPhotoUrl,
            isAdmin = isAdmin,
            libraryCount = libraryEntries.size,
            reasonMessage = accountDialogReason,
            credentialManager = credentialManager,
            onAuthSuccess = {
                showAccountDialog = false
                accountDialogReason = null
                onAuthChanged()
            },
            onSignOut = {
                showAccountDialog = false
                accountDialogReason = null
                signOut(credentialManager = credentialManager, scope = scope, onSignOutComplete = onAuthChanged)
            },
            onOpenDeveloperPortal = {
                showAccountDialog = false
                accountDialogReason = null
                viewModel.selectTab(StoreTab.PUBLISH)
            },
            onDismiss = {
                showAccountDialog = false
                accountDialogReason = null
            }
        )
    }

    activeAppDialog?.let { dialogState ->
        InAppDownloadDialog(
            state = dialogState,
            onOpenLocalApk = { file ->
                viewModel.dismissAppDialog()
                viewModel.openLocalApk(context, file)
            },
            onRetryDirectDownload = {
                val app = catalogApps.firstOrNull { it.title == dialogState.appTitle }
                viewModel.dismissAppDialog()
                if (app != null) {
                    viewModel.installOrDownloadApp(context, app)
                }
            },
            onOpenExternalWeb = { url ->
                viewModel.dismissAppDialog()
                viewModel.openExternalUrl(context, url)
            },
            onDismiss = { viewModel.dismissAppDialog() }
        )
    }
}

@Composable
private fun InAppDownloadDialog(
    state: AppDownloadDialogState,
    onOpenLocalApk: (java.io.File) -> Unit,
    onRetryDirectDownload: () -> Unit,
    onOpenExternalWeb: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(state.statusTitle, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = state.appTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.externalWebUrl != null) {
                    TextButton(
                        onClick = { onOpenExternalWeb(state.externalWebUrl) },
                        modifier = Modifier.testTag("download_dialog_open_web_button")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Abrir página no navegador")
                    }
                }
            }
        },
        confirmButton = {
            when {
                state.localApkFile != null -> {
                    Button(
                        onClick = { onOpenLocalApk(state.localApkFile) },
                        modifier = Modifier.testTag("download_dialog_open_apk_button")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Abrir / Instalar APK")
                    }
                }

                state.directDownloadUrl != null -> {
                    Button(
                        onClick = onRetryDirectDownload,
                        modifier = Modifier.testTag("download_dialog_start_download_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Baixar APK no app")
                    }
                }

                else -> {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("download_dialog_ok_button")
                    ) {
                        Text("Fechar")
                    }
                }
            }
        },
        dismissButton = if (state.localApkFile != null || state.directDownloadUrl != null) {
            {
                TextButton(onClick = onDismiss) {
                    Text("Fechar")
                }
            }
        } else null
    )
}

@Composable
private fun AccountAccessDialog(
    user: FirebaseUser?,
    userDisplayName: String,
    userPhotoUrl: String?,
    isAdmin: Boolean,
    libraryCount: Int,
    reasonMessage: String?,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDeveloperPortal: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (user == null) {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Conta Nexo Store", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Opcional — navegue livremente",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = userDisplayName,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userDisplayName.firstOrNull()?.uppercase() ?: "N",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(userDisplayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            user.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (user == null) {
                    Text(
                        text = reasonMessage
                            ?: "Entre ou crie sua conta Google para sincronizar sua Biblioteca, publicar avaliações ou acessar o Painel Admin (dono da loja).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (authError != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Você é o Administrador (Dono) da Nexo Store.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Text(
                        text = "Apps salvos na Biblioteca: $libraryCount",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!isAdmin) {
                        TextButton(
                            onClick = onOpenDeveloperPortal,
                            modifier = Modifier.testTag("dialog_open_publish_button")
                        ) {
                            Icon(Icons.Outlined.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publicar seus apps (Taxa única vitalícia)")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (user == null) {
                Button(
                    onClick = {
                        authError = null
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isSigningIn = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                authError = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isSigningIn = false }
                        )
                    },
                    enabled = !isSigningIn,
                    modifier = Modifier.testTag("dialog_google_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Conectando...")
                    } else {
                        Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Entrar com Google")
                    }
                }
            } else {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sair")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (user == null) "Agora não" else "Fechar")
            }
        }
    )
}

private fun tabInfo(tab: StoreTab, selected: Boolean) = when (tab) {
    StoreTab.GAMES -> "Jogos" to if (selected) Icons.Rounded.SportsEsports else Icons.Outlined.SportsEsports
    StoreTab.APPS -> "Apps" to if (selected) Icons.Rounded.Apps else Icons.Outlined.Apps
    StoreTab.LIBRARY -> "Biblioteca" to if (selected) Icons.Rounded.LibraryAddCheck else Icons.Outlined.LibraryAddCheck
    StoreTab.PUBLISH -> "Publicar" to if (selected) Icons.Rounded.Publish else Icons.Outlined.Publish
    StoreTab.ADMIN -> "Admin" to if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
}
