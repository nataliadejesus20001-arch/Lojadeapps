package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.data.LibraryEntry
import com.example.data.StoreApp
import com.example.data.UiState
import com.example.data.WishlistEntry
import com.example.data.formatSizeMb
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateView

private enum class LibraryTab(val label: String) {
    DOWNLOADED("Baixados"),
    WISHLIST("Lista de desejos")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    libraryState: UiState<List<LibraryEntry>>,
    wishlistEntries: List<WishlistEntry>,
    catalogApps: List<StoreApp>,
    downloadProgress: Map<String, Float>,
    isSignedIn: Boolean,
    onSignInClick: () -> Unit,
    onExploreClick: () -> Unit,
    onAppClick: (String) -> Unit,
    onOpenEntry: (LibraryEntry) -> Unit,
    onUpdateApp: (StoreApp) -> Unit,
    onUpdateAllApps: (List<StoreApp>) -> Unit,
    onRemoveEntry: (LibraryEntry) -> Unit,
    onInstallWishlistApp: (StoreApp) -> Unit,
    onRemoveWishlist: (StoreApp) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val catalogById = remember(catalogApps) { catalogApps.associateBy { it.id } }
    var selectedTab by remember { mutableStateOf(LibraryTab.DOWNLOADED) }

    BackHandler(enabled = selectedTab != LibraryTab.DOWNLOADED) {
        selectedTab = LibraryTab.DOWNLOADED
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (selectedTab != LibraryTab.DOWNLOADED) selectedTab = LibraryTab.DOWNLOADED
                        else onBack()
                    },
                    modifier = Modifier.testTag("library_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar"
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Biblioteca",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Seus aplicativos baixados, atualizações e lista de desejos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!isSignedIn) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sincronize sua Biblioteca",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Entre com sua conta Google para salvar downloads, favoritos e avaliações.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = onSignInClick,
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("library_sign_in_button")
                        ) {
                            Text("Entrar", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                LibraryTab.entries.forEachIndexed { index, tab ->
                    val label = if (tab == LibraryTab.WISHLIST && wishlistEntries.isNotEmpty()) {
                        "${tab.label} (${wishlistEntries.size})"
                    } else {
                        tab.label
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = LibraryTab.entries.size
                        ),
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (selectedTab) {
            LibraryTab.DOWNLOADED -> {
                when (libraryState) {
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
                                title = "Erro ao carregar biblioteca",
                                subtitle = libraryState.message
                            )
                        }
                    }

                    is UiState.Success -> {
                        val entries = libraryState.data
                        if (entries.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = "Sua biblioteca está vazia",
                                    subtitle = "Baixe aplicativos na loja para acompanhá-los e gerenciá-los aqui.",
                                    actionButton = {
                                        Button(
                                            onClick = onExploreClick,
                                            shape = RoundedCornerShape(24.dp),
                                            modifier = Modifier.testTag("explore_from_library_button")
                                        ) {
                                            Text("Explorar aplicativos")
                                        }
                                    }
                                )
                            }
                        } else {
                            val appsToUpdate = entries.mapNotNull { entry ->
                                val cat = catalogById[entry.appId]
                                if (cat != null && cat.version != entry.version) cat else null
                            }
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${entries.size} app${if (entries.size == 1) "" else "s"} na biblioteca",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = if (appsToUpdate.isNotEmpty()) {
                                                    "${appsToUpdate.size} atualização(ões) disponível(eis)"
                                                } else {
                                                    "Todos os apps estão atualizados"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                        if (appsToUpdate.isNotEmpty()) {
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = { onUpdateAllApps(appsToUpdate) },
                                                shape = RoundedCornerShape(20.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("library_update_all_button")
                                            ) {
                                                Text("Atualizar todos", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }

                            items(entries, key = { it.appId }) { entry ->
                                val catalogApp = catalogById[entry.appId]
                                val hasUpdate = catalogApp != null && catalogApp.version != entry.version
                                val progress = downloadProgress[entry.appId]
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            if (catalogApp != null) onAppClick(catalogApp.id)
                                            else onOpenEntry(entry)
                                        }
                                        .testTag("library_item_${entry.appId}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppIconBadge(
                                            iconKey = entry.iconKey,
                                            iconColorHex = entry.iconColorHex,
                                            iconUrl = entry.iconUrl,
                                            contentDescription = entry.appTitle,
                                            size = 54.dp,
                                            cornerRadius = 14.dp
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.appTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${entry.developer} • v${entry.version} • ${formatSizeMb(entry.sizeMb)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (hasUpdate && catalogApp != null) {
                                                Spacer(Modifier.height(4.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                                ) {
                                                    Text(
                                                        text = "Nova versão ${catalogApp.version}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (progress != null) {
                                            CircularProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 3.dp
                                            )
                                        } else if (hasUpdate && catalogApp != null) {
                                            Button(
                                                onClick = { onUpdateApp(catalogApp) },
                                                shape = RoundedCornerShape(20.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Atualizar", style = MaterialTheme.typography.labelMedium)
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onOpenEntry(entry) },
                                                shape = RoundedCornerShape(20.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Abrir", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                        IconButton(
                                            onClick = { onRemoveEntry(entry) },
                                            modifier = Modifier.testTag("remove_library_${entry.appId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Remover ${entry.appTitle}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.WISHLIST -> {
                if (wishlistEntries.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Lista de desejos vazia",
                            subtitle = "Toque no ícone de favoritos na página de qualquer aplicativo para salvá-lo aqui.",
                            actionButton = {
                                Button(
                                    onClick = onExploreClick,
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Text("Descobrir apps")
                                }
                            }
                        )
                    }
                } else {
                    items(wishlistEntries, key = { "wish_${it.appId}" }) { wish ->
                        val catalogApp = catalogById[wish.appId]
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onAppClick(wish.appId) }
                                .testTag("wishlist_item_${wish.appId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    iconKey = wish.iconKey,
                                    iconColorHex = wish.iconColorHex,
                                    iconUrl = wish.iconUrl,
                                    contentDescription = wish.appTitle,
                                    size = 54.dp,
                                    cornerRadius = 14.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = wish.appTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${wish.developer} • ${AppCategory.fromCode(wish.category).label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (catalogApp != null) {
                                    Button(
                                        onClick = { onInstallWishlistApp(catalogApp) },
                                        shape = RoundedCornerShape(20.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Instalar", style = MaterialTheme.typography.labelMedium)
                                    }
                                    IconButton(
                                        onClick = { onRemoveWishlist(catalogApp) },
                                        modifier = Modifier.testTag("remove_wishlist_${wish.appId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkRemove,
                                            contentDescription = "Remover dos favoritos",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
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
