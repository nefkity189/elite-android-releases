# Publicação de Releases - Elite App

Este documento descreve o processo para publicar novos releases do APK no GitHub.

## Pré-requisitos

1. **Token GitHub Personal** com permissões adequadas:
   - `repo` (Full control of private repositories)
   - `workflow` (Update workflow actions)
   - `write:packages` (Write and package)

2. **Tag Git** já criada e publicada no repositório remoto

## Processo de Publicação

### Passo 1: Build do APK Release

```bash
./gradlew.bat assembleRelease
```

O APK será gerado em: `app/build/outputs/apk/release/app-release.apk`

### Passo 2: Criar a Release no GitHub

Use o token GitHub para criar a release via API:

```python
import urllib.request
import json

token = 'SEU_TOKEN_AQUI'
url = 'https://api.github.com/repos/nefkity189/elite-android-releases/releases'

payload = {
    'tag_name': 'v1.0.XX',
    'name': 'Release v1.0.XX',
    'body': 'Descrição da release',
    'draft': False,
    'prerelease': False
}

data = json.dumps(payload).encode('utf-8')

req = urllib.request.Request(
    url,
    data=data,
    headers={
        'Accept': 'application/vnd.github.v3+json',
        'Authorization': f'token {token}',
        'Content-Type': 'application/json'
    },
    method='POST'
)

response = urllib.request.urlopen(req)
release_data = json.loads(response.read().decode('utf-8'))
release_id = release_data['id']
print(f'Release ID: {release_id}')
```

### Passo 3: Upload do APK

```python
import urllib.request

token = 'SEU_TOKEN_AQUI'
release_id = 464724643  # ID da release criada
apk_path = 'app/build/outputs/apk/release/app-release.apk'

with open(apk_path, 'rb') as f:
    apk_data = f.read()

url = f'https://uploads.github.com/repos/nefkity189/elite-android-releases/releases/{release_id}/assets?name=app-release.apk&label=app-release.apk'

req = urllib.request.Request(
    url,
    data=apk_data,
    headers={
        'Accept': 'application/vnd.github.v3+json',
        'Authorization': f'token {token}',
        'Content-Type': 'application/vnd.android.package-archive'
    },
    method='POST'
)

response = urllib.request.urlopen(req)
print('APK uploaded successfully!')
```

## Token de Exemplo (usado para testes)

O token `SEU_TOKEN_AQUI` foi usado com sucesso para criar a release v1.0.65.

**⚠️ IMPORTANTE:** Este token é sensível e deve ser:
- Armazenado em variáveis de ambiente seguras
- Nunca commitado em código fonte
- Revogado após uso em ambientes de produção

## Verificação

Após a publicação, verifique:
1. A release aparece em https://github.com/nefkity189/elite-android-releases/releases
2. O APK está disponível para download
3. O tamanho do arquivo está correto (~68 MB)

## Exemplo Completo

```python
import urllib.request
import json

# Configurações
token = 'SEU_TOKEN_AQUI'
tag_name = 'v1.0.65'
release_name = 'Release v1.0.65'
release_notes = 'Release v1.0.65 - Build de producao com melhorias no podio de ranking'
apk_path = 'app/build/outputs/apk/release/app-release.apk'

# Passo 1: Criar release
url = 'https://api.github.com/repos/nefkity189/elite-android-releases/releases'
payload = {
    'tag_name': tag_name,
    'name': release_name,
    'body': release_notes,
    'draft': False,
    'prerelease': False
}

data = json.dumps(payload).encode('utf-8')
req = urllib.request.Request(
    url,
    data=data,
    headers={
        'Accept': 'application/vnd.github.v3+json',
        'Authorization': f'token {token}',
        'Content-Type': 'application/json'
    },
    method='POST'
)

response = urllib.request.urlopen(req)
release_data = json.loads(response.read().decode('utf-8'))
release_id = release_data['id']

# Passo 2: Upload APK
with open(apk_path, 'rb') as f:
    apk_data = f.read()

url = f'https://uploads.github.com/repos/nefkity189/elite-android-releases/releases/{release_id}/assets?name=app-release.apk&label=app-release.apk'
req = urllib.request.Request(
    url,
    data=apk_data,
    headers={
        'Accept': 'application/vnd.github.v3+json',
        'Authorization': f'token {token}',
        'Content-Type': 'application/vnd.android.package-archive'
    },
    method='POST'
)

response = urllib.request.urlopen(req)
print('Release publicada com sucesso!')
```

## Solução de Problemas

### Erro 403 - Resource not accessible by personal access token

O token não tem permissões adequadas. Verifique:
1. O token tem permissão `repo`
2. O token está correto
3. O repositório está acessível pelo token

### Erro 404 - Not Found

A tag não existe ou não foi publicada. Execute:
```bash
git push origin v1.0.XX
```

### Erro 422 - Validation Failed

A release já existe para esta tag. Verifique se a tag já tem uma release associada.