package com.elite.sch.app.account

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface AccountRepository {
    val authState: StateFlow<AuthState>
    suspend fun signIn(login: String, password: String)
    suspend fun signInWithGoogle(idToken: String)
    suspend fun signOut(preserveLocalData: Boolean = true)
    suspend fun updateUf(uf: String)
    suspend fun updateDisplayName(name: String)
    suspend fun requestDeletion(uid: String)
}

class FirebaseAccountRepository(private val store: AccountStore, private val application: android.content.Context) : AccountRepository {
    private val firebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val mutableState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val authState: StateFlow<AuthState> = mutableState.asStateFlow()

    suspend fun restore() {
        runCatching { com.elite.sch.app.data.competition.CompetitionSync.pruneArchivedSessions(application) }
            .onFailure { android.util.Log.w("AccountRepository", "Falha ao limpar arquivos antigos de competição", it) }
        val user = firebaseAuth.currentUser
        if (user == null) {
            store.save(null)
            mutableState.value = AuthState.SignedOut
            return
        }
        mutableState.value = AuthState.SigningIn
        runCatching {
            AccountLocalData.claimLegacy(application, user.uid)
            AccountLocalData.switchTo(application, user.uid)
            kotlinx.coroutines.withTimeout(4_000L) { persistFirebaseUser(user) }
        }
            .onSuccess { account ->
                store.save(account)
                mutableState.value = AuthState.SignedIn(account)
            }
            .onFailure { error ->
                mutableState.value = AuthState.Error("Sessão Firebase ativa, mas falhou a sincronização do perfil: ${error.message}")
            }
    }

    override suspend fun signIn(login: String, password: String) {
        firebaseAuth.currentUser?.uid?.let { AccountLocalData.claimLegacy(application, it) }
        mutableState.value = AuthState.SigningIn
        try {
            checkNoActiveRun()
            val result = firebaseAuth.signInWithEmailAndPassword(login.trim(), password).awaitResult()
            val user = result.user ?: error("O Firebase não retornou o usuário.")
            AccountLocalData.claimLegacy(application, user.uid)
            AccountLocalData.switchTo(application, user.uid)
            val account = persistFirebaseUser(user)
            store.save(account)
            mutableState.value = AuthState.SignedIn(account)
        } catch (error: Exception) {
            mutableState.value = AuthState.Error(error.message ?: "Login ou senha incorretos.")
        }
    }

    override suspend fun signInWithGoogle(idToken: String) {
        firebaseAuth.currentUser?.uid?.let { AccountLocalData.claimLegacy(application, it) }
        mutableState.value = AuthState.SigningIn
        try {
            checkNoActiveRun()
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).awaitResult()
            val user = result.user ?: error("O Firebase não retornou o usuário Google.")
            AccountLocalData.claimLegacy(application, user.uid)
            AccountLocalData.switchTo(application, user.uid)
            val account = persistFirebaseUser(user)
            store.save(account)
            mutableState.value = AuthState.SignedIn(account)
        } catch (error: Exception) {
            mutableState.value = AuthState.Error(error.message ?: "Não foi possível entrar com Google.")
        }
    }

    private fun checkNoActiveRun() {
        val run = com.elite.sch.app.service.RunTrackingService.runState.value
        check(!run.isRunning && !run.isPaused) { "Finalize a corrida antes de trocar de conta." }
    }

    override suspend fun signOut(preserveLocalData: Boolean) {
        val uid = firebaseAuth.currentUser?.uid ?: (mutableState.value as? AuthState.SignedIn)?.account?.uid
        mutableState.value = AuthState.SigningIn
        try {
            uid?.let {
                AccountLocalData.claimLegacy(application, it)
                if (preserveLocalData) AccountLocalData.switchTo(application, null)
                com.elite.sch.app.data.competition.CompetitionSync.clearArchivedSessions(application, it)
                com.elite.sch.app.data.competition.CompetitionSync.clearRejectedSession(application, it)
            }
            firebaseAuth.signOut()
            store.save(null)
            mutableState.value = AuthState.SignedOut
        } catch (error: Exception) {
            mutableState.value = AuthState.Error("Não foi possível concluir a saída. Seus dados foram preservados; entre novamente para tentar.")
            throw error
        }
    }

    override suspend fun requestDeletion(uid: String) {
        check(firebaseAuth.currentUser?.uid == uid) { "A conta mudou. Abra a confirmação novamente." }
        val ref = firestore.collection("accountDeletions").document(uid)
        // Transações exigem rede: o pedido não fica enfileirado offline após uma mensagem de falha.
        firestore.runTransaction { tx ->
            check(firebaseAuth.currentUser?.uid == uid) { "A conta mudou. Abra a confirmação novamente." }
            val existing = tx.get(ref)
            if (!existing.exists()) tx.set(ref, mapOf("status" to "pending", "confirmed" to true,
                "requestedAt" to FieldValue.serverTimestamp()))
            else check(existing.getString("status") in listOf("pending", "completed")) { "Pedido inválido." }
        }.awaitResult()
    }
    override suspend fun updateUf(uf: String) {
        if (uf !in BRAZIL_UFS) return
        val current = (mutableState.value as? AuthState.SignedIn)?.account ?: return
        if (current.uf != uf) {
            val sync = com.elite.sch.app.data.competition.CompetitionSync
            check(!sync.belongsTo(current.uid) || sync.activeMission() == null || sync.hasConfirmedFinish()) {
                "Conclua ou abandone sua prova antes de mudar o estado."
            }
            val room = com.elite.sch.app.data.competition.RoomPresencePrefs.load(sync.context)
            check(room?.uid != current.uid) { "Saia da sala da competição antes de mudar o estado." }
        }
        val updated = current.copy(uf = uf)
        val firebaseUser = firebaseAuth.currentUser
        if (firebaseUser != null && firebaseUser.uid == current.uid) {
            firestore.collection("users").document(current.uid)
                .update("state", uf)
                .awaitResult()
        }
        store.save(updated)
        mutableState.value = AuthState.SignedIn(updated)
    }

    override suspend fun updateDisplayName(name: String) {
        val normalized = name.trim()
        require(normalized.isNotEmpty() && normalized.length <= 80) { "Informe um nome de até 80 caracteres." }
        val current = (mutableState.value as? AuthState.SignedIn)?.account ?: error("Entre na sua conta ELITE.")
        val user = firebaseAuth.currentUser?.takeIf { it.uid == current.uid } ?: error("A conta ELITE foi alterada.")
        user.updateProfile(com.google.firebase.auth.UserProfileChangeRequest.Builder().setDisplayName(normalized).build()).awaitResult()
        firestore.collection("users").document(current.uid).update("name", normalized).awaitResult()
        val updated = current.copy(displayName = normalized)
        store.save(updated)
        mutableState.value = AuthState.SignedIn(updated)
    }

    private suspend fun persistFirebaseUser(user: FirebaseUser): UserAccount {
        val ref = firestore.collection("users").document(user.uid)
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Atleta Elite"
        val email = user.email ?: ""
        val season = firestore.collection("config").document("season").get().awaitResult()
        val activeSeasonId = season.getString("id") ?: season.getLong("year")?.toString()
            ?: error("A temporada ativa não está configurada no Firebase.")
        val existing = ref.get().awaitResult()
        val storedUf = existing.getString("state")
        if (existing.exists()) {
            if (existing.getString("seasonId") == null) {
                ref.update("seasonId", activeSeasonId).awaitResult()
            }
            ref.update(
                mapOf(
                    "name" to displayName,
                    "avatarSeed" to user.uid.take(12)
                )
            ).awaitResult()
        } else {
            ref.set(
                mapOf(
                    "name" to displayName,
                    "state" to "",
                    "avatarSeed" to user.uid.take(12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "isPremium" to false,
                    "elo" to 0,
                    "elo25" to 0,
                    "elo5" to 0,
                    "elo10" to 0,
                    "seasonId" to activeSeasonId
                ),
                SetOptions.merge()
            ).awaitResult()
        }
        return UserAccount(user.uid, displayName, email, user.photoUrl?.toString(), storedUf)
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> continuation.resume(result) }
    addOnFailureListener { error -> continuation.resumeWithException(error) }
    addOnCanceledListener { continuation.cancel() }
}
