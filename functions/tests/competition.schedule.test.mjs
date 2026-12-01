import fs from 'node:fs';
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, writeBatch, serverTimestamp } from 'firebase/firestore';

const env = await initializeTestEnvironment({projectId:'demo-elite-schedule', firestore:{host:'127.0.0.1',port:8080,rules:fs.readFileSync(new URL('../../firestore.rules',import.meta.url),'utf8')}});
try {
  await env.clearFirestore();
  const zones = {
    AC:'America/Rio_Branco', AL:'America/Maceio', AM:'America/Manaus', AP:'America/Belem',
    BA:'America/Bahia', CE:'America/Fortaleza', DF:'America/Sao_Paulo', ES:'America/Sao_Paulo',
    GO:'America/Sao_Paulo', MA:'America/Fortaleza', MG:'America/Sao_Paulo', MS:'America/Campo_Grande',
    MT:'America/Cuiaba', PA:'America/Belem', PB:'America/Fortaleza', PE:'America/Recife',
    PI:'America/Fortaleza', PR:'America/Sao_Paulo', RJ:'America/Sao_Paulo', RN:'America/Fortaleza',
    RO:'America/Porto_Velho', RR:'America/Boa_Vista', RS:'America/Sao_Paulo', SC:'America/Sao_Paulo',
    SE:'America/Maceio', SP:'America/Sao_Paulo', TO:'America/Araguaina'
  };
  let passed = 0;
  for (const [state,timeZone] of Object.entries(zones)) {
    const uid = `runner-${state}`;
    await env.withSecurityRulesDisabled(ctx => setDoc(doc(ctx.firestore(),`users/${uid}`),{state}));
    const db = env.authenticatedContext(uid).firestore();
    for (const hour of [1,2,21,22]) {
      const offset = state==='AC' ? 5 : ['AM','MS','MT','RO','RR'].includes(state) ? 4 : 3;
      const start = new Date();
      start.setUTCHours((hour+offset)%24,0,0,0);
      if (start <= new Date()) start.setUTCDate(start.getUTCDate()+1);
      for (const distanceKm of [2.5,5,10]) {
        const id = `${state}_${hour}_${distanceKm}`;
        const batch = writeBatch(db);
        batch.set(doc(db,`missions/${id}`),{distanceKm,startsAt:start,minPlayers:2,playerCount:1,state,timeZone});
        batch.set(doc(db,`missions/${id}/players/${uid}`),{name:'Test',state,joinedAt:serverTimestamp(),progressKm:0,finishedAt:null,timeSec:0,eloDelta:0});
        await (hour===2 || hour===21 ? assertSucceeds(batch.commit()) : assertFails(batch.commit()));
        passed++;
      }
    }
  }
  console.log(`PASS ${passed} schedule checks: 27 states, 3 distances, local 02/21 allowed and 01/22 denied`);
} finally { await env.cleanup(); }
