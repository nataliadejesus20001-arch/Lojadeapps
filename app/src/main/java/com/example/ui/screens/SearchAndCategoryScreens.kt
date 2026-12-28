package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.data.LibraryEntry
import com.example.data.StoreApp
import com.example.ui.SortOrder
import com.example.ui.components.AppListRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.categoryIcon

@Composable
fun SearchScreen(
    query: String,
    recentSearches: List<String>,
    allApps: List<StoreApp>,
    libraryEntries: List<LibraryEntry>,
    downloadProgress: Map<String, Float>,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onOpenCategory: (AppCategory) -> Unit,
    onAppClick: (StoreApp) -> Unit,
    onInstallOrOpen: (StoreApp, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    val publishedApps = remember(allApps) { allApps.filter { it.published } }
    val installedIds = remember(libraryEntries) { libraryEntries.map { it.appId }.toSet() }
    val results = remember(query, publishedApps) {
        val clean = query.trim()
        if (clean.isEmpty()) emptyList()
        else publishedApps.filter { app ->
            app.title.contains(clean, ignoreCase = true) ||
                app.developer.contains(clean, ignoreCase = true) ||
                AppCategory.fromCode(app.category).label.contains(clean, ignoreCase = true) ||
                app.shortDescription.contains(clean, ignoreCase = true) ||
                app.tags.any { it.contains(clean, ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("search_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar"
                    )
                }
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Buscar apps, jogos, devs...") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("search_input_field")
                )
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Limpar pesquisa"
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (query.isBlank()) {
                item {
                    if (recentSearches.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Buscas recentes",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onClearRecentSearches,
                                modifier = Modifier.testTag("search_clear_history_button")
                            ) {
                                Text("Limpar histórico")
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recentSearches, key = { "recent_$it" }) { term ->
                                AssistChip(
                                    onClick = {
                                        onQueryChange(term)
                                        onSubmitQuery(term)
                                    },
                                    label = { Text(term) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remover $term",
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(18.dp)
                                                .clickable { onRemoveRecentSearch(term) }
                                        )
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    Text(
                        text = "Categorias",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                items(AppCategory.entries, key = { it.code }) { category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCategory(category) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else if (results.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Nenhum resultado para \"$query\"",
                        subtitle = "Tente buscar por outro termo, nome do desenvolvedor ou categoria."
                    )
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${results.size} resultado${if (results.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(results, key = { it.id }) { app ->
                    AppListRow(
                        app = app,
                        isInstalled = app.id in installedIds,
                        downloadProgress = downloadProgress[app.id],
                        onClick = {
                            onSubmitQuery(query)
                            onAppClick(app)
                        },
                        onActionClick = { onInstallOrOpen(app, app.id in installedIds) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListScreen(
    category: AppCategory,
    allApps: List<StoreApp>,
    libraryEntries: List<LibraryEntry>,
    sortOrder: SortOrder,
    downloadProgress: Map<String, Float>,
    onSortOrderChange: (SortOrder) -> Unit,
    onAppClick: (StoreApp) -> Unit,
    onInstallOrOpen: (StoreApp, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val installedIds = remember(libraryEntries) { libraryEntries.map { it.appId }.toSet() }
    val filtered = remember(allApps, category, sortOrder) {
        val base = allApps.filter { it.published && it.category == category.code }
        when (sortOrder) {
            SortOrder.POPULAR -> base.sortedByDescending { it.downloadsCount }
            SortOrder.TOP_RATED -> base.sortedByDescending { it.ratingAvg }
            SortOrder.NEWEST -> base.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(category.label) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("category_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SortOrder.entries) { order ->
                FilterChip(
                    selected = sortOrder == order,
                    onClick = { onSortOrderChange(order) },
                    label = { Text(order.label) },
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Nenhum app em ${category.label}",
                        subtitle = "Volte em breve ou explore outra categoria."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { app ->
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
