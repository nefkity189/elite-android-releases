const {FieldValue, FieldPath, Timestamp} = require('firebase-admin/firestore');
const MAX_RACE_MS = 3 * 60 * 60 * 1000;

async function expirePlayer(db, missionRef, playerRef, now) {
  return db.runTransaction(async tx => {
    const [mission, player] = await tx.getAll(missionRef, playerRef);
    const start = mission.get('startsAt')?.toMillis();
    const p = player.data();
    if (!p || !Number.isFinite(start) || now < start + MAX_RACE_MS || p.finishedAt || p.withdrawnAt) return false;
    tx.update(playerRef, {withdrawnAt:FieldValue.serverTimestamp(), withdrawalReason:'race_expired', resultStatus:'expired'});
    return true;
  });
}

// Cursor prevents rereading the entire historical collection every five minutes.
async function sweepExpiredCompetitions(db, now = Date.now()) {
  const cursorRef = db.doc('maintenance/competitionCleanup');
  const saved = (await cursorRef.get()).data() || {};
  let query = db.collection('missions').where('startsAt', '<=', Timestamp.fromMillis(now-MAX_RACE_MS))
    .orderBy('startsAt').orderBy(FieldPath.documentId()).limit(20);
  if (saved.startsAt && saved.missionId && !saved.playerId) query = query.startAfter(saved.startsAt, saved.missionId);
  else if (saved.startsAt && saved.missionId) query = query.startAt(saved.startsAt, saved.missionId);
  const missions = await query.get();
  let checked = 0, expired = 0;
  for (const mission of missions.docs) {
    let players = mission.ref.collection('players').orderBy(FieldPath.documentId()).limit(Math.min(1000, 1000-checked));
    if (mission.id === saved.missionId && saved.playerId) players = players.startAfter(saved.playerId);
    const page = await players.get();
    for (const player of page.docs) {
      const data = player.data();
      if (!data.finishedAt && !data.withdrawnAt && await expirePlayer(db, mission.ref, player.ref, now)) expired++;
      checked++;
    }
    const more = page.size === Math.min(1000, 1000-(checked-page.size));
    await cursorRef.set({startsAt:mission.get('startsAt'), missionId:mission.id,
      playerId:more ? page.docs.at(-1).id : null, updatedAt:FieldValue.serverTimestamp()});
    if (more || checked >= 1000) break;
  }
  return {missions:missions.size, checked, expired};
}
module.exports = {expirePlayer, sweepExpiredCompetitions, MAX_RACE_MS};
