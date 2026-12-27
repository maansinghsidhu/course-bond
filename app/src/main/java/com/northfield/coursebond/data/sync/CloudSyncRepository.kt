package com.northfield.coursebond.data.sync

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.coursebond.BuildConfig
import com.northfield.coursebond.data.local.AiInspectionEntity
import com.northfield.coursebond.data.local.CustomPresetEntity
import com.northfield.coursebond.domain.ExportFormatter
import com.northfield.coursebond.domain.WallSpecification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudSyncState(
    val isFirebaseConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
    val statusMessage: String? = null,
)

class CloudSyncRepository(private val context: Context) {
    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    init {
        refreshAuthState()
    }

    fun refreshAuthState() {
        val app = FirebaseApp.getApps(context).firstOrNull()
        if (app == null) {
            _state.update {
                it.copy(
                    isFirebaseConfigured = false,
                    isSignedIn = false,
                    userEmail = null,
                    userUid = null,
                )
            }
            return
        }
        val auth = getTenantAuth(app)
        val user = auth?.currentUser
        _state.update {
            it.copy(
                isFirebaseConfigured = true,
                isSignedIn = user != null,
                userEmail = user?.email,
                userUid = user?.uid,
            )
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<Unit> =
        withContext(Dispatchers.IO) {
            val app =
                FirebaseApp.getApps(context).firstOrNull()
                    ?: return@withContext Result.failure(
                        IllegalStateException("Cloud sync unavailable in offline preview build."),
                    )
            val webClientId = resolveWebClientId()
            if (webClientId.isNullOrBlank()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Google OAuth web client ID is not configured for this build; local storage remains active.",
                    ),
                )
            }

            return@withContext runCatching {
                val googleIdOption =
                    GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .build()
                val request =
                    GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()
                val credentialManager = CredentialManager.create(activityContext)
                val result = credentialManager.getCredential(activityContext, request)
                val googleIdCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdCred.idToken, null)
                val auth =
                    getTenantAuth(app)
                        ?: throw IllegalStateException("Tenant authentication unavailable")
                auth.signInWithCredential(firebaseCred).await()
                refreshAuthState()
                _state.update { it.copy(statusMessage = "Signed in to crew cloud vault") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = err.message ?: "Sign-in canceled") }
            }
        }

    fun signOut() {
        val app = FirebaseApp.getApps(context).firstOrNull()
        if (app != null) {
            getTenantAuth(app)?.signOut()
        }
        refreshAuthState()
        _state.update { it.copy(statusMessage = "Signed out — offline local data kept") }
    }

    suspend fun syncToFirestore(
        walls: List<WallSpecification>,
        presets: List<CustomPresetEntity>,
        inspections: List<AiInspectionEntity>,
    ): Result<Int> =
        withContext(Dispatchers.IO) {
            val app =
                FirebaseApp.getApps(context).firstOrNull()
                    ?: return@withContext Result.failure(
                        IllegalStateException("Firebase not initialized in this build"),
                    )
            val auth = getTenantAuth(app)
            val uid =
                auth?.currentUser?.uid
                    ?: return@withContext Result.failure(
                        IllegalStateException("Sign in first to sync projects to cloud"),
                    )

            _state.update { it.copy(isSyncing = true, statusMessage = null) }
            return@withContext runCatching {
                val db = FirebaseFirestore.getInstance(app, BuildConfig.FIRESTORE_DATABASE_ID)
                var syncedCount = 0

                walls.forEach { wall ->
                    val payload =
                        mapOf(
                            "id" to wall.id,
                            "projectName" to wall.projectName,
                            "wallName" to wall.wallName,
                            "specJson" to ExportFormatter.encodeWallSpecJson(wall),
                            "updatedAtEpochMs" to wall.updatedAtEpochMs,
                        )
                    db.collection("users")
                        .document(uid)
                        .collection("records")
                        .document("masonry_projects")
                        .collection("items")
                        .document(wall.id)
                        .set(payload, SetOptions.merge())
                        .await()
                    syncedCount++
                }

                presets.forEach { preset ->
                    val payload =
                        mapOf(
                            "id" to preset.id,
                            "name" to preset.name,
                            "lengthIn" to preset.lengthIn,
                            "heightIn" to preset.heightIn,
                            "depthIn" to preset.depthIn,
                            "defaultMortarTypeName" to preset.defaultMortarTypeName,
                            "updatedAtEpochMs" to preset.updatedAtEpochMs,
                        )
                    db.collection("users")
                        .document(uid)
                        .collection("records")
                        .document("unit_presets")
                        .collection("items")
                        .document(preset.id)
                        .set(payload, SetOptions.merge())
                        .await()
                    syncedCount++
                }

                inspections.forEach { item ->
                    val payload =
                        mapOf(
                            "id" to item.id,
                            "wallLabel" to item.wallLabel,
                            "bondPatternDetected" to item.bondPatternDetected,
                            "unitDimensionDetected" to item.unitDimensionDetected,
                            "mortarCondition" to item.mortarCondition,
                            "recommendedMortarType" to item.recommendedMortarType,
                            "repointingBagsPer100SqFt" to item.repointingBagsPer100SqFt,
                            "structuralNotes" to item.structuralNotes,
                            "createdAtEpochMs" to item.createdAtEpochMs,
                        )
                    db.collection("users")
                        .document(uid)
                        .collection("ai_history")
                        .document(item.id)
                        .set(payload, SetOptions.merge())
                        .await()
                    syncedCount++
                }

                val now = System.currentTimeMillis()
                _state.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncedEpochMs = now,
                        statusMessage = "Synced $syncedCount masonry records to cloud",
                    )
                }
                syncedCount
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = "Sync deferred (offline or unprovisioned): ${err.message}",
                    )
                }
            }
        }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    private fun getTenantAuth(app: FirebaseApp): FirebaseAuth? {
        return runCatching {
            FirebaseAuth.getInstance(app).apply {
                if (BuildConfig.FIREBASE_TENANT_ID.isNotBlank()) {
                    setTenantId(BuildConfig.FIREBASE_TENANT_ID)
                }
            }
        }.getOrNull()
    }

    private fun resolveWebClientId(): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
