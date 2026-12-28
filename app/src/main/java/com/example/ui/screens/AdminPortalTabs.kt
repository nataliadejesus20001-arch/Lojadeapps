package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.data.AppReport
import com.example.data.DeveloperAccount
import com.example.data.DeveloperStatus
import com.example.data.StoreApp
import com.example.data.StoreSettings
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.StarGold
import com.example.ui.theme.VerifiedEmerald

@Composable
fun AdminPendingAppCard(
    app: StoreApp,
    isMutating: Boolean,
    onOpenDetail: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, StarGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("admin_pending_app_${app.id}")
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
                    Text(
                        text = app.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${app.developer} • ${AppCategory.fromCode(app.category).label} • v${app.version}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StarGold.copy(alpha = 0.18f),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = if (app.approvalStatus == "REJEITADO") "Rejeitado" else "Pendente de revisão",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (app.shortDescription.isNotBlank()) {
                Text(
                    text = app.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApprove,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_approve_app_${app.id}")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aprovar e publicar")
                }
                OutlinedButton(
                    onClick = onReject,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_reject_app_${app.id}")
                ) {
                    Text("Rejeitar")
                }
            }
        }
    }
}

@Composable
fun AdminDeveloperAccountCard(
    account: DeveloperAccount,
    isMutating: Boolean,
    onUpdateStatus: (DeveloperStatus) -> Unit
) {
    val status = DeveloperStatus.fromCode(account.status)
    val (bg, fg) = when (status) {
        DeveloperStatus.ACTIVE -> VerifiedEmerald.copy(alpha = 0.14f) to VerifiedEmerald
        DeveloperStatus.SUSPENDED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        DeveloperStatus.AWAITING_APPROVAL -> StarGold.copy(alpha = 0.18f) to MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_dev_account_${account.userId}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.studioName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = account.contactEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Text(
                text = "Taxa: ${account.feeText} • Comprovante: ${account.paymentRef}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status != DeveloperStatus.ACTIVE) {
                    Button(
                        onClick = { onUpdateStatus(DeveloperStatus.ACTIVE) },
                        enabled = !isMutating,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_activate_dev_${account.userId}")
                    ) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ativar Vitalício")
                    }
                }
                if (status != DeveloperStatus.SUSPENDED) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(DeveloperStatus.SUSPENDED) },
                        enabled = !isMutating,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(if (status == DeveloperStatus.ACTIVE) 1f else 0.7f)
                            .testTag("admin_suspend_dev_${account.userId}")
                    ) {
                        Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Suspender")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminStoreSettingsCard(
    currentSettings: StoreSettings,
    isMutating: Boolean,
    onSave: (StoreSettings) -> Unit
) {
    var feeText by remember(currentSettings.developerFeeText) { mutableStateOf(currentSettings.developerFeeText) }
    var feeTitle by remember(currentSettings.feeTitle) { mutableStateOf(currentSettings.feeTitle) }
    var feeDescription by remember(currentSettings.feeDescription) { mutableStateOf(currentSettings.feeDescription) }
    var paymentInstructions by remember(currentSettings.paymentInstructions) {
        mutableStateOf(currentSettings.paymentInstructions)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Taxa Única Vitalícia e Pix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Exibido publicamente na aba Publicar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = feeText,
                onValueChange = { if (it.length <= 40) feeText = it },
                label = { Text("Valor da taxa única *") },
                placeholder = { Text("R$ 99,90") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_fee_value_input")
            )
            OutlinedTextField(
                value = feeTitle,
                onValueChange = { if (it.length <= 80) feeTitle = it },
                label = { Text("Título da licença *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_fee_title_input")
            )
            OutlinedTextField(
                value = feeDescription,
                onValueChange = { if (it.length <= 400) feeDescription = it },
                label = { Text("Descrição dos benefícios *") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_fee_desc_input")
            )
            OutlinedTextField(
                value = paymentInstructions,
                onValueChange = { if (it.length <= 800) paymentInstructions = it },
                label = { Text("Chave Pix / instruções de pagamento *") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_payment_instructions_input")
            )

            Button(
                onClick = {
                    onSave(
                        currentSettings.copy(
                            developerFeeText = feeText,
                            feeTitle = feeTitle,
                            feeDescription = feeDescription,
                            paymentInstructions = paymentInstructions
                        )
                    )
                },
                enabled = !isMutating,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_settings_button")
            ) {
                if (isMutating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text("Salvar taxa e instruções")
            }
        }
    }
}

@Composable
fun AdminReportCard(
    report: AppReport,
    isMutating: Boolean,
    onResolve: () -> Unit,
    onDelete: () -> Unit
) {
    val isResolved = report.status == "RESOLVIDA"
    val (bg, fg) = if (isResolved) {
        VerifiedEmerald.copy(alpha = 0.14f) to VerifiedEmerald
    } else {
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (isResolved) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_report_${report.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = if (isResolved) VerifiedEmerald else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = report.appTitle.ifBlank { report.appId },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                    Text(
                        text = if (isResolved) "Resolvida" else "Aberta",
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Motivo: ${report.reason}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (report.details.isNotBlank()) {
                Text(
                    text = report.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (report.reporterEmail.isNotBlank()) {
                Text(
                    text = "Enviada por: ${report.reporterEmail}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isResolved) {
                    Button(
                        onClick = onResolve,
                        enabled = !isMutating,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_resolve_report_${report.id}")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Marcar resolvida")
                    }
                }
                OutlinedButton(
                    onClick = onDelete,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(if (isResolved) 1f else 0.7f)
                        .testTag("admin_delete_report_${report.id}")
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excluir")
                }
            }
        }
    }
}

@Composable
fun EmptyApprovalsSectionHint(title: String, subtitle: String) {
    EmptyStateView(title = title, subtitle = subtitle)
}
