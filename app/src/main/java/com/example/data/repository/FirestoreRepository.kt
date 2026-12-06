package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ApiSyncLog
import com.example.data.model.ConnectivityMode
import com.example.data.model.HttpMethod
import com.example.data.model.PromptBlueprint
import com.example.data.model.PromptBuilderConfig
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Sesi akun berubah; operasi lintas pengguna dibatalkan.")
        }
        return uid
    }

    fun observeBlueprints(userId: String): Flow<List<PromptBlueprint>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/blueprints"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("blueprints")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PromptBlueprint::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    fun observeApiLogs(userId: String): Flow<List<ApiSyncLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/apiLogs"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("apiLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ApiSyncLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    suspend fun saveBlueprint(
        userId: String,
        config: PromptBuilderConfig,
        generatedPrompt: String,
        restApiSpec: String?
    ): Result<String> {
        var docPath = "users/$userId/blueprints"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = config.projectTitle.trim().ifBlank { "Prompt Blueprint" }.take(120)
            val safePrompt = generatedPrompt.trim().take(24000)
            require(safePrompt.isNotBlank()) { "Prompt tidak boleh kosong saat disimpan." }

            val safeDatabase = config.databaseOption.trim().ifBlank { "Firebase Firestore" }.take(80)
            val safeProtocol = config.communicationProtocol.trim().ifBlank { "REST API JSON" }.take(80)
            val safeFirebaseFeatures = config.firebaseFeatures
                .map { it.trim().take(100) }
                .filter { it.isNotEmpty() }
                .take(10)
            val safeAutomationTags = config.automationTags
                .map { it.trim().take(100) }
                .filter { it.isNotEmpty() }
                .take(10)
            val safeRestSpec = restApiSpec?.trim()?.takeIf { it.isNotEmpty() }?.take(12000)

            val docRef = db.collection("users")
                .document(uid)
                .collection("blueprints")
                .document()
            docPath = docRef.path

            val rawPayload: Map<String, Any?> = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "platform" to config.platform.name,
                "aiEngine" to config.aiEngine.name,
                "databaseOption" to safeDatabase,
                "connectivityMode" to config.connectivityMode.name,
                "communicationProtocol" to safeProtocol,
                "firebaseFeatures" to safeFirebaseFeatures,
                "automationTags" to safeAutomationTags,
                "promptLanguage" to config.promptLanguage.name,
                "generatedPrompt" to safePrompt,
                "restApiSpec" to safeRestSpec,
                "starred" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanPayload = rawPayload.filterValues { it != null }
            docRef.set(cleanPayload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleStar(userId: String, blueprintId: String, starred: Boolean): Result<Unit> {
        var docPath = "users/$userId/blueprints/$blueprintId"
        return try {
            val uid = requireUserId(userId)
            require(blueprintId.isNotBlank()) { "ID Blueprint tidak boleh kosong." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("blueprints")
                .document(blueprintId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "starred" to starred,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBlueprintTitle(
        userId: String,
        blueprintId: String,
        newTitle: String,
        updatedPrompt: String? = null
    ): Result<Unit> {
        var docPath = "users/$userId/blueprints/$blueprintId"
        return try {
            val uid = requireUserId(userId)
            require(blueprintId.isNotBlank()) { "ID Blueprint tidak boleh kosong." }
            val safeTitle = newTitle.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Judul blueprint tidak boleh kosong." }

            val docRef = db.collection("users")
                .document(uid)
                .collection("blueprints")
                .document(blueprintId)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any>(
                "title" to safeTitle,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!updatedPrompt.isNullOrBlank()) {
                updates["generatedPrompt"] = updatedPrompt.trim().take(24000)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBlueprint(userId: String, blueprintId: String): Result<Unit> {
        var docPath = "users/$userId/blueprints/$blueprintId"
        return try {
            val uid = requireUserId(userId)
            require(blueprintId.isNotBlank()) { "ID Blueprint tidak boleh kosong." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("blueprints")
                .document(blueprintId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveApiLog(
        userId: String,
        method: HttpMethod,
        endpointUrl: String,
        statusCode: Int,
        latencyMs: Long,
        responsePreview: String,
        succeeded: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/apiLogs"
        return try {
            val uid = requireUserId(userId)
            val safeUrl = endpointUrl.trim().take(500)
            require(safeUrl.isNotEmpty()) { "Endpoint URL tidak boleh kosong." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("apiLogs")
                .document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "method" to method.name,
                "endpointUrl" to safeUrl,
                "statusCode" to statusCode.coerceIn(0, 599).toLong(),
                "latencyMs" to latencyMs.coerceIn(0L, 120000L),
                "responsePreview" to responsePreview.take(4000),
                "succeeded" to succeeded,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteApiLog(userId: String, logId: String): Result<Unit> {
        var docPath = "users/$userId/apiLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(logId.isNotBlank()) { "ID Log tidak boleh kosong." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("apiLogs")
                .document(logId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyConnectivityMode(mode: ConnectivityMode): Result<Unit> {
        return try {
            when (mode) {
                ConnectivityMode.OFFLINE_FIRST -> db.disableNetwork().await()
                ConnectivityMode.HYBRID_SYNC, ConnectivityMode.ONLINE_ONLY -> db.enableNetwork().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
