$env:GITHUB_PAT = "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"

# Create release using simpler JSON without special chars
$body = @"
## Novidades - v1.0.27

### Destaque Principal
- **Hold-to-confirm (1.5s) no botao Desistir** durante corridas de competicao ao vivo - previne abandono acidental, igual as telas de corrida livre (2.5K/5K/10K/Livre)
- **Audios atualizados na pasta raw** - arquivos de audio regenerados mantendo os mesmos nomes

### Correcoes Tecnicas
- CompetitionFlowScreen.kt: HoldToAbandonButton com anel de progresso, texto dinamico (Desistir para Solte p/ cancelar), dica de toque
- MissionRaceScreen: Substituido CompetitionAction(Desistir) por HoldToAbandonButton
- RunTrackingService.kt: Mapeamento de narracao expandido para voice_start_run e voice_start_walk (inicio treino estruturado)
- app/build.gradle.kts: versionCode=26, versionName=1.0.27
- res/raw/: 6 audios empacotados (voice_corrida_livre.wav, voice_agora_corra.wav, voice_agora_ande.wav, voice_dez_segundos.wav, voice_treino_concluido.wav, missao.mp3)

### Build
- versionCode: 26
- versionName: 1.0.27
- Assinado com a mesma chave de upload

### Testes
- Build release compilado com sucesso
- Todos 6 audios referenciados empacotados no APK
- Hold-to-abandon implementado seguindo padrao das free-run screens
- Narrativas mapeadas: corrida livre, inicio treino estruturado (run/walk), passo run/walk, 10s restantes, treino concluido, comando missao

### Audios no APK
- voice_corrida_livre.wav: Inicio Corrida Livre
- voice_agora_corra.wav: Agora corra (passo RUN + inicio treino)
- voice_agora_ande.wav: Agora ande (passo WALK + inicio treino)
- voice_dez_segundos.wav: 10 segundos restantes
- voice_treino_concluido.wav: Treino finalizado
- missao.mp3: Comando de missao
"@

$json = @{
    tag_name = "v1.0.27"
    target_commitish = "main"
    name = "v1.0.27 - Hold-to-confirm Desistir + Audios Atualizados + Start Run/Walk Audio"
    body = $body
    draft = $false
    prerelease = $false
} | ConvertTo-Json -Depth 10 -Compress

Write-Host "JSON length: $($json.Length)"

$response = Invoke-RestMethod -Uri 'https://api.github.com/repos/nefkity189/elite-android-releases/releases' -Method Post -Headers @{ Authorization = "token $env:GITHUB_PAT"; Accept = 'application/vnd.github+json' } -Body $json -ContentType 'application/json'

$releaseId = $response.id
$rawUploadUrl = $response.upload_url
# upload_url format: "https://uploads.github.com/repos/owner/repo/releases/123/assets{?name,label}"
# We need to remove everything from { onwards and add ?name=app-release.apk
$baseUrl = $rawUploadUrl.Split('{')[0]
$uploadUrl = $baseUrl + "?name=app-release.apk"

Write-Host "Release criado: ID $releaseId"
Write-Host "Raw upload_url: $rawUploadUrl"
Write-Host "Upload URL: $uploadUrl"

# Step 2: Upload APK
$apkPath = "D:\Aplicativos_RODANDO\AISLE_Proj\app\build\outputs\apk\release\app-release.apk"
$apkBytes = [System.IO.File]::ReadAllBytes($apkPath)

$uploadResponse = Invoke-RestMethod -Uri $uploadUrl -Method Post -Headers @{ Authorization = "token $env:GITHUB_PAT"; Accept = 'application/vnd.github+json'; "Content-Type" = 'application/vnd.android.package-archive' } -Body $apkBytes -ContentType 'application/vnd.android.package-archive'

Write-Host "APK enviado com sucesso!"
Write-Host "Download URL: $($uploadResponse.browser_download_url)"
Write-Host "Release: https://github.com/nefkity189/elite-android-releases/releases/tag/v1.0.27"