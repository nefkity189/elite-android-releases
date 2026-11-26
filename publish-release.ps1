$env:GITHUB_PAT = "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"

$releaseBody = "## Novidades - v1.0.25\n\n### Destaque Principal\n- **Hold-to-confirm (1.5s) no botao Desistir** durante corridas de competicao ao vivo - previne abandono acidental, igual as telas de corrida livre (2.5K/5K/10K/Livre)\n\n### Correcoes Tecnicas\n- CompetitionFlowScreen.kt: Criado HoldToAbandonButton composable com anel de progresso, texto dinamico (Desistir para Solte p/ cancelar), dica de toque\n- MissionRaceScreen: Substituido CompetitionAction(Desistir) por HoldToAbandonButton\n- RunTrackingService.kt: Mapeamento de narracao confirmado para todos os 6 audios empacotados\n- app/build.gradle.kts: versionCode=24, versionName=1.0.25\n- res/raw/: Limpeza de 3 audios nao referenciados (voice_comece_correr.wav, voice_caminhe.wav, voice_corra.wav)\n\n### Build\n- versionCode: 24\n- versionName: 1.0.25\n- Assinado com a mesma chave de upload\n\n### Testes\n- Build release compilado com sucesso\n- Todos 6 audios referenciados empacotados no APK\n- Hold-to-abandon implementado seguindo padrao das free-run screens\n- Narracao mapeadas: corrida livre, passo run/walk, 10s restantes, treino concluido, comando missao\n\n### Audios no APK\n- voice_corrida_livre.wav: Inicio Corrida Livre\n- voice_agora_corra.wav: Agora corra (passo RUN)\n- voice_agora_ande.wav: Agora ande (passo WALK)\n- voice_dez_segundos.wav: 10 segundos restantes\n- voice_treino_concluido.wav: Treino finalizado\n- missao.mp3: Comando de missao"

$json = @{
    tag_name = "v1.0.26"
    target_commitish = "main"
    name = "v1.0.26 - Hold-to-confirm Desistir + Audio Sync"
    body = $releaseBody
    draft = $false
    prerelease = $false
} | ConvertTo-Json -Depth 10 -Compress

Write-Host "JSON: $json"

$response = Invoke-RestMethod -Uri 'https://api.github.com/repos/nefkity189/elite-android-releases/releases' -Method Post -Headers @{ Authorization = "token $env:GITHUB_PAT"; Accept = 'application/vnd.github+json' } -Body $json -ContentType 'application/json'

$releaseId = $response.id
# GitHub returns upload_url with template params like: https://uploads.github.com/repos/.../assets{?name,label}
# Need to replace {?name,label} with ?name=app-release.apk
$uploadUrl = $response.upload_url -replace '\{\?.*', ''
$uploadUrl = "$uploadUrl?name=app-release.apk"

Write-Host "Release criado: ID $releaseId"
Write-Host "Upload URL: $uploadUrl"

# Step 2: Upload APK
$apkPath = "D:\Aplicativos_RODANDO\AISLE_Proj\app\build\outputs\apk\release\app-release.apk"
$apkBytes = [System.IO.File]::ReadAllBytes($apkPath)

$uploadResponse = Invoke-RestMethod -Uri $uploadUrl -Method Post -Headers @{ Authorization = "token $env:GITHUB_PAT"; Accept = 'application/vnd.github+json'; "Content-Type" = 'application/vnd.android.package-archive' } -Body $apkBytes -ContentType 'application/vnd.android.package-archive'

Write-Host "APK enviado com sucesso!"
Write-Host "Download URL: $($uploadResponse.browser_download_url)"