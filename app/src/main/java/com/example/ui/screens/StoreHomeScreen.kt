package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppCategory
import com.example.data.LibraryEntry
import com.example.data.StoreApp
import com.example.data.UiState
import com.example.ui.components.AppGridCard
import com.example.ui.components.AppListRow
import com.example.ui.components.CategoryChipsRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PlaySearchBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryIcon
import com.example.ui.theme.VerifiedEmerald

@Composable
fun StoreHomeScreen(
    isGamesTab: Boolean,
    catalogState: UiState<List<StoreApp>>,
    libraryEntries: List<LibraryEntry>,
    selectedCategory: AppCategory?,
    downloadProgress: Map<String, Float>,
    isSignedIn: Boolean,
    userDisplayName: String,
    userPhotoUrl: String?,
    isAdmin: Boolean,
    isMutating: Boolean,
    onSelectCategoryChip: (AppCategory?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCategory: (AppCategory) -> Unit,
    onAppClick: (StoreApp) -> Unit,
    onInstallOrOpen: (StoreApp, Boolean) -> Unit,
    onSeedCatalog: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val installedIds = remember(libraryEntries) { libraryEntries.map { it.appId }.toSet() }
    val allCategories = remember(isGamesTab) {
        if (isGamesTab) {
            listOf(AppCategory.JOGOS, AppCategory.ENTRETENIMENTO, AppCategory.MIDIA)
        } else {
            AppCategory.entries.filter { it != AppCategory.JOGOS }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            PlaySearchBar(
                placeholder = if (isGamesTab) "Pesquisar jogos incríveis" else "Pesquisar apps e jogos",
                isSignedIn = isSignedIn,
                userDisplayName = userDisplayName,
                userPhotoUrl = userPhotoUrl,
                isAdmin = isAdmin,
                onSearchClick = onOpenSearch,
                onProfileClick = onOpenProfile,
                onBackClick = when {
                    !isGamesTab && selectedCategory != null -> ({ onSelectCategoryChip(null) })
                    isGamesTab -> onBack
                    else -> null
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        if (!isGamesTab) {
            item {
                CategoryChipsRow(
                    categories = allCategories,
                    selected = selectedCategory,
                    onSelect = onSelectCategoryChip,
                    includeAllChip = true
                )
            }
        }

        when (catalogState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyStateView(
                        title = "Ops, algo deu errado",
                        subtitle = catalogState.message
                    )
                }
            }

            is UiState.Success -> {
                val publishedApps = catalogState.data.filter { it.published }
                val baseList = if (isGamesTab) {
                    publishedApps.filter { it.category == AppCategory.JOGOS.code }
                } else {
                    if (selectedCategory == null) publishedApps
                    else publishedApps.filter { it.category == selectedCategory.code }
                }

                if (publishedApps.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = if (isAdmin) "Sua loja está pronta para estrear!" else "Nenhum app publicado ainda",
                            subtitle = if (isAdmin) {
                                "Carregue os 12 aplicativos iniciais em um toque ou cadastre seus próprios apps no Painel Admin."
                            } else {
                                "O administrador ainda não publicou aplicativos no catálogo."
                            },
                            actionButton = if (isAdmin) {
                                {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = onSeedCatalog,
                                            enabled = !isMutating,
                                            modifier = Modifier.testTag("seed_catalog_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CloudUpload,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Popular 12 apps")
                                        }
                                        Button(
                                            onClick = onOpenAdminPanel,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        ) {
                                            Text("Abrir Admin")
                                        }
                                    }
                                }
                            } else null
                        )
                    }
                } else {
                    // Editorial Hero Banner
                    item {
                        val heroApp = baseList.firstOrNull { it.featured } ?: baseList.firstOrNull()
                        StoreHeroBanner(
                            isGamesTab = isGamesTab,
                            featuredApp = heroApp,
                            onAction = {
                                if (heroApp != null) onAppClick(heroApp)
                                else onOpenSearch()
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // Featured horizontal carousel
                    val featuredList = baseList.filter { it.featured }.ifEmpty { baseList.take(6) }
                    if (featuredList.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = if (isGamesTab) "Destaques em jogos" else "Recomendados para você",
                                    subtitle = if (selectedCategory != null) selectedCategory.label else "Curadoria Nexo Store",
                                    actionLabel = "Ver mais",
                                    onActionClick = {
                                        onOpenCategory(
                                            selectedCategory ?: if (isGamesTab) AppCategory.JOGOS else AppCategory.PRODUTIVIDADE
                                        )
                                    }
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(featuredList, key = { "feat_${it.id}" }) { app ->
                                        AppGridCard(
                                            app = app,
                                            onClick = { onAppClick(app) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Editor's choice banner strip
                    val editorChoiceApps = baseList.filter { it.editorChoice }
                    if (editorChoiceApps.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = VerifiedEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Escolha da equipe",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                Column {
                                    editorChoiceApps.take(3).forEach { app ->
                                        AppListRow(
                                            app = app,
                                            isInstalled = app.id in installedIds,
                                            downloadProgress = downloadProgress[app.id],
                                            onClick = { onAppClick(app) },
                                            onActionClick = { onInstallOrOpen(app, app.id in installedIds) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Top charts numbered list
                    val topCharts = baseList.sortedByDescending { it.downloadsCount }
                    if (topCharts.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = if (isGamesTab) "Jogos em alta" else "Mais baixados",
                                subtitle = "Ranking por downloads",
                                actionLabel = "Ver mais",
                                onActionClick = {
                                    onOpenCategory(
                                        selectedCategory ?: if (isGamesTab) AppCategory.JOGOS else AppCategory.FERRAMENTAS
                                    )
                                }
                            )
                        }
                        itemsIndexed(
                            items = topCharts,
                            key = { _, item -> "rank_${item.id}" }
                        ) { index, app ->
                            AppListRow(
                                app = app,
                                rankNumber = index + 1,
                                isInstalled = app.id in installedIds,
                                downloadProgress = downloadProgress[app.id],
                                onClick = { onAppClick(app) },
                                onActionClick = { onInstallOrOpen(app, app.id in installedIds) }
                            )
                        }
                    }

                    // Categories Explorer Grid
                    if (!isGamesTab) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "Explorar categorias",
                                    subtitle = "Encontre exatamente o que procura"
                                )
                                val pairs = AppCategory.entries.chunked(2)
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pairs.forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { category ->
                                                val count = publishedApps.count { it.category == category.code }
                                                CategoryTileCard(
                                                    category = category,
                                                    appCount = count,
                                                    onClick = { onOpenCategory(category) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreHeroBanner(
    isGamesTab: Boolean,
    featuredApp: StoreApp?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawableRes = if (isGamesTab) {
        R.drawable.img_hero_games_1798480010388
    } else {
        R.drawable.img_hero_featured_1798480010351
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null

    Surface(
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onAction)
            .testTag(if (isGamesTab) "hero_games_banner" else "hero_apps_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = drawableRes,
                contentDescription = if (isGamesTab) "Banner em destaque de jogos" else "Banner em destaque de apps",
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xDD081714),
                                Color(0x99081714),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = if (isGamesTab) "EM DESTAQUE • JOGOS" else "SELEÇÃO DA SEMANA",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Column(modifier = Modifier.fillMaxWidth(0.76f)) {
                    Text(
                        text = featuredApp?.title ?: if (isGamesTab) "Mundos para explorar" else "Apps essenciais",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = featuredApp?.shortDescription ?: "Descubra aplicativos verificados na Nexo Store.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Explorar",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF005142)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF005142),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTileCard(
    category: AppCategory,
    appCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("category_tile_${category.code.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (appCount == 1) "1 app" else "$appCount apps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
