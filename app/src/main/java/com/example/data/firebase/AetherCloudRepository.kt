package com.example.data.firebase

import android.content.Context
import android.os.Build
import com.example.data.model.BrowserSettings
import com.example.data.model.HandoffTabDoc
import com.example.data.model.LocalVaultEntry
import com.example.data.model.SpaceId
import com.example.data.model.SyncProfileDoc
import com.example.data.model.SyncedBookmarkDoc
import com.example.data.model.SyncedScriptDoc
import com.example.data.model.VaultEntryDoc
import com.google.firebase.Firebase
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

/**
 * Authenticated Firestore repository for Aether cross-device sync (profile, E2EE vault,
 * Handoff tabs, bookmarks, and userscripts). Always uses the provisioned named database ID.
 */
private fun resolveDatabaseId(context: Context): String {
    val resId = context.resources.getIdentifier(
        "firestore_database_id",
        "string",
        context.packageName,
    )
    if (resId == 0) {
        throw IllegalStateException("firestore_database_id resource not found.")
    }
    return context.getString(resId)
}

class AetherCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            resolveDatabaseId(context.applicationContext),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Войдите через Google для облачной синхронизации.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }

    fun observeVault(): Flow<List<VaultEntryDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/vault"
        emitAll(
            db.collection("users").document(uid).collection("vault")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        VaultEntryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeHandoff(): Flow<List<HandoffTabDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/handoff"
        emitAll(
            db.collection("users").document(uid).collection("handoff")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        HandoffTabDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeBookmarks(): Flow<List<SyncedBookmarkDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SyncedBookmarkDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeScripts(): Flow<List<SyncedScriptDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/scripts"
        emitAll(
            db.collection("users").document(uid).collection("scripts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SyncedScriptDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun syncProfile(settings: BrowserSettings, displayName: String?): Result<Unit> {
        var path = "users/unauthenticated/profile/main"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("profile").document("main")
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                val update = mapOf(
                    "displayName" to displayName?.take(100),
                    "darkTheme" to settings.darkTheme,
                    "oneHandedMode" to settings.oneHandedMode,
                    "adBlockEnabled" to settings.adBlockEnabled,
                    "httpsOnly" to settings.httpsOnly,
                    "fingerprintShield" to settings.fingerprintShield,
                    "memorySaver" to settings.memorySaver,
                    "energySaver" to settings.energySaver,
                    "dohProvider" to settings.dohProvider.name,
                    "searchEngine" to settings.searchEngine.name,
                    "verticalTabs" to settings.verticalTabs,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.update(update).await()
            } else {
                val create = mapOf(
                    "userId" to uid,
                    "displayName" to displayName?.take(100),
                    "darkTheme" to settings.darkTheme,
                    "oneHandedMode" to settings.oneHandedMode,
                    "adBlockEnabled" to settings.adBlockEnabled,
                    "httpsOnly" to settings.httpsOnly,
                    "fingerprintShield" to settings.fingerprintShield,
                    "memorySaver" to settings.memorySaver,
                    "energySaver" to settings.energySaver,
                    "dohProvider" to settings.dohProvider.name,
                    "searchEngine" to settings.searchEngine.name,
                    "verticalTabs" to settings.verticalTabs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(create).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadProfile(): Result<SyncProfileDoc?> {
        var path = "users/unauthenticated/profile/main"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("profile").document("main")
            path = ref.path
            val snap = ref.get().await()
            Result.success(
                snap.toObject(
                    SyncProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun upsertVaultEntry(entry: LocalVaultEntry): Result<Unit> {
        var path = "users/unauthenticated/vault"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(entry.id)
            val ref = db.collection("users").document(uid).collection("vault").document(docId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "title" to entry.title.trim().take(120).ifEmpty { "Entry" },
                        "domain" to entry.domain.trim().take(200).ifEmpty { "site" },
                        "username" to entry.username.trim().take(200),
                        "ciphertext" to entry.ciphertext.take(4096),
                        "iv" to entry.iv.take(128),
                        "strengthScore" to entry.strengthScore.coerceIn(0, 100),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to entry.title.trim().take(120).ifEmpty { "Entry" },
                        "domain" to entry.domain.trim().take(200).ifEmpty { "site" },
                        "username" to entry.username.trim().take(200),
                        "ciphertext" to entry.ciphertext.take(4096),
                        "iv" to entry.iv.take(128),
                        "strengthScore" to entry.strengthScore.coerceIn(0, 100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVaultEntry(entryId: String): Result<Unit> {
        var path = "users/unauthenticated/vault/$entryId"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(entryId)
            val ref = db.collection("users").document(uid).collection("vault").document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun pushHandoffTab(title: String, url: String, spaceId: SpaceId, tvMode: Boolean): Result<Unit> {
        var path = "users/unauthenticated/handoff"
        return try {
            val uid = requireUserId()
            val safeUrl = url.trim().take(2048)
            require(safeUrl.isNotEmpty()) { "URL must not be blank" }
            val docRef = db.collection("users").document(uid).collection("handoff").document()
            path = docRef.path
            val device = (if (tvMode) "Aether TV · " else "Aether Android · ") + Build.MODEL.take(40)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(240),
                    "url" to safeUrl,
                    "deviceLabel" to device.take(80),
                    "spaceId" to spaceId.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHandoffTab(tabId: String): Result<Unit> {
        var path = "users/unauthenticated/handoff/$tabId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("handoff").document(sanitizeId(tabId))
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(id: String, title: String, url: String, spaceId: SpaceId): Result<Unit> {
        var path = "users/unauthenticated/bookmarks"
        return try {
            val uid = requireUserId()
            val safeUrl = url.trim().take(2048)
            require(safeUrl.isNotEmpty()) { "Bookmark URL must not be blank" }
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(sanitizeId(id))
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(200).ifEmpty { safeUrl.take(60) },
                "url" to safeUrl,
                "spaceId" to spaceId.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to payload["title"],
                        "url" to safeUrl,
                        "spaceId" to spaceId.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveScript(id: String, name: String, matchHost: String, code: String, enabled: Boolean): Result<Unit> {
        var path = "users/unauthenticated/scripts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("scripts").document(sanitizeId(id))
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to name.trim().take(100).ifEmpty { "Script" },
                        "matchHost" to matchHost.trim().take(200).ifEmpty { "*" },
                        "code" to code.take(8000),
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to name.trim().take(100).ifEmpty { "Script" },
                        "matchHost" to matchHost.trim().take(200).ifEmpty { "*" },
                        "code" to code.take(8000),
                        "enabled" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
