package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AgeRating
import com.example.data.AppCategory
import com.example.data.AppFormDraft
import com.example.data.AppReport
import com.example.data.DeveloperAccount
import com.example.data.DeveloperStatus
import com.example.data.StoreApp
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.formatDownloadsCount
import com.example.data.formatRating
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.iconVectorForKey
import com.example.ui.theme.StarGold
import com.example.ui.theme.VerifiedEmerald
import com.example.util.DownloadHelper
import kotlinx.coroutines.launch

private enum class AdminSection(val label: String) {
    CATALOG("Catálogo"),
    APPROVALS("Aprovações"),
    SETTINGS("Taxa/Pix")
}

private enum class AdminFilter(val label: String) {
    ALL("Todos"),
    PUBLISHED("Publicados"),
    DRAFTS("Rascunhos"),
    FEATURED("Destaques")
}

private val iconColorSwatches = listOf(
    0xFF006B58L, 0xFF3730A3L, 0xFF0284C7L, 0xFFDB2777L,
    0xFFEA580CL, 0xFF7C3AEDL, 0xFF16A34AL, 0xFFD97706L,
    0xFF2563EBL, 0xFF475569L
)

private val iconKeyChoices = listOf(
    "finance", "game", "notes", "photo", "fitness", "music",
    "learn", "puzzle", "race", "chat", "tools", "shop", "star"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    catalogState: UiState<List<StoreApp>>,
    developerAccounts: List<DeveloperAccount>,
    reports: List<AppReport> = emptyList(),
    storeSettings: StoreSettings,
    isMutating: Boolean,
    ownerEmail: String,
    onCreateNewApp: () -> Unit,
    onEditApp: (StoreApp) -> Unit,
    onOpenAppDetail: (StoreApp) -> Unit,
    onTogglePublished: (StoreApp) -> Unit,
    onToggleFeatured: (StoreApp) -> Unit,
    onDeleteApp: (StoreApp) -> Unit,
    onSeedCatalog: () -> Unit,
    onApproveApp: (StoreApp) -> Unit,
    onRejectApp: (StoreApp) -> Unit,
    onUpdateDeveloperStatus: (String, DeveloperStatus) -> Unit,
    onResolveReport: (String) -> Unit = {},
    onDeleteReport: (String) -> Unit = {},
    onSaveStoreSettings: (StoreSettings) -> Unit,
    onClearLegacyGitHubLinks: (List<StoreApp>) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(AdminSection.CATALOG) }
    var filter by remember { mutableStateOf(AdminFilter.ALL) }
    var search by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<StoreApp?>(null) }

    val handleAdminBack: () -> Unit = {
        when {
            search.isNotBlank() -> search = ""
            filter != AdminFilter.ALL -> filter = AdminFilter.ALL
            section != AdminSection.CATALOG -> section = AdminSection.CATALOG
            else -> onBack()
        }
    }

    BackHandler(enabled = section != AdminSection.CATALOG || search.isNotBlank() || filter != AdminFilter.ALL) {
        handleAdminBack()
    }

    val apps = (catalogState as? UiState.Success)?.data.orEmpty()
    val legacyGitHubCount = remember(apps) {
        apps.count { DownloadHelper.isGitHubPlaceholder(it.downloadUrl) }
    }
    val pendingReviewApps = remember(apps) {
        apps.filter { it.approvalStatus == "PENDENTE" || (it.approvalStatus == "REJEITADO" && !it.published) }
    }
    val pendingDevCount = remember(developerAccounts) {
        developerAccounts.count { it.status == DeveloperStatus.AWAITING_APPROVAL.code }
    }
    val openReportsCount = remember(reports) {
        reports.count { it.status == "ABERTA" }
    }
    val totalPending = pendingReviewApps.count { it.approvalStatus == "PENDENTE" } + pendingDevCount + openReportsCount
    val publishedCount = apps.count { it.published }
    val totalDownloads = apps.sumOf { it.downloadsCount }
    val avgRating = remember(apps) {
        val rated = apps.filter { it.ratingAvg > 0.0 }
        if (rated.isEmpty()) 0.0 else rated.map { it.ratingAvg }.average()
    }

    val filteredApps = remember(apps, filter, search) {
        apps.filter { app ->
            val matchFilter = when (filter) {
                AdminFilter.ALL -> true
                AdminFilter.PUBLISHED -> app.published
                AdminFilter.DRAFTS -> !app.published
                AdminFilter.FEATURED -> app.featured
            }
            val matchSearch = search.isBlank() ||
                app.title.contains(search, ignoreCase = true) ||
                app.developer.contains(search, ignoreCase = true) ||
                app.packageName.contains(search, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = handleAdminBack,
                            modifier = Modifier.testTag("admin_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Voltar",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Painel do Administrador",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = ownerEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreateNewApp,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_add_app_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Novo app")
                        }
                        if (apps.isEmpty()) {
                            OutlinedButton(
                                onClick = onSeedCatalog,
                                enabled = !isMutating,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_seed_catalog_button")
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Popular 12")
                            }
                        }
                    }
                    if (legacyGitHubCount > 0) {
                        OutlinedButton(
                            onClick = { onClearLegacyGitHubLinks(apps) },
                            enabled = !isMutating,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_clear_github_links_button")
                        ) {
                            Icon(Icons.Outlined.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Remover $legacyGitHubCount links antigos do GitHub")
                        }
                    }
                }
            }
        }

        // Segmented navigation between Catálogo, Aprovações, Taxa/Pix
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AdminSection.entries.forEachIndexed { index, item ->
                    val label = if (item == AdminSection.APPROVALS && totalPending > 0) {
                        "${item.label} ($totalPending)"
                    } else {
                        item.label
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AdminSection.entries.size
                        ),
                        onClick = { section = item },
                        selected = section == item,
                        modifier = Modifier.testTag("admin_section_${item.name.lowercase()}")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (section) {
            AdminSection.CATALOG -> {
                // KPI Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminKpiCard("Catálogo", "${apps.size}", "apps totais", Modifier.weight(1f))
                            AdminKpiCard("Publicados", "$publishedCount", "visíveis na loja", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminKpiCard("Downloads", formatDownloadsCount(totalDownloads), "acumulados", Modifier.weight(1f))
                            AdminKpiCard("Nota média", formatRating(avgRating), "da loja", Modifier.weight(1f))
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Filtrar catálogo (nome, dev ou pacote)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AdminFilter.entries) { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.label) }
                            )
                        }
                    }
                }

                when (catalogState) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            EmptyStateView(
                                title = "Erro no catálogo",
                                subtitle = catalogState.message
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (filteredApps.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = if (apps.isEmpty()) "Catálogo vazio" else "Nenhum app neste filtro",
                                    subtitle = if (apps.isEmpty()) {
                                        "Adicione seu primeiro aplicativo ou carregue os 12 aplicativos iniciais."
                                    } else {
                                        "Tente limpar a busca ou trocar o filtro acima."
                                    },
                                    actionButton = if (apps.isEmpty()) {
                                        {
                                            Button(
                                                onClick = onSeedCatalog,
                                                enabled = !isMutating
                                            ) {
                                                Text("Carregar catálogo inicial (12 apps)")
                                            }
                                        }
                                    } else null
                                )
                            }
                        } else {
                            items(filteredApps, key = { it.id }) { app ->
                                AdminAppCard(
                                    app = app,
                                    onClick = { onOpenAppDetail(app) },
                                    onEdit = { onEditApp(app) },
                                    onTogglePublished = { onTogglePublished(app) },
                                    onToggleFeatured = { onToggleFeatured(app) },
                                    onDelete = { pendingDelete = app }
                                )
                            }
                        }
                    }
                }
            }

            AdminSection.APPROVALS -> {
                item {
                    Text(
                        text = "Apps enviados por desenvolvedores",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (pendingReviewApps.isEmpty()) {
                    item {
                        EmptyApprovalsSectionHint(
                            title = "Nenhum app aguardando revisão",
                            subtitle = "Quando desenvolvedores com licença vitalícia enviarem apps, eles aparecerão aqui."
                        )
                    }
                } else {
                    items(pendingReviewApps, key = { "pending_${it.id}" }) { app ->
                        AdminPendingAppCard(
                            app = app,
                            isMutating = isMutating,
                            onOpenDetail = { onOpenAppDetail(app) },
                            onApprove = { onApproveApp(app) },
                            onReject = { onRejectApp(app) }
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Licenças vitalícias de desenvolvedores",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (developerAccounts.isEmpty()) {
                    item {
                        EmptyApprovalsSectionHint(
                            title = "Nenhuma solicitação de licença",
                            subtitle = "Os comprovantes enviados na aba Publicar aparecerão aqui para ativação."
                        )
                    }
                } else {
                    items(developerAccounts, key = { "dev_${it.userId}" }) { dev ->
                        AdminDeveloperAccountCard(
                            account = dev,
                            isMutating = isMutating,
                            onUpdateStatus = { newStatus ->
                                onUpdateDeveloperStatus(dev.userId, newStatus)
                            }
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Denúncias e sinalizações",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (reports.isEmpty()) {
                    item {
                        EmptyApprovalsSectionHint(
                            title = "Nenhuma denúncia recebida",
                            subtitle = "Quando usuários sinalizarem um aplicativo como impróprio, ele aparecerá aqui."
                        )
                    }
                } else {
                    items(reports, key = { "report_${it.id}" }) { report ->
                        AdminReportCard(
                            report = report,
                            isMutating = isMutating,
                            onResolve = { onResolveReport(report.id) },
                            onDelete = { onDeleteReport(report.id) }
                        )
                    }
                }
            }

            AdminSection.SETTINGS -> {
                item {
                    AdminStoreSettingsCard(
                        currentSettings = storeSettings,
                        isMutating = isMutating,
                        onSave = onSaveStoreSettings
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir ${target.title}?") },
            text = { Text("O aplicativo será removido permanentemente do catálogo da Nexo Store.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteApp(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_app_button")
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminAppCard(
    app: StoreApp,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onTogglePublished: () -> Unit,
    onToggleFeatured: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("admin_app_card_${app.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconBadge(
                    iconKey = app.iconKey,
                    iconColorHex = app.iconColorHex,
                    iconUrl = app.iconUrl,
                    contentDescription = app.title,
                    size = 48.dp,
                    cornerRadius = 12.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = app.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (app.published) {
                                VerifiedEmerald.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            }
                        ) {
                            Text(
                                text = if (app.published) "No ar" else "Rascunho",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (app.published) VerifiedEmerald else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${AppCategory.fromCode(app.category).label} • v${app.version} • ${formatDownloadsCount(app.downloadsCount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("admin_edit_${app.id}")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onTogglePublished, modifier = Modifier.testTag("admin_publish_${app.id}")) {
                        Icon(
                            imageVector = if (app.published) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = if (app.published) "Ocultar da loja" else "Publicar na loja",
                            tint = if (app.published) VerifiedEmerald else MaterialTheme.colorScheme.outline
                        )
                    }
                    IconButton(onClick = onToggleFeatured, modifier = Modifier.testTag("admin_feature_${app.id}")) {
                        Icon(
                            imageVector = if (app.featured) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (app.featured) "Remover dos destaques" else "Destacar",
                            tint = if (app.featured) StarGold else MaterialTheme.colorScheme.outline
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("admin_delete_${app.id}")) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Excluir",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminAppEditorScreen(
    initialDraft: AppFormDraft,
    isSaving: Boolean,
    isDeveloperSubmission: Boolean = false,
    onSave: (AppFormDraft) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var isImportingApk by remember { mutableStateOf(false) }
    var apkImportMessage by remember { mutableStateOf<String?>(null) }
    var apkImportError by remember { mutableStateOf<String?>(null) }
    var isImportingIcon by remember { mutableStateOf(false) }
    var iconImportError by remember { mutableStateOf<String?>(null) }
    val isEditing = !draft.id.isNullOrBlank()

    val iconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingIcon = true
            iconImportError = null
            scope.launch {
                val res = DownloadHelper.importLocalIcon(context, uri)
                isImportingIcon = false
                res.onSuccess { localRef ->
                    draft = draft.copy(iconUrl = localRef)
                }.onFailure { err ->
                    iconImportError = err.message ?: "Não foi possível importar a imagem."
                }
            }
        }
    }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isImportingApk = true
            apkImportError = null
            apkImportMessage = null
            scope.launch {
                val res = DownloadHelper.importLocalApk(context, uri)
                isImportingApk = false
                res.onSuccess { info ->
                    draft = draft.copy(
                        downloadUrl = info.localRef,
                        sizeMbText = info.sizeMb.toString(),
                        packageName = info.packageName?.takeIf { it.isNotBlank() } ?: draft.packageName,
                        version = info.versionName?.takeIf { it.isNotBlank() } ?: draft.version,
                        title = if (draft.title.isBlank() && !info.appLabel.isNullOrBlank()) info.appLabel else draft.title
                    )
                    apkImportMessage = "APK anexado: ${info.fileName} (${info.sizeMb} MB)"
                }.onFailure { err ->
                    apkImportError = err.message ?: "Não foi possível anexar o APK."
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    when {
                        isDeveloperSubmission && isEditing -> "Atualizar envio"
                        isDeveloperSubmission -> "Enviar app para revisão"
                        isEditing -> "Editar aplicativo"
                        else -> "Novo aplicativo"
                    }
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Preview Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconBadge(
                        iconKey = draft.iconKey,
                        iconColorHex = draft.iconColorHex,
                        iconUrl = draft.iconUrl,
                        contentDescription = "Prévia do ícone",
                        size = 64.dp,
                        cornerRadius = 16.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = draft.title.ifBlank { "Nome do aplicativo" },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${draft.developer.ifBlank { "Desenvolvedor" }} • ${AppCategory.fromCode(draft.category).label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "v${draft.version.ifBlank { "1.0.0" }} • ${draft.priceText.ifBlank { "Grátis" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { if (it.length <= 60) draft = draft.copy(title = it) },
                label = { Text("Nome do app *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
            )
            OutlinedTextField(
                value = draft.developer,
                onValueChange = { if (it.length <= 60) draft = draft.copy(developer = it) },
                label = { Text("Desenvolvedor / Estúdio *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_developer_input")
            )
            OutlinedTextField(
                value = draft.packageName,
                onValueChange = { if (it.length <= 100) draft = draft.copy(packageName = it) },
                label = { Text("Nome do pacote Android *") },
                placeholder = { Text("com.minhaloja.meuapp") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_package_input")
            )

            Text("Categoria", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppCategory.entries) { cat ->
                    FilterChip(
                        selected = draft.category == cat.code,
                        onClick = { draft = draft.copy(category = cat.code) },
                        label = { Text(cat.label) }
                    )
                }
            }

            Text("Cor do ícone", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(iconColorSwatches) { hex ->
                    val selected = draft.iconColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color((hex and 0xFFFFFFFFL).toInt()))
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { draft = draft.copy(iconColorHex = hex) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selecionado", tint = Color.White)
                        }
                    }
                }
            }

            Text("Símbolo do ícone", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(iconKeyChoices) { key ->
                    val selected = draft.iconKey == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { draft = draft.copy(iconKey = key) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconVectorForKey(key),
                                contentDescription = key,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = draft.shortDescription,
                onValueChange = { if (it.length <= 140) draft = draft.copy(shortDescription = it) },
                label = { Text("Resumo curto *") },
                supportingText = { Text("${draft.shortDescription.length}/140") },
                modifier = Modifier.fillMaxWidth().testTag("editor_short_desc_input")
            )
            OutlinedTextField(
                value = draft.description,
                onValueChange = { if (it.length <= 2000) draft = draft.copy(description = it) },
                label = { Text("Descrição completa *") },
                minLines = 3,
                maxLines = 6,
                supportingText = { Text("${draft.description.length}/2000") },
                modifier = Modifier.fillMaxWidth().testTag("editor_desc_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.version,
                    onValueChange = { if (it.length <= 30) draft = draft.copy(version = it) },
                    label = { Text("Versão *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.sizeMbText,
                    onValueChange = { draft = draft.copy(sizeMbText = it) },
                    label = { Text("Tamanho (MB) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.minAndroid,
                    onValueChange = { if (it.length <= 20) draft = draft.copy(minAndroid = it) },
                    label = { Text("Android mínimo") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.priceText,
                    onValueChange = { if (it.length <= 30) draft = draft.copy(priceText = it) },
                    label = { Text("Preço") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Classificação etária", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AgeRating.entries.forEach { age ->
                    FilterChip(
                        selected = draft.ageRating == age.code,
                        onClick = { draft = draft.copy(ageRating = age.code) },
                        label = { Text(age.code) }
                    )
                }
            }

            // APK File Picker OR Direct Download URL Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Arquivo APK ou link direto (download no app)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Selecione um arquivo .APK do aparelho ou informe um link direto HTTPS para baixar tudo dentro da Nexo Store, sem abrir navegador externo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val hasLocalApk = DownloadHelper.isLocalApkRef(draft.downloadUrl)
                    if (hasLocalApk) {
                        val fileName = DownloadHelper.extractLocalFileName(draft.downloadUrl)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VerifiedEmerald.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = null,
                                    tint = VerifiedEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "APK anexado no app",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VerifiedEmerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        draft = draft.copy(downloadUrl = "")
                                        apkImportMessage = null
                                    },
                                    modifier = Modifier.testTag("editor_clear_apk_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remover APK anexado")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            apkPickerLauncher.launch(
                                arrayOf(
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !isImportingApk && !isSaving,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("editor_pick_apk_button")
                    ) {
                        if (isImportingApk) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Lendo APK...")
                        } else {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (hasLocalApk) "Trocar arquivo .APK" else "Selecionar arquivo .APK do aparelho")
                        }
                    }

                    apkImportMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedEmerald
                        )
                    }
                    apkImportError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    OutlinedTextField(
                        value = if (hasLocalApk) "" else draft.downloadUrl,
                        onValueChange = { if (it.length <= 500) draft = draft.copy(downloadUrl = it) },
                        label = { Text("Ou cole o link direto do APK (HTTPS)") },
                        placeholder = { Text("https://seuservidor.com/app.apk") },
                        singleLine = true,
                        isError = DownloadHelper.isGitHubPlaceholder(draft.downloadUrl),
                        supportingText = if (DownloadHelper.isGitHubPlaceholder(draft.downloadUrl)) {
                            { Text("Use o link direto do arquivo .apk em vez da página inicial do GitHub.") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_download_url_input")
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Imagem do ícone (opcional)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val hasLocalIcon = DownloadHelper.isLocalImageRef(draft.iconUrl)
                    if (hasLocalIcon) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconBadge(
                                iconKey = draft.iconKey,
                                iconColorHex = draft.iconColorHex,
                                iconUrl = draft.iconUrl,
                                contentDescription = "Ícone selecionado",
                                size = 44.dp,
                                cornerRadius = 10.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Imagem selecionada da galeria",
                                style = MaterialTheme.typography.bodySmall,
                                color = VerifiedEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { draft = draft.copy(iconUrl = "") },
                                modifier = Modifier.testTag("editor_clear_icon_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remover ícone da galeria")
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            iconPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isImportingIcon && !isSaving,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("editor_pick_icon_button")
                    ) {
                        if (isImportingIcon) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Importando ícone...")
                        } else {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (hasLocalIcon) "Trocar ícone da galeria" else "Escolher ícone da galeria")
                        }
                    }
                    iconImportError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedTextField(
                        value = if (hasLocalIcon) "" else draft.iconUrl,
                        onValueChange = { if (it.length <= 500) draft = draft.copy(iconUrl = it) },
                        label = { Text("Ou URL HTTPS do ícone") },
                        placeholder = { Text("https://exemplo.com/icone.png") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            OutlinedTextField(
                value = draft.screenshotsText,
                onValueChange = { if (it.length <= 2500) draft = draft.copy(screenshotsText = it) },
                label = { Text("Capturas de tela (URLs HTTPS, 1 por linha, até 5)") },
                placeholder = { Text("https://exemplo.com/print1.png\nhttps://exemplo.com/print2.png") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_screenshots_input")
            )
            OutlinedTextField(
                value = draft.tagsText,
                onValueChange = { draft = draft.copy(tagsText = it) },
                label = { Text("Tags (separadas por vírgula)") },
                placeholder = { Text("offline, leve, brasil") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draft.whatsNew,
                onValueChange = { if (it.length <= 500) draft = draft.copy(whatsNew = it) },
                label = { Text("Novidades desta versão") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isDeveloperSubmission) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        ToggleRow("Publicado na loja", draft.published) { draft = draft.copy(published = it) }
                        ToggleRow("Exibir em Destaques", draft.featured) { draft = draft.copy(featured = it) }
                        ToggleRow("Selo Escolha da Equipe", draft.editorChoice) { draft = draft.copy(editorChoice = it) }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Seu aplicativo será enviado ao administrador com status \"Em análise\" antes de ficar visível na Nexo Store.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onSave(draft) },
                enabled = !isSaving,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("editor_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    when {
                        isDeveloperSubmission -> "Enviar para análise"
                        isEditing -> "Salvar alterações"
                        else -> "Publicar na Nexo Store"
                    }
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
