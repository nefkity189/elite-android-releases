#!/bin/bash
# Script de automação para release do ELITE
# Execute no diretório raiz do projeto

set -e

echo "========================================="
echo "ELITE Release Automation Script"
echo "========================================="

# 1. Verificar git status
echo ""
echo "[1/10] Verificando git status..."
if ! git diff-index --quiet HEAD --; then
    echo "⚠️  Há mudanças não commitadas. Commitando..."
    git add .
    git commit -m "chore: preparar release v1.0.68"
fi

# 2. Verificar versão atual
echo ""
echo "[2/10] Lendo versão atual..."
VERSION_CODE=$(grep -A5 "versionCode" app/build.gradle.kts | grep "versionCode" | head -1 | sed 's/.*versionCode = \([0-9]*\).*/\1/')
VERSION_NAME=$(grep -A5 "versionName" app/build.gradle.kts | grep "versionName" | head -1 | sed 's/.*versionName = "\(.*\)".*/\1/')
echo "Versão atual: $VERSION_NAME (code: $VERSION_CODE)"

# 3. Propor nova versão
NEW_VERSION_CODE=$((VERSION_CODE + 1))
NEW_VERSION_NAME="1.0.68"
echo "Nova versão: $NEW_VERSION_NAME (code: $NEW_VERSION_CODE)"

# 4. Atualizar build.gradle.kts
echo ""
echo "[3/10] Atualizando versão no build.gradle.kts..."
sed -i "s/versionCode = $VERSION_CODE/versionCode = $NEW_VERSION_CODE/" app/build.gradle.kts
sed -i "s/versionName = \"$VERSION_NAME\"/versionName = \"$NEW_VERSION_NAME\"/" app/build.gradle.kts

# 5. Build do APK release
echo ""
echo "[4/10] Building release APK..."
./gradlew.bat clean :app:assembleRelease

# 6. Verificar APK
echo ""
echo "[5/10] Verificando APK..."
APK_PATH="app/build/outputs/apk/release/app-release.apk"
if [ -f "$APK_PATH" ]; then
    APK_SIZE=$(du -h "$APK_PATH" | cut -f1)
    echo "✓ APK encontrado: $APK_PATH"
    echo "  Tamanho: $APK_SIZE"
else
    echo "✗ APK não encontrado!"
    exit 1
fi

# 7. Renomear APK
echo ""
echo "[6/10] Renomeando APK..."
cp "$APK_PATH" "elite-$NEW_VERSION_NAME.apk"
echo "✓ APK renomeado para: elite-$NEW_VERSION_NAME.apk"

# 8. Commit e tag
echo ""
echo "[7/10] Commitando e criando tag..."
git add .
git commit -m "chore: release v$NEW_VERSION_NAME"
git tag -a "v$NEW_VERSION_NAME" -m "Release v$NEW_VERSION_NAME"
git push origin main
git push origin "v$NEW_VERSION_NAME"

# 9. Criar release no GitHub
echo ""
echo "[8/10] Criando release no GitHub..."
cat > CHANGELOG_tmp.md << EOF
## v$NEW_VERSION_NAME - $(date +%Y-%m-%d)

### Correções
- Pódio reduzido de 380dp para 260dp para melhor visualização da lista de ranking
- Ajustes finos nos componentes de competição

### Melhorias
- UI mais responsiva na tela de ranking
EOF

gh release create "v$NEW_VERSION_NAME" "elite-$NEW_VERSION_NAME.apk" \
    --title "ELITE $NEW_VERSION_NAME" \
    --notes-file CHANGELOG_tmp.md \
    --repo nefkity189/elite-android-releases

# 10. Verificar release
echo ""
echo "[9/10] Verificando release..."
gh release view "v$NEW_VERSION_NAME" --repo nefkity189/elite-android-releases --json tagName,assets,isDraft,isPrerelease

# Limpar
rm -f CHANGELOG_tmp.md

echo ""
echo "========================================="
echo "✓ Release v$NEW_VERSION_NAME concluído!"
echo "Link: https://github.com/nefkity189/elite-android-releases/releases/tag/v$NEW_VERSION_NAME"
echo "========================================="