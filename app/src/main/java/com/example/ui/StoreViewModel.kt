package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCategory
import com.example.data.AppFormDraft
import com.example.data.AppReport
import com.example.data.AppReview
import com.example.data.DeveloperAccount
import com.example.data.DeveloperStatus
import com.example.data.InitialCatalog
import com.example.data.LibraryEntry
import com.example.data.StoreApp
import com.example.data.StoreRepository
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.WishlistEntry
import com.example.data.formatSizeMb
import com.example.data.friendlyFirestoreMessage
import com.example.util.DownloadHelper
import com.example.util.InAppDownloadResult
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StoreTab { GAMES, APPS, LIBRARY, PUBLISH, ADMIN }

enum class SortOrder(val label: String) {
    POPULAR("Mais baixados"),
    TOP_RATED("Melhor avaliados"),
    NEWEST("Mais recentes")
}

sealed interface StoreDestination {
    data object Home : StoreDestination
    data object Search : StoreDestination
    data class CategoryList(val category: AppCategory) : StoreDestination
    data class AppDetail(val appId: String) : StoreDestination
    data class AdminEditor(val draft: AppFormDraft, val isDeveloperSubmission: Boolean = false) : StoreDestination
}

data class AppDownloadDialogState(
    val appTitle: String,
    val statusTitle: String,
    val message: String,
    val localApkFile: File? = null,
    val directDownloadUrl: String? = null,
    val externalWebUrl: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val repository: StoreRepository,
    val currentUserId: String?,
    val isAdmin: Boolean
) : ViewModel() {

    private val isSignedIn: Boolean get() = !currentUserId.isNullOrBlank()
    private val previewCatalog: List<StoreApp> = InitialCatalog.toStoreApps()

    private val _selectedTab = MutableStateFlow(StoreTab.APPS)
    val selectedTab: StateFlow<StoreTab> = _selectedTab.asStateFlow()

    private val _tabBackStack = MutableStateFlow<List<StoreTab>>(listOf(StoreTab.APPS))

    private val _backStack = MutableStateFlow<List<StoreDestination>>(listOf(StoreDestination.Home))
    val backStack: StateFlow<List<StoreDestination>> = _backStack.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _recentSearches = MutableStateFlow(listOf("Finanças", "RPG", "Notas", "Idiomas"))
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _selectedAppsCategory = MutableStateFlow<AppCategory?>(null)
    val selectedAppsCategory: StateFlow<AppCategory?> = _selectedAppsCategory.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.POPULAR)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _downloadStatus = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloadStatus: StateFlow<Map<String, String>> = _downloadStatus.asStateFlow()

    private val _activeAppDialog = MutableStateFlow<AppDownloadDialogState?>(null)
    val activeAppDialog: StateFlow<AppDownloadDialogState?> = _activeAppDialog.asStateFlow()

    private val _guestLibrary = MutableStateFlow<List<LibraryEntry>>(emptyList())
    private val _guestWishlist = MutableStateFlow<List<WishlistEntry>>(emptyList())

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _requestSignIn = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val requestSignIn: SharedFlow<String> = _requestSignIn.asSharedFlow()

    private val _isUsingPreviewCatalog = MutableStateFlow(false)
    val isUsingPreviewCatalog: StateFlow<Boolean> = _isUsingPreviewCatalog.asStateFlow()

    private val _activeAppId = MutableStateFlow<String?>(null)

    val catalogState: StateFlow<UiState<List<StoreApp>>> = repository.observeCatalog(isAdmin)
        .map<List<StoreApp>, UiState<List<StoreApp>>> { cloudApps ->
            if (cloudApps.isEmpty() && !isAdmin) {
                // Keep Play Store storefront vibrant immediately even before owner seeds cloud catalog
                _isUsingPreviewCatalog.value = true
                UiState.Success(previewCatalog)
            } else {
                _isUsingPreviewCatalog.value = false
                UiState.Success(cloudApps)
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Erro ao observar catálogo; exibindo vitrine local", root)
            if (!isAdmin) {
                _isUsingPreviewCatalog.value = true
                emit(UiState.Success(previewCatalog))
            } else {
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(previewCatalog)
        )

    val libraryState: StateFlow<UiState<List<LibraryEntry>>> = if (currentUserId.isNullOrBlank()) {
        _guestLibrary
            .map<List<LibraryEntry>, UiState<List<LibraryEntry>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(emptyList())
            )
    } else {
        repository.observeLibrary(currentUserId)
            .map<List<LibraryEntry>, UiState<List<LibraryEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Erro ao observar biblioteca", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val activeReviewsState: StateFlow<UiState<List<AppReview>>> = _activeAppId
        .flatMapLatest { appId ->
            if (appId.isNullOrBlank() || _isUsingPreviewCatalog.value) {
                flowOf<UiState<List<AppReview>>>(UiState.Success(emptyList()))
            } else {
                repository.observeReviews(appId)
                    .map<List<AppReview>, UiState<List<AppReview>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Erro ao observar avaliações", root)
                        emit(UiState.Success(emptyList()))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    val storeSettings: StateFlow<StoreSettings> = repository.observeStoreSettings()
        .catch { emit(StoreSettings()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = StoreSettings()
        )

    val myDeveloperAccount: StateFlow<DeveloperAccount?> = if (currentUserId.isNullOrBlank()) {
        flowOf<DeveloperAccount?>(null)
    } else {
        repository.observeMyDeveloperAccount(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Erro ao observar conta de desenvolvedor", error)
                emit(null)
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = null
    )

    val developerApps: StateFlow<List<StoreApp>> = if (currentUserId.isNullOrBlank()) {
        flowOf(emptyList())
    } else {
        repository.observeDeveloperApps(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Erro ao observar apps do desenvolvedor", error)
                emit(emptyList())
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    val allDeveloperAccounts: StateFlow<List<DeveloperAccount>> = if (!isAdmin || currentUserId.isNullOrBlank()) {
        flowOf(emptyList())
    } else {
        repository.observeAllDeveloperAccounts()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Erro ao listar contas de desenvolvedor", error)
                emit(emptyList())
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    val wishlistState: StateFlow<List<WishlistEntry>> = if (currentUserId.isNullOrBlank()) {
        _guestWishlist.asStateFlow()
    } else {
        repository.observeWishlist(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )
    }

    val reportsState: StateFlow<List<AppReport>> = if (!isAdmin || currentUserId.isNullOrBlank()) {
        flowOf(emptyList())
    } else {
        repository.observeReports()
            .catch { emit(emptyList()) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    fun selectTab(tab: StoreTab) {
        if (tab == StoreTab.ADMIN && !isAdmin) return
        _selectedTab.value = tab
        _backStack.value = listOf(StoreDestination.Home)
        _activeAppId.value = null
        _tabBackStack.update { history ->
            if (tab == StoreTab.APPS) listOf(StoreTab.APPS)
            else history.filterNot { it == tab } + tab
        }
    }

    fun navigateBackFromHome(): Boolean {
        if (_selectedTab.value == StoreTab.APPS && _selectedAppsCategory.value != null) {
            _selectedAppsCategory.value = null
            return true
        }
        val history = _tabBackStack.value
        if (history.size > 1) {
            val newHistory = history.dropLast(1)
            _tabBackStack.value = newHistory
            _selectedTab.value = newHistory.last()
            return true
        }
        if (_selectedTab.value != StoreTab.APPS) {
            _tabBackStack.value = listOf(StoreTab.APPS)
            _selectedTab.value = StoreTab.APPS
            return true
        }
        return false
    }

    fun openSearch() {
        pushDestination(StoreDestination.Search)
    }

    fun openCategory(category: AppCategory) {
        pushDestination(StoreDestination.CategoryList(category))
    }

    fun openAppDetail(appId: String) {
        _activeAppId.value = appId
        pushDestination(StoreDestination.AppDetail(appId))
    }

    fun openAdminEditor(app: StoreApp? = null) {
        if (!isAdmin) return
        val draft = if (app == null) {
            AppFormDraft()
        } else {
            AppFormDraft(
                id = app.id,
                title = app.title,
                developer = app.developer,
                packageName = app.packageName,
                category = app.category,
                shortDescription = app.shortDescription,
                description = app.description,
                version = app.version,
                sizeMbText = app.sizeMb.toString(),
                minAndroid = app.minAndroid,
                ageRating = app.ageRating,
                downloadUrl = app.downloadUrl,
                iconUrl = app.iconUrl,
                iconColorHex = app.iconColorHex,
                iconKey = app.iconKey,
                featured = app.featured,
                editorChoice = app.editorChoice,
                published = app.published,
                priceText = app.priceText,
                tagsText = app.tags.joinToString(", "),
                screenshotsText = app.screenshots.joinToString("\n"),
                whatsNew = app.whatsNew
            )
        }
        pushDestination(StoreDestination.AdminEditor(draft, isDeveloperSubmission = false))
    }

    fun openDeveloperEditor(app: StoreApp? = null) {
        val dev = myDeveloperAccount.value
        if (!isSignedIn || dev?.status != DeveloperStatus.ACTIVE.code) {
            _messages.tryEmit("Sua licença vitalícia de desenvolvedor precisa estar ativa para enviar apps.")
            return
        }
        val draft = if (app == null) {
            AppFormDraft(
                developer = dev.studioName,
                published = false,
                featured = false,
                editorChoice = false
            )
        } else {
            AppFormDraft(
                id = app.id,
                title = app.title,
                developer = app.developer,
                packageName = app.packageName,
                category = app.category,
                shortDescription = app.shortDescription,
                description = app.description,
                version = app.version,
                sizeMbText = app.sizeMb.toString(),
                minAndroid = app.minAndroid,
                ageRating = app.ageRating,
                downloadUrl = app.downloadUrl,
                iconUrl = app.iconUrl,
                iconColorHex = app.iconColorHex,
                iconKey = app.iconKey,
                featured = false,
                editorChoice = false,
                published = false,
                priceText = app.priceText,
                tagsText = app.tags.joinToString(", "),
                screenshotsText = app.screenshots.joinToString("\n"),
                whatsNew = app.whatsNew
            )
        }
        pushDestination(StoreDestination.AdminEditor(draft, isDeveloperSubmission = true))
    }

    private fun pushDestination(destination: StoreDestination) {
        _backStack.update { stack ->
            if (stack.lastOrNull() == destination) stack else stack + destination
        }
    }

    fun navigateBack(): Boolean {
        val stack = _backStack.value
        if (stack.size <= 1) return false
        val newStack = stack.dropLast(1)
        _backStack.value = newStack
        val top = newStack.lastOrNull()
        _activeAppId.value = if (top is StoreDestination.AppDetail) top.appId else null
        return true
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveRecentSearch(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        _recentSearches.update { list ->
            (listOf(clean) + list.filterNot { it.equals(clean, ignoreCase = true) }).take(6)
        }
    }

    fun removeRecentSearch(term: String) {
        _recentSearches.update { list -> list.filterNot { it.equals(term, ignoreCase = true) } }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
    }

    fun selectAppsCategory(category: AppCategory?) {
        _selectedAppsCategory.value = category
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun dismissAppDialog() {
        _activeAppDialog.value = null
    }

    fun installOrDownloadApp(context: Context, app: StoreApp) {
        if (_downloadProgress.value.containsKey(app.id)) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _downloadProgress.update { it + (app.id to 0.05f) }
            _downloadStatus.update { it + (app.id to "Preparando download...") }

            val hasRealSource = !DownloadHelper.isPlaceholderOrEmptyUrl(app.downloadUrl)
            val downloadResult = if (hasRealSource) {
                DownloadHelper.downloadFileInApp(
                    context = appContext,
                    appTitle = app.title,
                    rawDownloadUrl = app.downloadUrl,
                    onProgress = { fraction, downloaded, total ->
                        _downloadProgress.update { it + (app.id to fraction) }
                        val downMb = formatSizeMb(downloaded / (1024.0 * 1024.0))
                        val label = if (total > 0L) {
                            val totalMb = formatSizeMb(total / (1024.0 * 1024.0))
                            "$downMb / $totalMb"
                        } else {
                            downMb
                        }
                        _downloadStatus.update { it + (app.id to label) }
                    }
                )
            } else {
                val steps = listOf(0.25f, 0.55f, 0.82f, 1f)
                for (step in steps) {
                    delay(150L)
                    _downloadProgress.update { it + (app.id to step) }
                    _downloadStatus.update { it + (app.id to "Salvando na Biblioteca...") }
                }
                InAppDownloadResult.NoLinkConfigured
            }

            if (downloadResult is InAppDownloadResult.Failed) {
                _downloadProgress.update { it - app.id }
                _downloadStatus.update { it - app.id }
                _activeAppDialog.value = AppDownloadDialogState(
                    appTitle = app.title,
                    statusTitle = "Não foi possível baixar o APK",
                    message = downloadResult.reason
                )
                return@launch
            }

            if (downloadResult is InAppDownloadResult.WebPageOnly) {
                _downloadProgress.update { it - app.id }
                _downloadStatus.update { it - app.id }
                _activeAppDialog.value = AppDownloadDialogState(
                    appTitle = app.title,
                    statusTitle = "Link aponta para uma página web",
                    message = "O endereço configurado abre uma página da web e não um arquivo APK direto. Para baixar tudo dentro da Nexo Store, configure um link direto (.apk) ou selecione o arquivo APK no Painel Admin.",
                    externalWebUrl = downloadResult.url
                )
                return@launch
            }

            // Record in library (cloud if signed in, session otherwise)
            var syncedToCloud = false
            if (isSignedIn && !_isUsingPreviewCatalog.value) {
                val cloudRes = repository.recordDownloadAndInstall(app)
                syncedToCloud = cloudRes.isSuccess
                if (cloudRes.isFailure) {
                    cloudRes.exceptionOrNull()?.let { _messages.tryEmit(friendlyFirestoreMessage(it)) }
                }
            } else {
                val entry = LibraryEntry(
                    id = app.id,
                    appId = app.id,
                    appTitle = app.title,
                    developer = app.developer,
                    version = app.version,
                    sizeMb = app.sizeMb,
                    iconKey = app.iconKey,
                    iconColorHex = app.iconColorHex,
                    iconUrl = app.iconUrl,
                    downloadUrl = if (DownloadHelper.isPlaceholderOrEmptyUrl(app.downloadUrl)) "" else app.downloadUrl,
                    status = "BAIXADO"
                )
                _guestLibrary.update { list ->
                    listOf(entry) + list.filterNot { it.appId == app.id }
                }
            }

            _downloadProgress.update { it - app.id }
            _downloadStatus.update { it - app.id }

            val syncNote = if (syncedToCloud) "Salvo na sua Biblioteca na nuvem." else "Salvo na Biblioteca desta sessão."
            when (downloadResult) {
                is InAppDownloadResult.DownloadedFile -> {
                    val loc = if (downloadResult.savedToPublicDownloads) {
                        "Downloads/NexoStore/${downloadResult.fileName}"
                    } else {
                        downloadResult.fileName
                    }
                    _activeAppDialog.value = AppDownloadDialogState(
                        appTitle = app.title,
                        statusTitle = "Download concluído no app!",
                        message = "Arquivo ${downloadResult.fileName} (${formatSizeMb(downloadResult.sizeMb)}) salvo em $loc.\n$syncNote",
                        localApkFile = File(downloadResult.filePath)
                    )
                }

                is InAppDownloadResult.LocalApkReady -> {
                    _activeAppDialog.value = AppDownloadDialogState(
                        appTitle = app.title,
                        statusTitle = "APK pronto no app!",
                        message = "Arquivo ${downloadResult.fileName} (${formatSizeMb(downloadResult.sizeMb)}) anexado diretamente na Nexo Store.\n$syncNote",
                        localApkFile = File(downloadResult.filePath)
                    )
                }

                InAppDownloadResult.NoLinkConfigured -> {
                    _messages.tryEmit(
                        "${app.title} adicionado à Biblioteca! Para baixar o APK real aqui no app, adicione o arquivo ou link direto no Painel Admin."
                    )
                }

                else -> Unit
            }
        }
    }

    fun openInstalledApp(context: Context, appTitle: String, downloadUrl: String) {
        val cleanUrl = if (DownloadHelper.isPlaceholderOrEmptyUrl(downloadUrl)) "" else downloadUrl.trim()
        val localFile = DownloadHelper.findLocalApkFile(context, appTitle, cleanUrl)

        when {
            localFile != null -> {
                _activeAppDialog.value = AppDownloadDialogState(
                    appTitle = appTitle,
                    statusTitle = "APK disponível no aparelho",
                    message = "O arquivo ${localFile.name} já foi baixado pela Nexo Store e está pronto para abrir.",
                    localApkFile = localFile
                )
            }

            cleanUrl.isNotBlank() && !DownloadHelper.isLocalApkRef(cleanUrl) -> {
                _activeAppDialog.value = AppDownloadDialogState(
                    appTitle = appTitle,
                    statusTitle = "Pronto para baixar no app",
                    message = "Este aplicativo possui um link direto configurado. Toque em \"Baixar APK\" para fazer o download dentro da Nexo Store sem sair do app.",
                    directDownloadUrl = cleanUrl
                )
            }

            else -> {
                _activeAppDialog.value = AppDownloadDialogState(
                    appTitle = appTitle,
                    statusTitle = "Salvo na sua Biblioteca",
                    message = if (isAdmin) {
                        "Nenhum arquivo APK ou link direto foi vinculado a este app ainda. Edite o app no Painel Admin para anexar o APK ou link direto."
                    } else {
                        "Este aplicativo está salvo na sua Biblioteca. Assim que o administrador vincular o arquivo APK ou link direto, o download aparecerá aqui."
                    }
                )
            }
        }
    }

    fun openLocalApk(context: Context, file: File) {
        DownloadHelper.openLocalApkWithSystem(context, file)
            .onFailure { err -> _messages.tryEmit(err.message ?: "Não foi possível abrir o arquivo APK.") }
    }

    fun openExternalUrl(context: Context, url: String) {
        DownloadHelper.openExternalUrlExplicitly(context, url)
            .onFailure { err -> _messages.tryEmit(err.message ?: "Não foi possível abrir o link.") }
    }

    fun removeFromLibrary(appId: String, title: String) {
        if (!isSignedIn) {
            _guestLibrary.update { list -> list.filterNot { it.appId == appId } }
            _messages.tryEmit("$title removido da Biblioteca.")
            return
        }
        viewModelScope.launch {
            repository.removeFromLibrary(appId)
                .onSuccess { _messages.tryEmit("$title removido da sua Biblioteca.") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun submitReview(app: StoreApp, rating: Int, comment: String) {
        if (!isSignedIn) {
            _requestSignIn.tryEmit("Entre com sua conta Google para publicar sua avaliação.")
            return
        }
        if (_isUsingPreviewCatalog.value) {
            _messages.tryEmit("Publique o catálogo inicial no Painel Admin para salvar avaliações.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.submitReview(app, rating, comment)
                .onSuccess { _messages.tryEmit("Avaliação publicada com sucesso!") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun deleteReview(app: StoreApp, review: AppReview) {
        if (!isSignedIn) {
            _requestSignIn.tryEmit("Entre com sua conta Google para gerenciar avaliações.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.deleteReview(app, review)
                .onSuccess { _messages.tryEmit("Avaliação removida.") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun saveApp(draft: AppFormDraft, onSaved: () -> Unit) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.saveAppAsAdmin(draft)
                .onSuccess {
                    _messages.tryEmit(if (draft.id == null) "Aplicativo publicado na loja!" else "Alterações salvas!")
                    onSaved()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.message ?: friendlyFirestoreMessage(err))
                }
            _isMutating.value = false
        }
    }

    fun togglePublished(app: StoreApp) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.toggleAppPublished(app)
                .onSuccess {
                    val state = if (!app.published) "publicado" else "ocultado (rascunho)"
                    _messages.tryEmit("${app.title} foi $state.")
                }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun toggleFeatured(app: StoreApp) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.toggleAppFeatured(app)
                .onSuccess {
                    val state = if (!app.featured) "adicionado aos destaques" else "removido dos destaques"
                    _messages.tryEmit("${app.title} $state.")
                }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun deleteApp(app: StoreApp) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.deleteAppAsAdmin(app.id)
                .onSuccess { _messages.tryEmit("${app.title} excluído do catálogo.") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun seedInitialCatalog() {
        if (!isAdmin) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.seedInitialCatalog()
                .onSuccess { count -> _messages.tryEmit("$count aplicativos carregados no catálogo!") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun clearLegacyGitHubLinks(apps: List<StoreApp>) {
        if (!isAdmin) return
        val ids = apps.filter { DownloadHelper.isGitHubPlaceholder(it.downloadUrl) }.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.clearGitHubPlaceholderUrlsAsAdmin(ids)
                .onSuccess { count -> _messages.tryEmit("$count links antigos do GitHub foram removidos!") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun saveStoreSettings(settings: StoreSettings) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.saveStoreSettingsAsAdmin(settings)
                .onSuccess { _messages.tryEmit("Configurações de taxa e pagamento atualizadas!") }
                .onFailure { err -> _messages.tryEmit(err.message ?: friendlyFirestoreMessage(err)) }
            _isMutating.value = false
        }
    }

    fun submitDeveloperLicenseRequest(studioName: String, contactEmail: String, paymentRef: String) {
        if (!isSignedIn) {
            _requestSignIn.tryEmit("Entre com sua conta Google para solicitar a licença vitalícia.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.submitDeveloperRequest(
                studioName = studioName,
                contactEmail = contactEmail,
                paymentRef = paymentRef,
                feeText = storeSettings.value.developerFeeText
            )
                .onSuccess { _messages.tryEmit("Solicitação enviada! O administrador analisará seu comprovante.") }
                .onFailure { err -> _messages.tryEmit(err.message ?: friendlyFirestoreMessage(err)) }
            _isMutating.value = false
        }
    }

    fun updateDeveloperStatus(userId: String, status: DeveloperStatus) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.updateDeveloperStatusAsAdmin(userId, status)
                .onSuccess {
                    val label = when (status) {
                        DeveloperStatus.ACTIVE -> "Licença vitalícia ativada!"
                        DeveloperStatus.SUSPENDED -> "Conta de desenvolvedor suspensa."
                        DeveloperStatus.AWAITING_APPROVAL -> "Conta movida para análise."
                    }
                    _messages.tryEmit(label)
                }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun submitDeveloperApp(draft: AppFormDraft, onSaved: () -> Unit) {
        if (!isSignedIn) {
            _requestSignIn.tryEmit("Entre com sua conta Google para enviar aplicativos.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.submitAppAsDeveloper(draft)
                .onSuccess {
                    _messages.tryEmit("Aplicativo enviado para análise do administrador!")
                    onSaved()
                }
                .onFailure { err -> _messages.tryEmit(err.message ?: friendlyFirestoreMessage(err)) }
            _isMutating.value = false
        }
    }

    fun approveApp(app: StoreApp) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.approveAppAsAdmin(app)
                .onSuccess { _messages.tryEmit("${app.title} aprovado e publicado na loja!") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun rejectApp(app: StoreApp) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isMutating.value = true
            repository.rejectAppAsAdmin(app)
                .onSuccess { _messages.tryEmit("${app.title} marcado como rejeitado.") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
            _isMutating.value = false
        }
    }

    fun toggleWishlist(app: StoreApp) {
        val currentlySaved = wishlistState.value.any { it.appId == app.id }
        val newState = !currentlySaved
        if (!isSignedIn) {
            _guestWishlist.update { list ->
                if (newState) {
                    listOf(
                        WishlistEntry(
                            id = app.id,
                            appId = app.id,
                            appTitle = app.title,
                            developer = app.developer,
                            category = app.category,
                            iconKey = app.iconKey,
                            iconColorHex = app.iconColorHex,
                            iconUrl = app.iconUrl,
                            priceText = app.priceText
                        )
                    ) + list.filterNot { it.appId == app.id }
                } else {
                    list.filterNot { it.appId == app.id }
                }
            }
            _messages.tryEmit(if (newState) "${app.title} salvo na Lista de Desejos!" else "${app.title} removido da Lista de Desejos.")
            return
        }
        viewModelScope.launch {
            repository.setWishlistState(app, newState)
                .onSuccess {
                    _messages.tryEmit(
                        if (newState) "${app.title} salvo na Lista de Desejos!"
                        else "${app.title} removido da Lista de Desejos."
                    )
                }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun submitAppReport(app: StoreApp, reason: String, details: String) {
        if (!isSignedIn) {
            _requestSignIn.tryEmit("Entre com sua conta Google para sinalizar um aplicativo.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.submitAppReport(app, reason, details)
                .onSuccess { _messages.tryEmit("Sinalização enviada ao administrador. Obrigado por ajudar!") }
                .onFailure { err -> _messages.tryEmit(err.message ?: friendlyFirestoreMessage(err)) }
            _isMutating.value = false
        }
    }

    fun resolveReport(reportId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.resolveReportAsAdmin(reportId)
                .onSuccess { _messages.tryEmit("Denúncia marcada como resolvida.") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun deleteReport(reportId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.deleteReportAsAdmin(reportId)
                .onSuccess { _messages.tryEmit("Denúncia removida.") }
                .onFailure { _messages.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun updateAllApps(context: Context, appsToUpdate: List<StoreApp>) {
        if (appsToUpdate.isEmpty()) return
        _messages.tryEmit("Atualizando ${appsToUpdate.size} app(s)...")
        appsToUpdate.forEach { installOrDownloadApp(context, it) }
    }

    fun promptSignIn(reason: String) {
        _requestSignIn.tryEmit(reason)
    }

    private companion object {
        const val TAG = "StoreViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
