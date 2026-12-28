package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val STORE_OWNER_EMAIL = "nataliadejesus20001@gmail.com"

enum class AppCategory(val code: String, val label: String) {
    JOGOS("JOGOS", "Jogos"),
    PRODUTIVIDADE("PRODUTIVIDADE", "Produtividade"),
    SOCIAL("SOCIAL", "Social"),
    FERRAMENTAS("FERRAMENTAS", "Ferramentas"),
    ENTRETENIMENTO("ENTRETENIMENTO", "Entretenimento"),
    FINANCAS("FINANCAS", "Finanças"),
    EDUCACAO("EDUCACAO", "Educação"),
    SAUDE("SAUDE", "Saúde"),
    COMPRAS("COMPRAS", "Compras"),
    MIDIA("MIDIA", "Mídia");

    companion object {
        fun fromCode(raw: String): AppCategory =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: FERRAMENTAS
    }
}

enum class AgeRating(val code: String, val description: String) {
    LIVRE("L", "Livre para todos"),
    TEN("10+", "Maiores de 10"),
    TWELVE("12+", "Maiores de 12"),
    FOURTEEN("14+", "Maiores de 14"),
    SIXTEEN("16+", "Maiores de 16"),
    EIGHTEEN("18+", "Maiores de 18");

    companion object {
        fun fromCode(raw: String): AgeRating =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: LIVRE
    }
}

@Keep
@IgnoreExtraProperties
data class StoreApp(
    @DocumentId val id: String = "",
    val title: String = "",
    val developer: String = "",
    val packageName: String = "",
    val category: String = AppCategory.FERRAMENTAS.code,
    val shortDescription: String = "",
    val description: String = "",
    val version: String = "1.0.0",
    val sizeMb: Double = 24.0,
    val minAndroid: String = "8.0+",
    val ageRating: String = AgeRating.LIVRE.code,
    val downloadUrl: String = "",
    val iconUrl: String = "",
    val iconColorHex: Long = 0xFF006B58L,
    val iconKey: String = "apps",
    val featured: Boolean = false,
    val editorChoice: Boolean = false,
    val published: Boolean = true,
    val priceText: String = "Grátis",
    val downloadsCount: Long = 0L,
    val ratingAvg: Double = 0.0,
    val reviewsCount: Long = 0L,
    val tags: List<String> = emptyList(),
    val screenshots: List<String> = emptyList(),
    val whatsNew: String = "",
    val approvalStatus: String = "APROVADO",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class DeveloperStatus(val code: String, val label: String) {
    AWAITING_APPROVAL("AGUARDANDO_APROVACAO", "Em análise"),
    ACTIVE("ATIVO", "Ativo (Vitalício)"),
    SUSPENDED("SUSPENSO", "Suspenso");

    companion object {
        fun fromCode(raw: String): DeveloperStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: AWAITING_APPROVAL
    }
}

@Keep
@IgnoreExtraProperties
data class DeveloperAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studioName: String = "",
    val contactEmail: String = "",
    val paymentRef: String = "",
    val feeText: String = "R$ 99,90",
    val status: String = DeveloperStatus.AWAITING_APPROVAL.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "store",
    val developerFeeText: String = "R$ 99,90",
    val feeTitle: String = "Conta de Desenvolvedor Vitalícia",
    val feeDescription: String = "Pague uma única vez para publicar e atualizar seus aplicativos na Nexo Store sem mensalidades.",
    val paymentInstructions: String = "Envie o valor da taxa única via Pix para a chave definida pelo administrador e informe o código da transação abaixo para liberação imediata.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReview(
    @DocumentId val id: String = "",
    val appId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appTitle: String = "",
    val developer: String = "",
    val version: String = "1.0.0",
    val sizeMb: Double = 24.0,
    val iconKey: String = "apps",
    val iconColorHex: Long = 0xFF01875FL,
    val iconUrl: String = "",
    val downloadUrl: String = "",
    val status: String = "BAIXADO",
    @ServerTimestamp val downloadedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WishlistEntry(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appTitle: String = "",
    val developer: String = "",
    val category: String = AppCategory.FERRAMENTAS.code,
    val iconKey: String = "apps",
    val iconColorHex: Long = 0xFF01875FL,
    val iconUrl: String = "",
    val priceText: String = "Grátis",
    @ServerTimestamp val addedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReport(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appTitle: String = "",
    val reporterId: String = "",
    val reporterEmail: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "ABERTA",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AppFormDraft(
    val id: String? = null,
    val title: String = "",
    val developer: String = "",
    val packageName: String = "",
    val category: String = AppCategory.PRODUTIVIDADE.code,
    val shortDescription: String = "",
    val description: String = "",
    val version: String = "1.0.0",
    val sizeMbText: String = "28.5",
    val minAndroid: String = "8.0+",
    val ageRating: String = AgeRating.LIVRE.code,
    val downloadUrl: String = "",
    val iconUrl: String = "",
    val iconColorHex: Long = 0xFF006B58L,
    val iconKey: String = "apps",
    val featured: Boolean = false,
    val editorChoice: Boolean = false,
    val published: Boolean = true,
    val priceText: String = "Grátis",
    val tagsText: String = "",
    val screenshotsText: String = "",
    val whatsNew: String = "Lançamento inicial na Nexo Store."
)

fun formatDownloadsCount(count: Long): String {
    return when {
        count >= 1_000_000L -> {
            val m = count / 1_000_000.0
            if (m >= 10) "${m.toInt()} mi+" else String.format("%.1f mi+", m).replace(".", ",")
        }
        count >= 1_000L -> {
            val k = count / 1_000L
            "$k mil+"
        }
        else -> "$count+"
    }
}

fun formatSizeMb(sizeMb: Double): String {
    return if (sizeMb >= 1000.0) {
        String.format("%.1f GB", sizeMb / 1024.0).replace(".", ",")
    } else if (sizeMb % 1.0 == 0.0) {
        "${sizeMb.toInt()} MB"
    } else {
        String.format("%.1f MB", sizeMb).replace(".", ",")
    }
}

fun formatRating(rating: Double): String {
    return if (rating <= 0.0) "Novo" else String.format("%.1f", rating).replace(".", ",")
}
