#!/usr/bin/env python3
"""Confere se as mudanças do git ficaram dentro do escopo da skill.

Uso: python verificar_escopo.py [raiz-do-projeto]
Falha (exit 1) se algum arquivo alterado estiver fora do permitido, se um
teste ou protocolo existente foi modificado/apagado, ou se HeartRateSensor.kt
perdeu linhas que tratam de 0x180D ou do canal HryFine.
"""
import re
import subprocess
import sys

root = sys.argv[1] if len(sys.argv) > 1 else "."


def git(*args):
    return subprocess.run(["git", "-C", root, *args], capture_output=True, text=True).stdout


# Permitido criar (arquivos novos)
NOVO_OK = [
    r"/service/[A-Za-z0-9]+Protocol\.kt$",
    r"/test/.*/service/[A-Za-z0-9]+ProtocolTest\.kt$",
    r"^docs/protocolos/[^/]+\.md$",
]
# Permitido modificar (arquivos existentes)
MOD_OK = [r"/service/HeartRateSensor\.kt$"]

problemas = []
status = git("status", "--porcelain", "-uall").splitlines()
if not status:
    print("Nenhuma mudança encontrada.")
    sys.exit(0)

for linha in status:
    cod, caminho = linha[:2], linha[3:].strip().strip('"').replace("\\", "/")
    novo = "?" in cod or "A" in cod
    regras = NOVO_OK if novo else MOD_OK
    if not any(re.search(r, caminho) for r in regras):
        tipo = "novo" if novo else "modificado/apagado"
        problemas.append(f"fora do escopo ({tipo}): {caminho}")

diff = git("diff", "HEAD", "--", "*HeartRateSensor.kt").splitlines()
for l in diff:
    if l.startswith("-") and not l.startswith("---"):
        if re.search(r"180[dD]|HryFine|hryFine|2A37|2a37", l):
            problemas.append("linha removida do HeartRateSensor.kt (0x180D/HryFine): " + l[1:].strip()[:120])

print("\n".join(status))
if problemas:
    print("\nFALHOU:")
    print("\n".join(" - " + p for p in problemas))
    sys.exit(1)
print("\nEscopo OK.")
