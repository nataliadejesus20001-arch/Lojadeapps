package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.data.DeveloperAccount
import com.example.data.DeveloperStatus
import com.example.data.StoreApp
import com.example.data.StoreSettings
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.StarGold
import com.example.ui.theme.VerifiedEmerald

@Composable
fun DeveloperPortalScreen(
    isSignedIn: Boolean,
    userEmail: String,
    storeSettings: StoreSettings,
    developerAccount: DeveloperAccount?,
    developerApps: List<StoreApp>,
    isMutating: Boolean,
    onRequestSignIn: () -> Unit,
    onSubmitLicenseRequest: (studioName: String, contactEmail: String, paymentRef: String) -> Unit,
    onCreateNewApp: () -> Unit,
    onEditApp: (StoreApp) -> Unit,
    onOpenAppDetail: (StoreApp) -> Unit,
    onCopyPaymentInstructions: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val devStatus = developerAccount?.let { DeveloperStatus.fromCode(it.status) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("publish_back_button")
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
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Publish,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Publicar na Nexo Store",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Console do Desenvolvedor • Taxa única vitalícia",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // State 5: Active Lifetime Developer Console
        if (isSignedIn && devStatus == DeveloperStatus.ACTIVE && developerAccount != null) {
            item {
                ActiveLicenseBanner(
                    account = developerAccount,
                    appsCount = developerApps.size,
                    approvedCount = developerApps.count { it.approvalStatus == "APROVADO" && it.published },
                    pendingCount = developerApps.count { it.approvalStatus == "PENDENTE" },
                    onCreateNewApp = onCreateNewApp
                )
            }

            item {
                Text(
                    text = "Meus aplicativos enviados",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (developerApps.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Nenhum aplicativo enviado ainda",
                        subtitle = "Toque em \"Enviar novo app\" para submeter seu primeiro aplicativo à revisão do administrador."
                    )
                }
            } else {
                items(developerApps, key = { it.id }) { app ->
                    DeveloperAppRowCard(
                        app = app,
                        onClick = { onOpenAppDetail(app) },
                        onEdit = { onEditApp(app) }
                    )
                }
            }
        } else {
            // Fee info card shown for guests, applicants, pending, and suspended devs
            item {
                LifetimeFeeCard(
                    settings = storeSettings,
                    onCopied = onCopyPaymentInstructions
                )
            }

            when {
                !isSignedIn -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Pronto para publicar seus apps?",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Entre com sua conta Google para vincular sua licença vitalícia, enviar o comprovante da taxa única e gerenciar seus aplicativos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onRequestSignIn,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("dev_sign_in_button")
                                ) {
                                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Entrar com Google para publicar")
                                }
                            }
                        }
                    }
                }

                developerAccount == null -> {
                    item {
                        DeveloperRequestFormCard(
                            initialStudio = "",
                            initialEmail = userEmail,
                            initialPaymentRef = "",
                            buttonLabel = "Solicitar licença vitalícia",
                            isMutating = isMutating,
                            onSubmit = onSubmitLicenseRequest
                        )
                    }
                }

                devStatus == DeveloperStatus.AWAITING_APPROVAL -> {
                    item {
                        PendingApprovalCard(
                            account = developerAccount,
                            isMutating = isMutating,
                            onUpdateRequest = onSubmitLicenseRequest
                        )
                    }
                }

                devStatus == DeveloperStatus.SUSPENDED -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Block,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Conta de desenvolvedor suspensa",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "Sua conta (${developerAccount.studioName}) está temporariamente suspensa pelo administrador da loja. Entre em contato para mais detalhes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LifetimeFeeCard(
    settings: StoreSettings,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.feeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sem mensalidades ou anuidade",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = settings.developerFeeText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = settings.feeDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FeePerkRow("Publique aplicativos ilimitados após aprovação")
                FeePerkRow("Envie atualizações e novas versões quando quiser")
                FeePerkRow("Receba avaliações e downloads direto na Nexo Store")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Instruções de pagamento",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = settings.paymentInstructions,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (settings.paymentInstructions.isNotBlank()) {
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(settings.paymentInstructions))
                                onCopied()
                            },
                            modifier = Modifier.testTag("dev_copy_payment_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Copiar instruções / Pix")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeePerkRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = VerifiedEmerald,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DeveloperRequestFormCard(
    initialStudio: String,
    initialEmail: String,
    initialPaymentRef: String,
    buttonLabel: String,
    isMutating: Boolean,
    onSubmit: (String, String, String) -> Unit
) {
    var studioName by remember(initialStudio) { mutableStateOf(initialStudio) }
    var contactEmail by remember(initialEmail) { mutableStateOf(initialEmail) }
    var paymentRef by remember(initialPaymentRef) { mutableStateOf(initialPaymentRef) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Cadastro de Desenvolvedor",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = studioName,
                onValueChange = { if (it.length <= 80) studioName = it },
                label = { Text("Nome do estúdio ou desenvolvedor *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_input")
            )
            OutlinedTextField(
                value = contactEmail,
                onValueChange = { if (it.length <= 120) contactEmail = it },
                label = { Text("E-mail de contato *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_email_input")
            )
            OutlinedTextField(
                value = paymentRef,
                onValueChange = { if (it.length <= 200) paymentRef = it },
                label = { Text("Código / comprovante do pagamento *") },
                placeholder = { Text("Ex: ID da transação Pix ou recibo") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_payment_ref_input")
            )
            Button(
                onClick = { onSubmit(studioName, contactEmail, paymentRef) },
                enabled = !isMutating,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("dev_submit_request_button")
            ) {
                if (isMutating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun PendingApprovalCard(
    account: DeveloperAccount,
    isMutating: Boolean,
    onUpdateRequest: (String, String, String) -> Unit
) {
    var editingRef by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = StarGold.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, StarGold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.HourglassTop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Pagamento em análise",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "O administrador está conferindo seu comprovante da taxa única (${account.feeText}) para liberar o envio de aplicativos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "Estúdio: ${account.studioName}\nE-mail: ${account.contactEmail}\nComprovante: ${account.paymentRef}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { editingRef = !editingRef },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("dev_edit_ref_button")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (editingRef) "Cancelar edição" else "Atualizar comprovante")
                }
            }
        }

        if (editingRef) {
            DeveloperRequestFormCard(
                initialStudio = account.studioName,
                initialEmail = account.contactEmail,
                initialPaymentRef = account.paymentRef,
                buttonLabel = "Salvar e reenviar análise",
                isMutating = isMutating,
                onSubmit = { studio, email, ref ->
                    onUpdateRequest(studio, email, ref)
                    editingRef = false
                }
            )
        }
    }
}

@Composable
private fun ActiveLicenseBanner(
    account: DeveloperAccount,
    appsCount: Int,
    approvedCount: Int,
    pendingCount: Int,
    onCreateNewApp: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = VerifiedEmerald,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.studioName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Licença Vitalícia Ativa • ${account.feeText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VerifiedEmerald
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatChip(label = "Enviados", value = "$appsCount", modifier = Modifier.weight(1f))
                MiniStatChip(label = "No ar", value = "$approvedCount", modifier = Modifier.weight(1f))
                MiniStatChip(label = "Em análise", value = "$pendingCount", modifier = Modifier.weight(1f))
            }

            Button(
                onClick = onCreateNewApp,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dev_new_app_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Enviar novo app")
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeveloperAppRowCard(
    app: StoreApp,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val (badgeText, badgeBg, badgeFg) = when {
        app.approvalStatus == "APROVADO" && app.published -> Triple(
            "Aprovado • No ar",
            VerifiedEmerald.copy(alpha = 0.14f),
            VerifiedEmerald
        )
        app.approvalStatus == "REJEITADO" -> Triple(
            "Rejeitado",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        else -> Triple(
            "Em análise",
            StarGold.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.onSurface
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("dev_app_card_${app.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                iconKey = app.iconKey,
                iconColorHex = app.iconColorHex,
                iconUrl = app.iconUrl,
                contentDescription = app.title,
                size = 50.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = app.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${AppCategory.fromCode(app.category).label} • v${app.version}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("dev_edit_app_${app.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Editar envio",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
