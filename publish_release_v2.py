#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Script para publicar releases do APK no GitHub."""

import urllib.request
import json
import sys
import os
import subprocess

TOKEN = os.environ.get('GITHUB_TOKEN', '')
if not TOKEN:
    print("Erro: Token não configurado. Defina GITHUB_TOKEN como variável de ambiente.")
    sys.exit(1)
REPO_OWNER = 'nefkity189'
REPO_NAME = 'elite-android-releases'
APK_PATH = 'app/build/outputs/apk/release/app-release.apk'

def run_build():
    """Faz o build do release APK"""
    print("Building release APK...")
    result = subprocess.run(['./gradlew.bat', 'assembleRelease'], capture_output=True, text=True)
    if result.returncode != 0:
        print(f"Build failed:\n{result.stderr}")
        sys.exit(1)
    print("Build successful!")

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
    
    try:
        response = urllib.request.urlopen(req)
        release_data = json.loads(response.read().decode('utf-8'))
        return release_data['id']
    except urllib.error.HTTPError as e:
        print(f"Error creating release: {e.code} - {e.read().decode()}")
        sys.exit(1)

def upload_apk(release_id):
    """Faz upload do APK para a release"""
    if not os.path.exists(APK_PATH):
        print(f'Error: APK not found at {APK_PATH}')
        print('Please run ./gradlew.bat assembleRelease first')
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
    
    try:
        response = urllib.request.urlopen(req)
        return True
    except urllib.error.HTTPError as e:
        print(f"Error uploading APK: {e.code} - {e.read().decode()}")
        return False

def main():
    if len(sys.argv) < 3:
        print('Usage: python publish_release_v2.py <tag> "description"')
        print('Example: python publish_release_v2.py v1.0.67 "Podium reduced for better ranking list visibility"')
        sys.exit(1)
    
    tag_name = sys.argv[1]
    release_notes = sys.argv[2]
    release_name = f'Release {tag_name}'
    
    # Step 1: Build the APK
    run_build()
    
    # Step 2: Create release
    print(f'\nCreating release {tag_name}...')
    release_id = create_release(tag_name, release_name, release_notes)
    print(f'Release created (ID: {release_id})')
    
    # Step 3: Upload APK
    print('Uploading APK...')
    if upload_apk(release_id):
        print('\nRelease published successfully!')
        print(f'Link: https://github.com/{REPO_OWNER}/{REPO_NAME}/releases/tag/{tag_name}')
    else:
        print('\nFailed to upload APK')
        sys.exit(1)

if __name__ == '__main__':
    main()
