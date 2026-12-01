const assert = require('node:assert/strict');
const {initializeApp, deleteApp} = require('firebase-admin/app');
const {getFirestore, Timestamp} = require('firebase-admin/firestore');
const {scoreFinish} = require('../score-finish');
process.env.FIRESTORE_EMULATOR_HOST = '127.0.0.1:8080';
const app = initializeApp({projectId:'demo-elite-function-scoring'});
const db = getFirestore(app);
const now = Date.now(), stamp = ms => Timestamp.fromMillis(ms);
async function seed(id, distanceKm, overrides = {}) {
  await db.doc(`users/${id}`).set({name:id, state:'MS', seasonId:'2026', elo:0, elo25:0, elo5:0, elo10:0});
  await db.doc(`missions/${id}`).set({distanceKm, startsAt:stamp(now-1800_000), playerCount:2, state:'MS', winnerUid:id});
  await db.doc(`missions/${id}/players/peer`).set({startedAt:stamp(now-1799_000)});
  await db.doc(`missions/${id}/players/${id}`).set({progressKm:distanceKm,timeSec:1800,startedAt:stamp(now-1799_000),
    finishedAt:stamp(now),state:'MS',sessionId:'test-device-session-12345',startPeerUid:'peer',...overrides});
  await db.doc(`missions/${id}/gpsPrivate/${id}`).set({updatedAt:stamp(now),points:[{latitude:-20,longitude:-54,accuracy:5,capturedAtMs:now}]});
}
(async()=>{
 try {
  const reset = await fetch('http://127.0.0.1:8080/emulator/v1/projects/demo-elite-function-scoring/databases/(default)/documents', {method:'DELETE'});
  assert.ok(reset.ok);
  await db.doc('config/season').set({id:'2026',startsAt:stamp(now-86400_000),endsAt:stamp(now+86400_000)});
  for (const [id,km,field] of [['two',2.5,'elo25'],['five',5,'elo5'],['ten',10,'elo10']]) {
    await seed(id,km);
    const results = await Promise.all(Array.from({length:6},()=>scoreFinish(db,id,id)));
    assert.equal(results.filter(r=>r.status==='scored').length,1);
    const user = (await db.doc(`users/${id}`).get()).data();
    assert.equal(user.elo,30); assert.equal(user[field],30);
    for(const other of ['elo25','elo5','elo10'].filter(f=>f!==field)) assert.equal(user[other],0);
  }
  for (const [id,overrides] of [['unfinished',{finishedAt:null}],['short',{progressKm:1}],['withdrawn',{withdrawnAt:stamp(now)}],['impossible',{timeSec:5}]]) {
    await seed(id,2.5,overrides);
    assert.equal((await scoreFinish(db,id,id)).status,'rejected');
    assert.equal((await db.doc(`users/${id}`).get()).get('elo'),0);
  }
  await seed('github-first',2.5);
  await db.doc('users/github-first').update({elo:30,elo25:30});
  await db.doc('users/github-first/competitionHistory/github-first').set({points:30});
  assert.equal((await scoreFinish(db,'github-first','github-first')).status,'already_scored');
  assert.equal((await db.doc('users/github-first').get()).get('elo'),30);
  await seed('collision',2.5);
  await Promise.all([scoreFinish(db,'collision','collision'), db.runTransaction(async tx => {
    const ref=db.doc('users/collision'), history=ref.collection('competitionHistory').doc('collision');
    const [h,u]=await tx.getAll(history,ref);
    if (h.exists) return;
    tx.update(ref,{elo:u.get('elo')+30,elo25:u.get('elo25')+30});
    tx.create(history,{points:30});
  })]);
  assert.equal((await db.doc('users/collision').get()).get('elo'),30);
  console.log('PASS separate distances, concurrent delivery, GitHub coexistence and invalid finishes');
 } finally {await deleteApp(app)}
})().catch(e=>{console.error(e);process.exitCode=1});
