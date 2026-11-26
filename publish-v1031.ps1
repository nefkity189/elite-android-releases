$env:GITHUB_PAT = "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"

$body = @"
## Novidades - v1.0.31

### Correcoes Tecnicas
- **Narrao temporal corrigida**: aviso "Faltam 10 segundos" agora toca em TODOS os passos do treino, nao apenas naqueles com mais de 60 segundos
- Removida condicao restritiva stepDuration > 60L que impedia o aviso em treinos intervalados curtos (30s/45s)

### Antes (bug)
- Passos com duracao <= 60s nao disparavam o audio voice_dez_segundos.wav
- Treinos HIIT, intervalados e curtas nao tinham countdown verbal

### Depois (fix)
- Qualquer passo com <= 10 segundos restantes dispara a narrazione
- Sistema de audio ja substitui automaticamente audios sobrepostos via commandPlayer.release()
- Comportamento identico para passos longos (>60s) mantido

### Build
- versionCode: 30
- versionName: 1.0.31
- Assinado com a mesma chave de upload

### Testes
- Build release compilado com sucesso
- voice_dez_segundos.wav mapeado corretamente em RunLogic.kt
"@

$json = @{
    tag_name = "v1.0.31"
    target_commitish = "main"
    name = "v1.0.31 - Correcao Narração 10s (Todos os Passos)"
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
Write-Host "Upload URL: $uploadUrl"

# Step 2: Upload APK
$apkPath = "D:\Aplicativos_RODANDO\AISLE_Proj\app\build\outputs\apk\release\app-release.apk"
$apkBytes = [System.IO.File]::ReadAllBytes($apkPath)

$uploadResponse = Invoke-RestMethod -Uri $uploadUrl -Method Post -Headers @{ Authorization = "token $env:GITHUB_PAT"; Accept = 'application/vnd.github+json'; "Content-Type" = 'application/vnd.android.package-archive' } -Body $apkBytes -ContentType 'application/vnd.android.package-archive'

Write-Host "APK enviado com sucesso!"
Write-Host "Download URL: $($uploadResponse.browser_download_url)"
Write-Host "Release: https://github.com/nefkity189/elite-android-releases/releases/tag/v1.0.31"