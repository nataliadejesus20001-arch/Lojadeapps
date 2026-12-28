package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Você precisa entrar com sua conta Google.")
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(STORE_OWNER_EMAIL, ignoreCase = true)
    }

    fun observeCatalog(isAdmin: Boolean): Flow<List<StoreApp>> = flow {
        val query = if (isAdmin && auth.currentUser != null) {
            db.collection("apps")
        } else {
            db.collection("apps").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.downloadsCount }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "apps")
                    }
                    throw error
                }
        )
    }

    fun observeReviews(appId: String): Flow<List<AppReview>> = flow {
        val path = "apps/$appId/reviews"
        emitAll(
            db.collection("apps").document(appId).collection("reviews")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLibrary(userId: String): Flow<List<LibraryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$userId/library"
        emitAll(
            db.collection("users").document(userId).collection("library")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LibraryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordDownloadAndInstall(app: StoreApp): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val libraryPath = "users/$uid/library/${app.id}"
        return try {
            require(app.id.isNotBlank()) { "App inválido." }
            val libRef = db.collection("users").document(uid).collection("library").document(app.id)
            val existing = libRef.get().await()
            val payload = if (existing.exists()) {
                mapOf(
                    "appTitle" to app.title.take(60),
                    "developer" to app.developer.take(60),
                    "version" to app.version.take(30),
                    "sizeMb" to app.sizeMb.coerceIn(0.1, 5000.0),
                    "iconKey" to app.iconKey.take(40).ifBlank { "apps" },
                    "iconColorHex" to app.iconColorHex,
                    "iconUrl" to app.iconUrl.take(500),
                    "downloadUrl" to app.downloadUrl.take(500),
                    "status" to "BAIXADO",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "appId" to app.id,
                    "appTitle" to app.title.take(60),
                    "developer" to app.developer.take(60),
                    "version" to app.version.take(30),
                    "sizeMb" to app.sizeMb.coerceIn(0.1, 5000.0),
                    "iconKey" to app.iconKey.take(40).ifBlank { "apps" },
                    "iconColorHex" to app.iconColorHex,
                    "iconUrl" to app.iconUrl.take(500),
                    "downloadUrl" to app.downloadUrl.take(500),
                    "status" to "BAIXADO",
                    "downloadedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            if (existing.exists()) {
                libRef.update(payload).await()
            } else {
                libRef.set(payload).await()
                // Increment catalog download count safely
                try {
                    db.collection("apps").document(app.id).update(
                        mapOf(
                            "downloadsCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, libraryPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromLibrary(appId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/library/$appId"
        return try {
            db.collection("users").document(uid).collection("library").document(appId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReview(app: StoreApp, rating: Int, comment: String): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Entre com Google para avaliar."))
        val safeRating = rating.coerceIn(1, 5).toLong()
        val safeComment = comment.trim().take(1000)
        val authorName = (user.displayName?.trim().takeIf { !it.isNullOrBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Usuário Nexo").take(60)
        val authorPhotoUrl = user.photoUrl?.toString().orEmpty().take(500)
        val reviewRef = db.collection("apps").document(app.id).collection("reviews").document(user.uid)
        val appRef = db.collection("apps").document(app.id)

        return try {
            val existing = reviewRef.get().await()
            val isNew = !existing.exists()
            val oldRating = existing.getLong("rating") ?: 0L

            if (isNew) {
                reviewRef.set(
                    mapOf(
                        "appId" to app.id,
                        "authorId" to user.uid,
                        "authorName" to authorName,
                        "authorPhotoUrl" to authorPhotoUrl,
                        "rating" to safeRating,
                        "comment" to safeComment,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                reviewRef.update(
                    mapOf(
                        "authorName" to authorName,
                        "authorPhotoUrl" to authorPhotoUrl,
                        "rating" to safeRating,
                        "comment" to safeComment,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Recompute rating average incrementally
            val currentCount = app.reviewsCount.coerceAtLeast(0L)
            val currentTotal = app.ratingAvg * currentCount
            val newCount = if (isNew) currentCount + 1L else currentCount.coerceAtLeast(1L)
            val adjustedTotal = if (isNew) {
                currentTotal + safeRating
            } else {
                (currentTotal - oldRating + safeRating).coerceAtLeast(safeRating.toDouble())
            }
            val newAvg = ((adjustedTotal / newCount.toDouble()).coerceIn(0.0, 5.0) * 10.0).roundToInt() / 10.0

            try {
                appRef.update(
                    mapOf(
                        "ratingAvg" to newAvg,
                        "reviewsCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "apps/${app.id}/reviews/${user.uid}")
            Result.failure(e)
        }
    }

    suspend fun deleteReview(app: StoreApp, review: AppReview): Result<Unit> {
        val reviewRef = db.collection("apps").document(app.id).collection("reviews").document(review.id)
        val appRef = db.collection("apps").document(app.id)
        return try {
            reviewRef.delete().await()
            val newCount = (app.reviewsCount - 1L).coerceAtLeast(0L)
            val newAvg = if (newCount == 0L) {
                0.0
            } else {
                val total = (app.ratingAvg * app.reviewsCount - review.rating).coerceAtLeast(0.0)
                ((total / newCount.toDouble()).coerceIn(0.0, 5.0) * 10.0).roundToInt() / 10.0
            }
            try {
                appRef.update(
                    mapOf(
                        "ratingAvg" to newAvg,
                        "reviewsCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "apps/${app.id}/reviews/${review.id}")
            Result.failure(e)
        }
    }

    // ---- ADMIN OPERATIONS ----

    suspend fun saveAppAsAdmin(draft: AppFormDraft): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val title = draft.title.trim()
        val developer = draft.developer.trim()
        val packageName = draft.packageName.trim()
        val shortDesc = draft.shortDescription.trim()
        val desc = draft.description.trim()
        val version = draft.version.trim()
        val minAndroid = draft.minAndroid.trim().ifBlank { "8.0+" }
        val sizeMb = draft.sizeMbText.replace(",", ".").toDoubleOrNull() ?: 0.0
        val priceText = draft.priceText.trim().ifBlank { "Grátis" }
        val tags = draft.tagsText.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(8)
        val screenshots = draft.screenshotsText.split("\n", ",")
            .map { it.trim() }
            .filter { it.startsWith("https://") || it.startsWith("http://") }
            .take(5)

        if (title.isBlank() || title.length > 60) {
            return Result.failure(IllegalArgumentException("Informe um título válido (1 a 60 caracteres)."))
        }
        if (developer.isBlank() || developer.length > 60) {
            return Result.failure(IllegalArgumentException("Informe o desenvolvedor (1 a 60 caracteres)."))
        }
        if (packageName.length < 3 || packageName.length > 100) {
            return Result.failure(IllegalArgumentException("Informe um nome de pacote válido (ex: com.loja.app)."))
        }
        if (shortDesc.isBlank() || shortDesc.length > 140) {
            return Result.failure(IllegalArgumentException("Informe um resumo curto (1 a 140 caracteres)."))
        }
        if (desc.isBlank() || desc.length > 2000) {
            return Result.failure(IllegalArgumentException("Informe a descrição completa (até 2000 caracteres)."))
        }
        if (version.isBlank() || version.length > 30) {
            return Result.failure(IllegalArgumentException("Informe uma versão válida (ex: 1.0.0)."))
        }
        if (sizeMb !in 0.1..5000.0) {
            return Result.failure(IllegalArgumentException("O tamanho deve estar entre 0,1 MB e 5000 MB."))
        }

        val isEditing = !draft.id.isNullOrBlank()
        val docId = if (isEditing) {
            draft.id!!
        } else {
            val slug = title.lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(40)
                .ifBlank { "app" }
            "$slug-${System.currentTimeMillis() % 100000}"
        }
        val docRef = db.collection("apps").document(docId)

        return try {
            val common = mapOf(
                "title" to title,
                "developer" to developer,
                "packageName" to packageName,
                "category" to AppCategory.fromCode(draft.category).code,
                "shortDescription" to shortDesc,
                "description" to desc,
                "version" to version,
                "sizeMb" to sizeMb,
                "minAndroid" to minAndroid.take(20),
                "ageRating" to AgeRating.fromCode(draft.ageRating).code,
                "downloadUrl" to draft.downloadUrl.trim().take(500),
                "iconUrl" to draft.iconUrl.trim().take(500),
                "iconColorHex" to draft.iconColorHex,
                "iconKey" to draft.iconKey.trim().ifBlank { "apps" }.take(40),
                "featured" to draft.featured,
                "editorChoice" to draft.editorChoice,
                "published" to draft.published,
                "priceText" to priceText.take(30),
                "tags" to tags,
                "screenshots" to screenshots,
                "whatsNew" to draft.whatsNew.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEditing) {
                docRef.update(common).await()
            } else {
                val createPayload = common + mapOf(
                    "downloadsCount" to 0L,
                    "ratingAvg" to 0.0,
                    "reviewsCount" to 0L,
                    "approvalStatus" to "APROVADO",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEditing) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleAppPublished(app: StoreApp): Result<Unit> {
        return try {
            db.collection("apps").document(app.id).update(
                mapOf(
                    "published" to !app.published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleAppFeatured(app: StoreApp): Result<Unit> {
        return try {
            db.collection("apps").document(app.id).update(
                mapOf(
                    "featured" to !app.featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteAppAsAdmin(appId: String): Result<Unit> {
        return try {
            db.collection("apps").document(appId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "apps/$appId")
            Result.failure(e)
        }
    }

    suspend fun seedInitialCatalog(): Result<Int> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val batch = db.batch()
            InitialCatalog.defaultApps.forEach { spec ->
                val docRef = db.collection("apps").document(spec.id)
                batch.set(
                    docRef,
                    mapOf(
                        "title" to spec.title,
                        "developer" to spec.developer,
                        "packageName" to spec.packageName,
                        "category" to spec.category,
                        "shortDescription" to spec.shortDescription,
                        "description" to spec.description,
                        "version" to spec.version,
                        "sizeMb" to spec.sizeMb,
                        "minAndroid" to spec.minAndroid,
                        "ageRating" to spec.ageRating,
                        "downloadUrl" to spec.downloadUrl,
                        "iconUrl" to "",
                        "iconColorHex" to spec.iconColorHex,
                        "iconKey" to spec.iconKey,
                        "featured" to spec.featured,
                        "editorChoice" to spec.editorChoice,
                        "published" to true,
                        "priceText" to spec.priceText,
                        "downloadsCount" to spec.downloadsCount,
                        "ratingAvg" to spec.ratingAvg,
                        "reviewsCount" to spec.reviewsCount,
                        "tags" to spec.tags,
                        "whatsNew" to spec.whatsNew,
                        "approvalStatus" to "APROVADO",
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(InitialCatalog.defaultApps.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "apps")
            Result.failure(e)
        }
    }

    // ---- DEVELOPER PORTAL & LIFETIME FEE OPERATIONS ----

    fun observeStoreSettings(): Flow<StoreSettings> =
        db.collection("settings").document("store")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(StoreSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: StoreSettings()
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(StoreSettings())
            }

    suspend fun saveStoreSettingsAsAdmin(settings: StoreSettings): Result<Unit> {
        return try {
            requireUserId()
            val feeText = settings.developerFeeText.trim()
            val title = settings.feeTitle.trim()
            val desc = settings.feeDescription.trim()
            val instructions = settings.paymentInstructions.trim()
            if (feeText.isBlank() || title.isBlank() || desc.isBlank() || instructions.isBlank()) {
                return Result.failure(IllegalArgumentException("Preencha todos os campos da taxa vitalícia."))
            }
            db.collection("settings").document("store").set(
                mapOf(
                    "developerFeeText" to feeText.take(40),
                    "feeTitle" to title.take(80),
                    "feeDescription" to desc.take(400),
                    "paymentInstructions" to instructions.take(800),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "settings/store")
            Result.failure(e)
        }
    }

    fun observeMyDeveloperAccount(userId: String): Flow<DeveloperAccount?> =
        db.collection("developer_accounts").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(DeveloperAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, "developer_accounts/$userId")
                }
                throw error
            }

    fun observeAllDeveloperAccounts(): Flow<List<DeveloperAccount>> =
        db.collection("developer_accounts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DeveloperAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, "developer_accounts")
                }
                throw error
            }

    fun observeDeveloperApps(userId: String): Flow<List<StoreApp>> =
        db.collection("apps").whereEqualTo("createdBy", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StoreApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, "apps")
                }
                throw error
            }

    suspend fun submitDeveloperRequest(
        studioName: String,
        contactEmail: String,
        paymentRef: String,
        feeText: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanStudio = studioName.trim()
        val cleanEmail = contactEmail.trim()
        val cleanRef = paymentRef.trim()
        if (cleanStudio.length < 2) {
            return Result.failure(IllegalArgumentException("Informe o nome do estúdio ou desenvolvedor."))
        }
        if (cleanEmail.length < 5 || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Informe um e-mail de contato válido."))
        }
        if (cleanRef.length < 2) {
            return Result.failure(IllegalArgumentException("Informe o código/comprovante da taxa única."))
        }
        val docRef = db.collection("developer_accounts").document(uid)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "studioName" to cleanStudio.take(80),
                        "contactEmail" to cleanEmail.take(120),
                        "paymentRef" to cleanRef.take(200),
                        "feeText" to feeText.trim().ifBlank { "R$ 99,90" }.take(40),
                        "status" to DeveloperStatus.AWAITING_APPROVAL.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studioName" to cleanStudio.take(80),
                        "contactEmail" to cleanEmail.take(120),
                        "paymentRef" to cleanRef.take(200),
                        "feeText" to feeText.trim().ifBlank { "R$ 99,90" }.take(40),
                        "status" to DeveloperStatus.AWAITING_APPROVAL.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateDeveloperStatusAsAdmin(userId: String, status: DeveloperStatus): Result<Unit> {
        return try {
            requireUserId()
            db.collection("developer_accounts").document(userId).update(
                mapOf(
                    "status" to status.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "developer_accounts/$userId")
            Result.failure(e)
        }
    }

    suspend fun submitAppAsDeveloper(draft: AppFormDraft): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val title = draft.title.trim()
        val developer = draft.developer.trim()
        val packageName = draft.packageName.trim()
        val shortDesc = draft.shortDescription.trim()
        val desc = draft.description.trim()
        val version = draft.version.trim()
        val minAndroid = draft.minAndroid.trim().ifBlank { "8.0+" }
        val sizeMb = draft.sizeMbText.replace(",", ".").toDoubleOrNull() ?: 0.0
        val priceText = draft.priceText.trim().ifBlank { "Grátis" }
        val tags = draft.tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(8)
        val screenshots = draft.screenshotsText.split("\n", ",")
            .map { it.trim() }
            .filter { it.startsWith("https://") || it.startsWith("http://") }
            .take(5)

        if (title.isBlank() || title.length > 60) {
            return Result.failure(IllegalArgumentException("Informe um título válido (1 a 60 caracteres)."))
        }
        if (developer.isBlank() || developer.length > 60) {
            return Result.failure(IllegalArgumentException("Informe o desenvolvedor (1 a 60 caracteres)."))
        }
        if (packageName.length < 3 || packageName.length > 100) {
            return Result.failure(IllegalArgumentException("Informe um pacote Android válido."))
        }
        if (shortDesc.isBlank() || shortDesc.length > 140) {
            return Result.failure(IllegalArgumentException("Informe um resumo curto (1 a 140 caracteres)."))
        }
        if (desc.isBlank() || desc.length > 2000) {
            return Result.failure(IllegalArgumentException("Informe a descrição completa."))
        }
        if (version.isBlank() || version.length > 30) {
            return Result.failure(IllegalArgumentException("Informe uma versão válida."))
        }
        if (sizeMb !in 0.1..5000.0) {
            return Result.failure(IllegalArgumentException("O tamanho deve estar entre 0,1 MB e 5000 MB."))
        }

        val isEditing = !draft.id.isNullOrBlank()
        val docId = if (isEditing) {
            draft.id!!
        } else {
            val slug = title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(36).ifBlank { "devapp" }
            "$slug-${System.currentTimeMillis() % 100000}"
        }
        val docRef = db.collection("apps").document(docId)

        return try {
            if (isEditing) {
                docRef.update(
                    mapOf(
                        "title" to title,
                        "developer" to developer,
                        "packageName" to packageName,
                        "category" to AppCategory.fromCode(draft.category).code,
                        "shortDescription" to shortDesc,
                        "description" to desc,
                        "version" to version,
                        "sizeMb" to sizeMb,
                        "minAndroid" to minAndroid.take(20),
                        "ageRating" to AgeRating.fromCode(draft.ageRating).code,
                        "downloadUrl" to draft.downloadUrl.trim().take(500),
                        "iconUrl" to draft.iconUrl.trim().take(500),
                        "iconColorHex" to draft.iconColorHex,
                        "iconKey" to draft.iconKey.trim().ifBlank { "apps" }.take(40),
                        "published" to false,
                        "approvalStatus" to "PENDENTE",
                        "priceText" to priceText.take(30),
                        "tags" to tags,
                        "screenshots" to screenshots,
                        "whatsNew" to draft.whatsNew.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "title" to title,
                        "developer" to developer,
                        "packageName" to packageName,
                        "category" to AppCategory.fromCode(draft.category).code,
                        "shortDescription" to shortDesc,
                        "description" to desc,
                        "version" to version,
                        "sizeMb" to sizeMb,
                        "minAndroid" to minAndroid.take(20),
                        "ageRating" to AgeRating.fromCode(draft.ageRating).code,
                        "downloadUrl" to draft.downloadUrl.trim().take(500),
                        "iconUrl" to draft.iconUrl.trim().take(500),
                        "iconColorHex" to draft.iconColorHex,
                        "iconKey" to draft.iconKey.trim().ifBlank { "apps" }.take(40),
                        "featured" to false,
                        "editorChoice" to false,
                        "published" to false,
                        "approvalStatus" to "PENDENTE",
                        "priceText" to priceText.take(30),
                        "downloadsCount" to 0L,
                        "ratingAvg" to 0.0,
                        "reviewsCount" to 0L,
                        "tags" to tags,
                        "screenshots" to screenshots,
                        "whatsNew" to draft.whatsNew.trim().take(500),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEditing) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun approveAppAsAdmin(app: StoreApp): Result<Unit> {
        return try {
            requireUserId()
            db.collection("apps").document(app.id).update(
                mapOf(
                    "published" to true,
                    "approvalStatus" to "APROVADO",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
            Result.failure(e)
        }
    }

    suspend fun rejectAppAsAdmin(app: StoreApp): Result<Unit> {
        return try {
            requireUserId()
            db.collection("apps").document(app.id).update(
                mapOf(
                    "published" to false,
                    "approvalStatus" to "REJEITADO",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
            Result.failure(e)
        }
    }

    suspend fun clearGitHubPlaceholderUrlsAsAdmin(appIds: List<String>): Result<Int> {
        return try {
            requireUserId()
            if (appIds.isEmpty()) return Result.success(0)
            val batch = db.batch()
            appIds.forEach { appId ->
                val ref = db.collection("apps").document(appId)
                batch.update(
                    ref,
                    mapOf(
                        "downloadUrl" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(appIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps")
            Result.failure(e)
        }
    }

    // ---- WISHLIST & REPORTS ----

    fun observeWishlist(userId: String): Flow<List<WishlistEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        emitAll(
            db.collection("users").document(userId).collection("wishlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WishlistEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.addedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun setWishlistState(app: StoreApp, saved: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = db.collection("users").document(uid).collection("wishlist").document(app.id)
        return try {
            if (saved) {
                ref.set(
                    mapOf(
                        "appId" to app.id,
                        "appTitle" to app.title.take(60),
                        "developer" to app.developer.take(60),
                        "category" to AppCategory.fromCode(app.category).code,
                        "iconKey" to app.iconKey.take(40).ifBlank { "apps" },
                        "iconColorHex" to app.iconColorHex,
                        "iconUrl" to app.iconUrl.take(500),
                        "priceText" to app.priceText.take(30).ifBlank { "Grátis" },
                        "addedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (saved) OperationType.WRITE else OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun submitAppReport(app: StoreApp, reason: String, details: String): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Entre com sua conta Google para enviar denúncia."))
        val cleanReason = reason.trim().take(80)
        if (cleanReason.length < 2) {
            return Result.failure(IllegalArgumentException("Escolha um motivo para a sinalização."))
        }
        val reportId = "rep-${System.currentTimeMillis()}-${user.uid.take(6)}"
        val ref = db.collection("reports").document(reportId)
        return try {
            ref.set(
                mapOf(
                    "appId" to app.id,
                    "appTitle" to app.title.take(60),
                    "reporterId" to user.uid,
                    "reporterEmail" to user.email.orEmpty().take(120),
                    "reason" to cleanReason,
                    "details" to details.trim().take(600),
                    "status" to "ABERTA",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeReports(): Flow<List<AppReport>> =
        db.collection("reports")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AppReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    suspend fun resolveReportAsAdmin(reportId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update("status", "RESOLVIDA").await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun deleteReportAsAdmin(reportId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "reports/$reportId")
            Result.failure(e)
        }
    }
}
