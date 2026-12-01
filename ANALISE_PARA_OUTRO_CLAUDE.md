ao 1.0.34# Análise para Outro Claude - Entrada Tardia (5 min)

## Contexto
Você analisou um ZIP antigo do projeto. Outro agente (Cline) analisou o **código ATUAL** no repositório.

---

## Onde CONCORDAMOS (seu ZIP antigo)
- **Causa 1:** Linha 353 tinha `if (startsAt <= serverNow) error("Esta missão já começou")`
- **Causa 2:** `joinMission` não retornava corredores → tela errada
- **Fix 1 obrigatório:** Trocar para janela 5 min + manter status LIVE

---

## O que DIVERGE no CÓDIGO ATUAL

### ✅ Linha 353 JÁ CORRIGIDA (joinMission)
```kotlin
// OnlineCompetitionRepository.kt:353 - CÓDIGO ATUAL
if (serverNow - startsAt.toDate().time > DEMO_LATE_JOIN_WINDOW_MS) 
    error("Janela de entrada tardia encerrada (5 min).")
```
- Usa `serverNow` (Firestore transaction read time) ✅
- **Não é mais o bug que você encontrou**

### ❌ BUG NOVO Linha 453 (startMission) - VOCÊ NÃO ANALISOU
```kotlin
// OnlineCompetitionRepository.kt:453 - CÓDIGO ATUAL
check(ServerTimeSync.nowSync() - startsAtMs <= DEMO_LATE_JOIN_WINDOW_MS) 
    { "Janela de entrada tardia encerrada (5 min)." }
```
- `ServerTimeSync.nowSync()` retorna **0** (falha silenciosa)
- Rule `_timeSync` rejeita `FieldValue.serverTimestamp()` (compara sentinel com `request.time`)
- `0 - startsAtMs` = **negativo** → **SEMPRE PASSA**
- **Permite largar a qualquer momento após a largada**

### ✅ Proteções Reais (Rules usam `request.time` do servidor)
| Validação | Regra | Fonte |
|-----------|-------|-------|
| Largada sincronizada | `startedAt == request.time` | Linha 175 |
| Janela 60s | `request.time >= startsAt && <= startsAt+60s` | Linhas 176-177 |
| Chegada | `finishedAt == request.time` | Linhas 136, 221 |
| Pace/GPS | Monotônico, ≤7min/km | Linhas 216-220 |

---

## Fix Necessário (2 opções)

### Opção A: Corrigir rule `_timeSync` (resolve tudo)
```javascript
// firestore.rules:13
allow create, update: if isOwner(uid)
  && d().keys().hasOnly(['serverTime'])
  && (d().serverTime == request.time 
      || isServerTimestamp(d().serverTime)); // aceitar sentinel
```

### Opção B: Usar `serverNow` no `startMission` também
```kotlin
// Em startMission, pegar tempo via transaction read
val serverNow = tx.get(raceRef).getTimestamp("startsAt")?.toDate()?.time
// ou read de qualquer doc para obter request.time
```

---

## Pergunta Direta
**Você concorda que:**
1. O fix do `joinMission` (linha 353) **já está aplicado** no código atual?
2. O problema residual é **apenas** o `startMission` (linha 453) + rule `_timeSync`?
3. As Rules do Firestore **já protegem** a integridade real da competição?