#!/usr/bin/env python3
"""
Script para publicar releases do APK no GitHub.
Uso: python publish_release.py v1.0.XX "Descrição da release"
"""

import urllib.request
import json
import sys
import os

# Token de acesso - deve ser configurado como variável de ambiente GITHUB_TOKEN
# ou inserido diretamente aqui para uso rápido
TOKEN = os.environ.get('GITHUB_TOKEN', '')
if not TOKEN:
    print("Erro: Token não configurado. Defina GITHUB_TOKEN como variável de ambiente.")
    sys.exit(1)

REPO_OWNER = 'nefkity189'
REPO_NAME = 'elite-android-releases'
APK_PATH = 'app/build/outputs/apk/release/app-release.apk'

def create_release(tag_name, release_name, release_notes):
    """Cria uma nova release no GitHub"""
    url = f'https://api.github.com/repos/{REPO_OWNER}/{REPO_NAME}/releases'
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
            'Authorization': f'token {TOKEN}',
            'Content-Type': 'application/json'
        },
        method='POST'
    )

    response = urllib.request.urlopen(req)
    release_data = json.loads(response.read().decode('utf-8'))
    return release_data['id']

def upload_apk(release_id):
    """Faz upload do APK para a release"""
    if not os.path.exists(APK_PATH):
        print(f'Erro: APK não encontrado em {APK_PATH}')
        print('Execute: ./gradlew.bat assembleRelease')
        return False

    with open(APK_PATH, 'rb') as f:
        apk_data = f.read()

    url = f'https://uploads.github.com/repos/{REPO_OWNER}/{REPO_NAME}/releases/{release_id}/assets?name=app-release.apk&label=app-release.apk'
    req = urllib.request.Request(
        url,
        data=apk_data,
        headers={
            'Accept': 'application/vnd.github.v3+json',
            'Authorization': f'token {TOKEN}',
            'Content-Type': 'application/vnd.android.package-archive'
        },
        method='POST'
    )

    response = urllib.request.urlopen(req)
    return True

def main():
    if len(sys.argv) < 3:
        print('Uso: python publish_release.py <tag> <descricao>')
        print('Exemplo: python publish_release.py v1.0.67 "Nova release com correções"')
        sys.exit(1)

    tag_name = sys.argv[1]
    release_notes = sys.argv[2]
    release_name = f'Release {tag_name}'

    print(f'Criando release {tag_name}...')
    try:
        release_id = create_release(tag_name, release_name, release_notes)
        print(f'Release criada (ID: {release_id})')

        print('Fazendo upload do APK...')
        if upload_apk(release_id):
            print('✅ Release publicada com sucesso!')
            print(f'Link: https://github.com/{REPO_OWNER}/{REPO_NAME}/releases/tag/{tag_name}')
        else:
            print('❌ Falha no upload do APK')
            sys.exit(1)
    except urllib.error.HTTPError as e:
        print(f'❌ Erro HTTP {e.code}: {e.read().decode()}')
        sys.exit(1)
    except Exception as e:
        print(f'❌ Erro: {e}')
        sys.exit(1)

if __name__ == '__main__':
    main()