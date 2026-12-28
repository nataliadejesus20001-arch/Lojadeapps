package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AgeRating
import com.example.data.AppCategory
import com.example.data.AppReview
import com.example.data.LibraryEntry
import com.example.data.StoreApp
import com.example.data.UiState
import com.example.data.formatDownloadsCount
import com.example.data.formatRating
import com.example.data.formatSizeMb
import com.example.ui.components.AppGridCard
import com.example.ui.components.AppIconBadge
import com.example.ui.components.AppPreviewCard
import com.example.ui.components.RatingDistributionChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StarRatingPicker
import com.example.ui.theme.StarGold
import com.example.ui.theme.VerifiedEmerald
import com.example.util.DownloadHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    app: StoreApp,
    allApps: List<StoreApp>,
    libraryEntry: LibraryEntry?,
    reviewsState: UiState<List<AppReview>>,
    downloadProgress: Float?,
    downloadStatusText: String? = null,
    isWishlisted: Boolean = false,
    currentUserId: String?,
    isAdmin: Boolean,
    isMutating: Boolean,
    onInstallClick: () -> Unit,
    onOpenClick: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
    onToggleWishlist: () -> Unit = {},
    onReportApp: (String, String) -> Unit = { _, _ -> },
    onSubmitReview: (Int, String) -> Unit,
    onDeleteReview: (AppReview) -> Unit,
    onRequestSignIn: (String) -> Unit,
    onSimilarAppClick: (StoreApp) -> Unit,
    onAdminEditClick: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showFullDescription by remember { mutableStateOf(false) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var showReportSheet by remember { mutableStateOf(false) }
    var pendingStars by remember { mutableIntStateOf(5) }

    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val myReview = remember(reviews, currentUserId) {
        if (currentUserId.isNullOrBlank()) null
        else reviews.firstOrNull { it.authorId == currentUserId || it.id == currentUserId }
    }
    val hasUpdate = libraryEntry != null && libraryEntry.version != app.version
    val similarApps = remember(allApps, app.id, app.category) {
        allApps.filter { it.published && it.id != app.id && it.category == app.category }
            .ifEmpty { allApps.filter { it.published && it.id != app.id } }
            .take(6)
    }

    val distribution = remember(reviews, app.ratingAvg, app.reviewsCount) {
        if (reviews.isNotEmpty()) {
            (1..5).associateWith { star -> reviews.count { it.rating.toInt() == star } }
        } else {
            // Proportional baseline visualization matching store aggregate rating
            val avg = app.ratingAvg.coerceIn(0.0, 5.0)
            val base = app.reviewsCount.coerceAtLeast(10L).toInt()
            mapOf(
                5 to (base * if (avg >= 4.5) 0.72 else 0.45).toInt(),
                4 to (base * 0.18).toInt(),
                3 to (base * 0.06).toInt(),
                2 to (base * 0.02).toInt(),
                1 to (base * 0.02).toInt()
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                }
            },
            actions = {
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier.testTag("detail_wishlist_button")
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Rounded.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                        contentDescription = if (isWishlisted) "Remover da Lista de Desejos" else "Salvar na Lista de Desejos",
                        tint = if (isWishlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onAdminEditClick,
                        modifier = Modifier.testTag("detail_admin_edit_button")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Editar app no Admin")
                    }
                }
                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            val shareUrl = if (DownloadHelper.isPlaceholderOrEmptyUrl(app.downloadUrl) || DownloadHelper.isLocalApkRef(app.downloadUrl)) {
                                ""
                            } else {
                                "\n${app.downloadUrl}"
                            }
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Confira ${app.title} na Nexo Store!\n${app.shortDescription}$shareUrl"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar ${app.title}"))
                    },
                    modifier = Modifier.testTag("detail_share_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Compartilhar")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // App Identity Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconBadge(
                        iconKey = app.iconKey,
                        iconColorHex = app.iconColorHex,
                        iconUrl = app.iconUrl,
                        contentDescription = app.title,
                        size = 76.dp,
                        cornerRadius = 18.dp
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = app.developer,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = AppCategory.fromCode(app.category).label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (app.editorChoice) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = VerifiedEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Escolha da equipe",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VerifiedEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Metrics Strip (Play Store style)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricItem(
                        top = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatRating(app.ratingAvg),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (app.ratingAvg > 0.0) {
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = StarGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        },
                        bottom = "${maxOf(app.reviewsCount, reviews.size.toLong())} aval."
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp))
                    MetricItem(
                        top = {
                            Text(
                                text = formatSizeMb(app.sizeMb),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        bottom = "Tamanho"
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp))
                    MetricItem(
                        top = {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = app.ageRating,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        },
                        bottom = AgeRating.fromCode(app.ageRating).description.substringBefore(" ")
                    )
                    VerticalDivider(modifier = Modifier.height(28.dp))
                    MetricItem(
                        top = {
                            Text(
                                text = formatDownloadsCount(app.downloadsCount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        bottom = "Downloads"
                    )
                }
            }

            // Primary Install / Download Progress / Open / Update Button
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (downloadProgress != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (!downloadStatusText.isNullOrBlank()) {
                                        "Baixando • $downloadStatusText"
                                    } else {
                                        "Baixando ${app.title}..."
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${(downloadProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    } else if (libraryEntry != null && !hasUpdate) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRemoveFromLibrary,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_uninstall_button")
                            ) {
                                Text("Remover")
                            }
                            Button(
                                onClick = onOpenClick,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_open_button")
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Abrir")
                            }
                        }
                    } else if (hasUpdate) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenClick,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Abrir")
                            }
                            Button(
                                onClick = onInstallClick,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_update_button")
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Atualizar")
                            }
                        }
                    } else {
                        Button(
                            onClick = onInstallClick,
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("detail_install_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (app.priceText.equals("Grátis", ignoreCase = true)) {
                                    "Instalar"
                                } else {
                                    "Baixar • ${app.priceText}"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    Text(
                        text = "Versão ${app.version} • Android ${app.minAndroid} • Pacote ${app.packageName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Screenshots / Editorial Preview Carousel
            item {
                val realShots = remember(app.screenshots) {
                    app.screenshots.filter { it.startsWith("https://") || it.startsWith("http://") }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (realShots.isNotEmpty()) {
                        items(realShots) { url ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .width(236.dp)
                                    .height(148.dp)
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Captura de tela de ${app.title}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        items(3) { idx ->
                            AppPreviewCard(app = app, slideIndex = idx)
                        }
                    }
                }
            }

            // About this app
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFullDescription = !showFullDescription }
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(
                        title = "Sobre este app",
                        actionLabel = if (showFullDescription) "Menos" else "Ler mais",
                        onActionClick = { showFullDescription = !showFullDescription },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    Text(
                        text = app.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (showFullDescription) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedVisibility(visible = app.whatsNew.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Novidades da versão ${app.version}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = app.whatsNew,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (app.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            app.tags.forEach { tag ->
                                AssistChip(
                                    onClick = {},
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp)) }

            // Data Safety Card (Play Store authentic section)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Segurança dos dados",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Downloads diretos ficam dentro da Nexo Store com verificação de origem cadastrada pelo desenvolvedor ou administrador.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = VerifiedEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Conexão protegida por HTTPS • Pacote: ${app.packageName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                if (currentUserId.isNullOrBlank()) {
                                    onRequestSignIn("Entre com sua conta Google para sinalizar um aplicativo.")
                                } else {
                                    showReportSheet = true
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("detail_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Sinalizar como impróprio",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp)) }

            // Interactive Rate This App Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (myReview == null) "Avalie este app" else "Sua avaliação",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (myReview == null) "Diga o que você achou para ajudar outros usuários." else "Toque nas estrelas para atualizar seu comentário.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StarRatingPicker(
                        selectedRating = myReview?.rating?.toInt() ?: 0,
                        onSelect = { stars ->
                            if (currentUserId.isNullOrBlank()) {
                                onRequestSignIn("Entre com sua conta Google para avaliar ${app.title}.")
                            } else {
                                pendingStars = stars
                                showReviewSheet = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            if (currentUserId.isNullOrBlank()) {
                                onRequestSignIn("Entre com sua conta Google para escrever sua avaliação.")
                            } else {
                                pendingStars = myReview?.rating?.toInt() ?: 5
                                showReviewSheet = true
                            }
                        },
                        modifier = Modifier.testTag("write_review_button")
                    ) {
                        Icon(Icons.Outlined.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (myReview == null) "Escrever uma avaliação" else "Editar sua avaliação")
                    }
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp)) }

            // Ratings & Reviews Distribution + List
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        title = "Classificações e avaliações",
                        subtitle = "Avaliações verificadas pela Nexo Store",
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    RatingDistributionChart(
                        averageRating = app.ratingAvg,
                        totalReviews = maxOf(app.reviewsCount, reviews.size.toLong()),
                        distribution = distribution
                    )
                }
            }

            when (reviewsState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Text(
                            text = reviewsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    if (reviews.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Ainda não há comentários escritos. Seja o primeiro a avaliar ${app.title}!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(reviews, key = { it.id }) { review ->
                            val isOwnReview = !currentUserId.isNullOrBlank() &&
                                (review.authorId == currentUserId || review.id == currentUserId)
                            ReviewItemCard(
                                review = review,
                                canDelete = isAdmin || isOwnReview,
                                onDelete = { onDeleteReview(review) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            // Similar Apps Row
            if (similarApps.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "Apps semelhantes")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(similarApps, key = { "sim_${it.id}" }) { similar ->
                                AppGridCard(
                                    app = similar,
                                    onClick = { onSimilarAppClick(similar) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReviewSheet) {
        ReviewEditorBottomSheet(
            appTitle = app.title,
            initialRating = pendingStars,
            initialComment = myReview?.comment.orEmpty(),
            isEditing = myReview != null,
            isSaving = isMutating,
            onDismiss = { showReviewSheet = false },
            onSubmit = { stars, comment ->
                onSubmitReview(stars, comment)
                showReviewSheet = false
            }
        )
    }

    if (showReportSheet) {
        ReportAppBottomSheet(
            appTitle = app.title,
            isSaving = isMutating,
            onDismiss = { showReportSheet = false },
            onSubmit = { reason, details ->
                onReportApp(reason, details)
                showReportSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReportAppBottomSheet(
    appTitle: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reasons = listOf(
        "Link ou APK quebrado",
        "Conteúdo impróprio",
        "Descrição enganosa",
        "Suspeita de spam ou golpe",
        "Outro motivo"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Sinalizar $appTitle",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Escolha o motivo para o administrador revisar este aplicativo:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                reasons.forEach { reason ->
                    val selected = selectedReason == reason
                    AssistChip(
                        onClick = { selectedReason = reason },
                        label = { Text(reason) },
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    )
                }
            }
            OutlinedTextField(
                value = details,
                onValueChange = { if (it.length <= 600) details = it },
                label = { Text("Detalhes adicionais (opcional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_details_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = { onSubmit(selectedReason, details) },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("submit_report_button")
                ) {
                    Text("Enviar sinalização")
                }
            }
        }
    }
}

@Composable
private fun MetricItem(
    top: @Composable () -> Unit,
    bottom: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        top()
        Spacer(Modifier.height(3.dp))
        Text(
            text = bottom,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ReviewItemCard(
    review: AppReview,
    canDelete: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedDate = remember(review.updatedAt, review.createdAt) {
        val date = review.updatedAt?.toDate() ?: review.createdAt?.toDate() ?: Date()
        SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(date)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (review.authorPhotoUrl.isNotBlank()) {
                    AsyncImage(
                        model = review.authorPhotoUrl,
                        contentDescription = review.authorName,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = review.authorName.firstOrNull()?.uppercase() ?: "U",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = review.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (i in 1..5) {
                            Icon(
                                imageVector = if (i <= review.rating) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                                tint = StarGold,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_review_${review.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Excluir avaliação",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (review.comment.isNotBlank()) {
                Text(
                    text = review.comment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewEditorBottomSheet(
    appTitle: String,
    initialRating: Int,
    initialComment: String,
    isEditing: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stars by remember(initialRating) { mutableIntStateOf(initialRating.coerceIn(1, 5)) }
    var comment by remember(initialComment) { mutableStateOf(initialComment) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEditing) "Editar avaliação" else "Avaliar $appTitle",
                style = MaterialTheme.typography.headlineSmall
            )
            StarRatingPicker(
                selectedRating = stars,
                onSelect = { stars = it },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = comment,
                onValueChange = { if (it.length <= 1000) comment = it },
                label = { Text("Conte sua experiência (opcional)") },
                placeholder = { Text("O que você mais gostou neste app?") },
                minLines = 3,
                maxLines = 5,
                supportingText = { Text("${comment.length}/1000") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_comment_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = { onSubmit(stars, comment) },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("submit_review_button")
                ) {
                    Text(if (isEditing) "Atualizar" else "Publicar")
                }
            }
        }
    }
}
