$env:GITHUB_PAT = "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"

# Create release using simpler JSON without special chars
$body = @"
## Novidades - v1.0.28

### Destaque Principal
- **Voices corrigidas** - Novos arquivos de audio para "10 segundos restantes" e "Treino concluido"
- **Hold-to-confirm (1.5s) no botao Desistir** durante corridas de competicao ao vivo - previne abandono acidental

### Correcoes Tecnicas
- RunTrackingService.kt: Mapeamento de narracao expandido para voice_start_run e voice_start_walk (inicio treino estruturado)
- app/build.gradle.kts: versionCode=27, versionName=1.0.28
- res/raw/: 6 audios empacotados com novas voices para 10s e treino concluido

### Build
- versionCode: 27
- versionName: 1.0.28
- Assinado com a mesma chave de upload

### Audios no APK
- voice_corrida_livre.wav: Inicio Corrida Livre
- voice_agora_corra.wav: Agora corra (passo RUN + inicio treino)
- voice_agora_ande.wav: Agora ande (passo WALK + inicio treino)
- voice_dez_segundos.wav: 10 segundos restantes (NOVA VOZ - 117KB)
- voice_treino_concluido.wav: Treino finalizado (NOVA VOZ - 182KB)
- missao.mp3: Comando de missao
"@

$json = @{
    tag_name = "v1.0.28"
    target_commitish = "main"
    name = "v1.0.28 - Voices Corrigidas (10s + Treino Concluido) + Hold-to-confirm"
    body = $body
    draft = $false
    prerelease = $false
} | ConvertTo-Json -Depth 10 -Compress

Write-Host "JSON length: $($json.Length)"

$response = Invoke-RestMethod -Uri 'https://api.github.com/repos/nefkity189/elite-android-releases/releases' -Method Post -Headers @{ Authorization = "token $env:GITHUB_PAT"; Accept = 'application/vnd.github+json' } -Body $json -ContentType 'application/json'

$releaseId = $response.id
$rawUploadUrl = $response.upload_url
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
Write-Host "Release: https://github.com/nefkity189/elite-android-releases/releases/tag/v1.0.28"