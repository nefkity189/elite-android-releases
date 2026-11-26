$env:GITHUB_PAT = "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"

$body = @"
## Novidades - v1.0.29

### Correcoes Tecnicas
- Corrigido mapeamento de dados GPS nos cards de compartilhamento
- Rota do treino agora aparece corretamente no card visual
- Dados de pontos GPS sao carregados da fonte correta antes de renderizar o mapa

### Build
- versionCode: 28
- versionName: 1.0.29
- Assinado com a mesma chave de upload

### Testes
- Build release compilado com sucesso
- Rotas GPS aparecem em treinos com sinal de GPS valido
- Compartilhamento gera imagem com mapa da trajetoria
"@

$json = @{
    tag_name = "v1.0.29"
    target_commitish = "main"
    name = "v1.0.29 - Correcao GPS Cards (Dados Trajeto)"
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
Write-Host "Release: https://github.com/nefkity189/elite-android-releases/releases/tag/v1.0.29"