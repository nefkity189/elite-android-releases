#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Script de automação para release do ELITE
Execute no diretório raiz do projeto: python release_automation.py
"""

import subprocess
import os
import sys
import re
from datetime import datetime

def run_command(cmd, check=True):
    """Executa um comando e retorna o resultado"""
    print(f"  $ {cmd}")
    result = subprocess.run(cmd, shell=True, capture_output=True, text=True)
    if check and result.returncode != 0:
        print(f"  Erro: {result.stderr}")
        sys.exit(1)
    return result

def main():
    print("=" * 50)
    print("ELITE Release Automation Script")
    print("=" * 50)
    
    # 1. Verificar git status
    print("\n[1/10] Verificando git status...")
    result = run_command("git status --porcelain", check=False)
    if result.stdout.strip():
        print("  Há mudanças não commitadas. Commitando...")
        run_command("git add .")
        run_command('git commit -m "chore: preparar release v1.0.68"')
    
    # 2. Ler versão atual
    print("\n[2/10] Lendo versão atual...")
    with open("app/build.gradle.kts", "r") as f:
        content = f.read()
    
    version_code_match = re.search(r'versionCode\s*=\s*(\d+)', content)
    version_name_match = re.search(r'versionName\s*=\s*"([^"]+)"', content)
    
    if not version_code_match or not version_name_match:
        print("  ✗ Não foi possível encontrar versão no build.gradle.kts")
        sys.exit(1)
    
    version_code = int(version_code_match.group(1))
    version_name = version_name_match.group(1)
    print(f"  Versão atual: {version_name} (code: {version_code})")
    
    # 3. Propor nova versão
    new_version_code = version_code + 1
    new_version_name = "1.0.68"
    print(f"  Nova versão: {new_version_name} (code: {new_version_code})")
    
    # 4. Atualizar build.gradle.kts
    print("\n[3/10] Atualizando versão no build.gradle.kts...")
    new_content = content.replace(
        f'versionCode = {version_code}',
        f'versionCode = {new_version_code}'
    )
    new_content = new_content.replace(
        f'versionName = "{version_name}"',
        f'versionName = "{new_version_name}"'
    )
    
    with open("app/build.gradle.kts", "w") as f:
        f.write(new_content)
    print("  ✓ Versão atualizada")
    
    # 5. Build do APK release
    print("\n[4/10] Building release APK...")
    result = run_command(".\\gradlew.bat clean :app:assembleRelease", check=False)
    if result.returncode != 0:
        print(f"  ✗ Build falhou: {result.stderr}")
        sys.exit(1)
    print("  ✓ Build concluído")
    
    # 6. Verificar APK
    print("\n[5/10] Verificando APK...")
    apk_path = "app/build/outputs/apk/release/app-release.apk"
    if not os.path.exists(apk_path):
        print(f"  ✗ APK não encontrado em {apk_path}")
        sys.exit(1)
    
    apk_size = os.path.getsize(apk_path) / (1024 * 1024)
    print(f"  ✓ APK encontrado: {apk_path}")
    print(f"    Tamanho: {apk_size:.1f} MB")
    
    # 7. Renomear APK
    print("\n[6/10] Renomeando APK...")
    new_apk_name = f"elite-{new_version_name}.apk"
    if os.path.exists(new_apk_name):
        os.remove(new_apk_name)
    os.rename(apk_path, new_apk_name)
    print(f"  ✓ APK renomeado para: {new_apk_name}")
    
    # 8. Commit e tag
    print("\n[7/10] Commitando e criando tag...")
    run_command("git add .")
    run_command(f'git commit -m "chore: release v{new_version_name}"')
    run_command(f'git tag -a "v{new_version_name}" -m "Release v{new_version_name}"')
    run_command("git push origin main")
    run_command(f'git push origin "v{new_version_name}"')
    print("  ✓ Tag criada e enviada")
    
    # 9. Criar release no GitHub
    print("\n[8/10] Criando release no GitHub...")
    
    # Criar changelog temporário
    changelog_content = f"""## v{new_version_name} - {datetime.now().strftime('%Y-%m-%d')}

### Correções
- Pódio reduzido de 380dp para 260dp para melhor visualização da lista de ranking
- Ajustes finos nos componentes de competição

### Melhorias
- UI mais responsiva na tela de ranking
"""
    
    with open("CHANGELOG_tmp.md", "w") as f:
        f.write(changelog_content)
    
    # Criar release usando gh CLI
    run_command(f'gh release create "v{new_version_name}" "{new_apk_name}" '
                f'--title "ELITE {new_version_name}" '
                f'--notes-file CHANGELOG_tmp.md '
                f'--repo nefkity189/elite-android-releases')
    
    # Limpar arquivo temporário
    os.remove("CHANGELOG_tmp.md")
    print("  ✓ Release criado no GitHub")
    
    # 10. Verificar release
    print("\n[9/10] Verificando release...")
    result = run_command(f'gh release view "v{new_version_name}" --repo nefkity189/elite-android-releases '
                        f'--json tagName,assets,isDraft,isPrerelease', check=False)
    if result.returncode == 0:
        print("  ✓ Release verificado com sucesso")
    
    print("\n" + "=" * 50)
    print(f"✓ Release v{new_version_name} concluído!")
    print(f"Link: https://github.com/nefkity189/elite-android-releases/releases/tag/v{new_version_name}")
    print("=" * 50)

if __name__ == "__main__":
    main()