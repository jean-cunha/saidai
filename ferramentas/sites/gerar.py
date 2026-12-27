#!/usr/bin/env python3
"""Baixa a lista de sites adultos do projeto StevenBlack/hosts (licença MIT) e a compacta.

O app guarda só um número (FNV-1a de 64 bits) por domínio, em ordem, para buscar rápido e para a
lista não ficar legível dentro do repositório. Uso: python3 gerar.py [arquivo hosts]
"""
import os, struct, sys, urllib.request

URL = "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts"
DESTINO = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../app/src/main/assets/adulto.bin")
# Se algum destes aparecer na lista, é engano: são serviços de uso geral.
NUNCA = {"google.com", "youtube.com", "instagram.com", "tiktok.com", "facebook.com", "whatsapp.com", "x.com",
         "twitter.com", "reddit.com", "wikipedia.org", "github.com", "globo.com", "uol.com.br", "gov.br"}


def fnv(texto):
    h = 0xCBF29CE484222325
    for b in texto.encode():
        h = ((h ^ b) * 0x100000001B3) & 0xFFFFFFFFFFFFFFFF
    return h


linhas = open(sys.argv[1]) if len(sys.argv) > 1 else urllib.request.urlopen(URL).read().decode().splitlines()
dominios = set()
for linha in linhas:
    p = linha.split("#")[0].split()
    if len(p) == 2 and p[0] == "0.0.0.0" and "." in p[1] and p[1] != "0.0.0.0":
        d = p[1].lower()
        dominios.add(d[4:] if d.startswith("www.") else d)
print("retirados:", dominios & NUNCA)
dominios -= NUNCA
# Subdomínio de um domínio já listado é redundante.
finais = {d for d in dominios if not any(".".join(d.split(".")[i:]) in dominios for i in range(1, d.count(".") + 1))}
numeros = sorted({fnv(d) for d in finais}, key=lambda h: h if h < 1 << 63 else h - (1 << 64))
with open(DESTINO, "wb") as f:
    for h in numeros:
        f.write(struct.pack(">Q", h))
print(len(dominios), "domínios ->", len(numeros), "gravados,", os.path.getsize(DESTINO), "bytes")
