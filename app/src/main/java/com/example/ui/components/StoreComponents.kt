package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppCategory
import com.example.data.StoreApp
import com.example.data.formatDownloadsCount
import com.example.data.formatRating
import com.example.data.formatSizeMb
import com.example.ui.theme.StarGold
import com.example.ui.theme.VerifiedEmerald
import com.example.util.DownloadHelper

fun iconVectorForKey(key: String): ImageVector = when (key.lowercase()) {
    "finance" -> Icons.Outlined.AccountBalanceWallet
    "game" -> Icons.Outlined.SportsEsports
    "notes" -> Icons.Outlined.EditNote
    "photo" -> Icons.Outlined.CameraAlt
    "fitness" -> Icons.Outlined.FitnessCenter
    "music" -> Icons.Outlined.MusicNote
    "learn" -> Icons.Outlined.School
    "puzzle" -> Icons.Outlined.Extension
    "race" -> Icons.Outlined.DirectionsCar
    "chat" -> Icons.Outlined.Forum
    "tools" -> Icons.Outlined.Build
    "shop" -> Icons.Outlined.ShoppingBag
    "star" -> Icons.Outlined.AutoAwesome
    else -> Icons.Rounded.Apps
}

fun categoryIcon(category: AppCategory): ImageVector = when (category) {
    AppCategory.JOGOS -> Icons.Outlined.SportsEsports
    AppCategory.PRODUTIVIDADE -> Icons.Outlined.EditNote
    AppCategory.SOCIAL -> Icons.Outlined.Forum
    AppCategory.FERRAMENTAS -> Icons.Outlined.Build
    AppCategory.ENTRETENIMENTO -> Icons.Outlined.MusicNote
    AppCategory.FINANCAS -> Icons.Outlined.AccountBalanceWallet
    AppCategory.EDUCACAO -> Icons.Outlined.School
    AppCategory.SAUDE -> Icons.Outlined.FitnessCenter
    AppCategory.COMPRAS -> Icons.Outlined.ShoppingBag
    AppCategory.MIDIA -> Icons.Outlined.CameraAlt
}

@Composable
fun AppIconBadge(
    iconKey: String,
    iconColorHex: Long,
    iconUrl: String,
    contentDescription: String,
    size: Dp = 56.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val baseColor = Color((iconColorHex and 0xFFFFFFFFL).toInt())
    val safeColor = if (baseColor.alpha == 0f) MaterialTheme.colorScheme.primary else baseColor
    val shape = RoundedCornerShape(cornerRadius)
    val lighterColor = Color(
        red = (safeColor.red + 0.18f).coerceAtMost(1f),
        green = (safeColor.green + 0.18f).coerceAtMost(1f),
        blue = (safeColor.blue + 0.18f).coerceAtMost(1f),
        alpha = 1f
    )

    val context = LocalContext.current
    val localImgFile = if (DownloadHelper.isLocalImageRef(iconUrl)) {
        DownloadHelper.resolveLocalImageFile(context, iconUrl)
    } else null
    val imageModel: Any? = when {
        localImgFile != null -> localImgFile
        iconUrl.isNotBlank() && (iconUrl.startsWith("https://") || iconUrl.startsWith("http://")) -> iconUrl
        else -> null
    }

    if (imageModel != null) {
        AsyncImage(
            model = imageModel,
            contentDescription = contentDescription,
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(lighterColor, safeColor)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVectorForKey(iconKey),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun PlaySearchBar(
    placeholder: String,
    isSignedIn: Boolean,
    userDisplayName: String,
    userPhotoUrl: String?,
    isAdmin: Boolean,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onSearchClick)
            .testTag("search_bar_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = if (onBackClick != null) 4.dp else 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("home_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(4.dp))
            } else {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Pesquisar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isAdmin) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Text(
                        text = "Admin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            IconButton(
                onClick = onProfileClick,
                modifier = Modifier.testTag("profile_avatar_button")
            ) {
                if (!isSignedIn) {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = "Entrar com conta Google",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                } else if (!userPhotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userPhotoUrl,
                        contentDescription = "Conta de $userDisplayName",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userDisplayName.firstOrNull()?.uppercase() ?: "N",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryChipsRow(
    categories: List<AppCategory>,
    selected: AppCategory?,
    onSelect: (AppCategory?) -> Unit,
    includeAllChip: Boolean = true,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (includeAllChip) {
            item {
                FilterChip(
                    selected = selected == null,
                    onClick = { onSelect(null) },
                    label = { Text("Para você") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("chip_category_all")
                )
            }
        }
        items(categories, key = { it.code }) { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(category) },
                leadingIcon = {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(category.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("chip_category_${category.code.lowercase()}")
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            OutlinedButton(
                onClick = onActionClick,
                border = null,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun AppListRow(
    app: StoreApp,
    rankNumber: Int? = null,
    isInstalled: Boolean = false,
    downloadProgress: Float? = null,
    onClick: () -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("app_row_${app.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rankNumber != null) {
                Text(
                    text = "$rankNumber",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(8.dp))
            }
            AppIconBadge(
                iconKey = app.iconKey,
                iconColorHex = app.iconColorHex,
                iconUrl = app.iconUrl,
                contentDescription = app.title,
                size = 56.dp,
                cornerRadius = 14.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${AppCategory.fromCode(app.category).label} • ${app.developer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatRating(app.ratingAvg),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (app.ratingAvg > 0.0) {
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = StarGold,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = formatSizeMb(app.sizeMb),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (app.editorChoice) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Escolha da equipe",
                            tint = VerifiedEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            if (downloadProgress != null) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.size(30.dp),
                        strokeWidth = 3.dp
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = if (isInstalled) {
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isInstalled) Color.Transparent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("app_action_${app.id}")
                ) {
                    Text(
                        text = if (isInstalled) "Abrir" else if (app.priceText.equals("Grátis", ignoreCase = true)) "Instalar" else app.priceText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun AppGridCard(
    app: StoreApp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(114.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(6.dp)
            .testTag("app_card_${app.id}")
    ) {
        AppIconBadge(
            iconKey = app.iconKey,
            iconColorHex = app.iconColorHex,
            iconUrl = app.iconUrl,
            contentDescription = app.title,
            size = 102.dp,
            cornerRadius = 22.dp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatRating(app.ratingAvg),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (app.ratingAvg > 0.0) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = StarGold,
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = formatDownloadsCount(app.downloadsCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppPreviewCard(
    app: StoreApp,
    slideIndex: Int,
    modifier: Modifier = Modifier
) {
    val base = Color((app.iconColorHex and 0xFFFFFFFFL).toInt())
    val accent = if (base.alpha == 0f) MaterialTheme.colorScheme.primary else base
    val darkTone = Color(
        red = (accent.red * 0.65f).coerceIn(0f, 1f),
        green = (accent.green * 0.65f).coerceIn(0f, 1f),
        blue = (accent.blue * 0.65f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val captions = listOf(
        Pair("Experiência rápida", app.shortDescription),
        Pair("Feito para o dia a dia", "Versão ${app.version} • ${formatSizeMb(app.sizeMb)} • Android ${app.minAndroid}"),
        Pair("Qualidade verificada", "${formatDownloadsCount(app.downloadsCount)} downloads pela Nexo Store")
    )
    val (headline, body) = captions[slideIndex % captions.size]
    val icon = when (slideIndex % 3) {
        0 -> iconVectorForKey(app.iconKey)
        1 -> Icons.Outlined.CheckCircle
        else -> Icons.Rounded.PlayArrow
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .width(236.dp)
            .height(148.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = when (slideIndex % 3) {
                            0 -> listOf(accent, darkTone)
                            1 -> listOf(darkTone, Color(0xFF0F172A))
                            else -> listOf(Color(0xFF0F766E), accent)
                        }
                    )
                )
                .padding(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.BottomEnd)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = AppCategory.fromCode(app.category).label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Column {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun RatingDistributionChart(
    averageRating: Double,
    totalReviews: Long,
    distribution: Map<Int, Int>,
    modifier: Modifier = Modifier
) {
    val maxCount = distribution.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(96.dp)
        ) {
            Text(
                text = if (averageRating <= 0.0) "0,0" else formatRating(averageRating),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Row {
                for (i in 1..5) {
                    Icon(
                        imageVector = if (averageRating >= i - 0.3) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$totalReviews aval.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (star in 5 downTo 1) {
                val count = distribution[star] ?: 0
                val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$star",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(12.dp)
                    )
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        }
    }
}

@Composable
fun StarRatingPicker(
    selectedRating: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        for (star in 1..5) {
            val isFilled = star <= selectedRating
            IconButton(
                onClick = { onSelect(star) },
                modifier = Modifier.testTag("rate_star_$star")
            ) {
                Icon(
                    imageVector = if (isFilled) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = "$star estrela${if (star > 1) "s" else ""}",
                    tint = if (isFilled) StarGold else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_state_1798480011067)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = R.drawable.img_empty_state_1798480011067,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionButton != null) {
            Spacer(Modifier.height(18.dp))
            actionButton()
        }
    }
}
