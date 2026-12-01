package com.elite.sch.app.ui.competition

/** Motivos pelos quais o usuário não consegue entrar numa sala. Fonte única: textos em strings.xml (join_block_*). */
enum class JoinBlockScope { Global, Room, Race }
enum class JoinBlockTone { Go, Wait, Closed, Denied }
enum class JoinBlockAction { GO_SIGN_IN, GO_PICK_STATE, GO_ROOMS_OWN_STATE, GO_NEXT_ROOMS, GO_RUN, GO_MY_ROOM, GO_MY_RACE, REFRESH, RETRY, DISMISS }

enum class JoinBlockReason(val scope: JoinBlockScope, val tone: JoinBlockTone, val primary: JoinBlockAction, val secondary: JoinBlockAction?) {
    NOT_SIGNED_IN(JoinBlockScope.Global, JoinBlockTone.Go, JoinBlockAction.GO_SIGN_IN, JoinBlockAction.DISMISS),
    STATE_MISSING(JoinBlockScope.Global, JoinBlockTone.Go, JoinBlockAction.GO_PICK_STATE, JoinBlockAction.DISMISS),
    OTHER_STATE(JoinBlockScope.Room, JoinBlockTone.Closed, JoinBlockAction.GO_ROOMS_OWN_STATE, JoinBlockAction.DISMISS),
    WITHDRAWN(JoinBlockScope.Room, JoinBlockTone.Denied, JoinBlockAction.GO_NEXT_ROOMS, JoinBlockAction.DISMISS),
    LATE_WINDOW(JoinBlockScope.Room, JoinBlockTone.Closed, JoinBlockAction.GO_NEXT_ROOMS, JoinBlockAction.DISMISS),
    EMPTY_ROOM_EXPIRED(JoinBlockScope.Room, JoinBlockTone.Closed, JoinBlockAction.GO_NEXT_ROOMS, JoinBlockAction.DISMISS),
    RUN_IN_PROGRESS(JoinBlockScope.Global, JoinBlockTone.Wait, JoinBlockAction.GO_RUN, JoinBlockAction.DISMISS),
    IN_OTHER_ROOM(JoinBlockScope.Global, JoinBlockTone.Wait, JoinBlockAction.GO_MY_ROOM, JoinBlockAction.DISMISS),
    OTHER_RACE_OPEN(JoinBlockScope.Global, JoinBlockTone.Wait, JoinBlockAction.GO_MY_RACE, JoinBlockAction.DISMISS),
    OTHER_DEVICE(JoinBlockScope.Race, JoinBlockTone.Wait, JoinBlockAction.DISMISS, null),
    ROOM_FULL(JoinBlockScope.Room, JoinBlockTone.Closed, JoinBlockAction.GO_NEXT_ROOMS, JoinBlockAction.DISMISS),
    MISSION_INVALID(JoinBlockScope.Room, JoinBlockTone.Wait, JoinBlockAction.REFRESH, JoinBlockAction.DISMISS),
    OFFLINE(JoinBlockScope.Global, JoinBlockTone.Wait, JoinBlockAction.RETRY, JoinBlockAction.DISMISS),
    PERMISSION_DENIED(JoinBlockScope.Global, JoinBlockTone.Wait, JoinBlockAction.RETRY, JoinBlockAction.DISMISS);
}

/** Dados dinâmicos usados nos "fatos" do card. Tudo já formatado (hora no fuso da sala). */
data class JoinBlockArgs(
    val roomLabel: String? = null,        // "2,5 km das 08:00"
    val startLabel: String? = null,       // "08:00"
    val windowEndLabel: String? = null,   // "08:05"
    val nowLabel: String? = null,         // "08:07"
    val withdrawnLabel: String? = null,   // "08:19"
    val roomState: String? = null,        // "Mato Grosso (MT)"
    val userState: String? = null,        // "Mato Grosso do Sul (MS)"
    val activeRunLabel: String? = null,   // "Corrida livre, 1,8 km"
    val ownRoomLabel: String? = null,     // "5 km das 07:30"
    val ownRoomStartsIn: String? = null,  // "em 12 min"
    val errorCode: String? = null         // "JOIN_DENIED" ou código do Firestore
)

/** Lançada no lugar de error("...")/check(...) em joinMission. A mensagem NUNCA vai para a tela. */
class JoinBlockedException(val reason: JoinBlockReason, val args: JoinBlockArgs = JoinBlockArgs()) : IllegalStateException(reason.name)

/** Estado de UI: substitui o uso de onlineSyncError para falhas de entrada. Salvar só reason.name em rememberSaveable. */
data class JoinBlock(val reason: JoinBlockReason, val args: JoinBlockArgs = JoinBlockArgs())

fun Throwable.toJoinBlock(): JoinBlock = generateSequence(this) { it.cause?.takeIf { cause -> cause !== it } }
    .take(10).filterIsInstance<JoinBlockedException>().firstOrNull()?.let { JoinBlock(it.reason, it.args) }
    ?: when (this) {
    is JoinBlockedException -> JoinBlock(reason, args)
    is com.google.firebase.firestore.FirebaseFirestoreException -> when (code) {
        com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE,
        com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> JoinBlock(JoinBlockReason.OFFLINE)
        com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAUTHENTICATED -> JoinBlock(JoinBlockReason.NOT_SIGNED_IN)
        else -> JoinBlock(JoinBlockReason.PERMISSION_DENIED, JoinBlockArgs(errorCode = code.name))
    }
    is java.io.IOException -> JoinBlock(JoinBlockReason.OFFLINE)
    else -> JoinBlock(JoinBlockReason.PERMISSION_DENIED, JoinBlockArgs(errorCode = "JOIN_UNKNOWN"))
}

