#!/usr/bin/env python3
"""Gera o banco de problemas do Saidaí.

Nenhum gabarito é escrito à mão: cada código roda na linguagem de verdade e a resposta é o que ele
mostrou. Nos de múltipla escolha, todas as opções rodam, e só a certa pode dar o resultado pedido.

Uso: python3 gerar.py   (precisa de JDK 21, Node, gcc e Python 3)
"""
import json, os, random, re, shutil, sqlite3, subprocess, sys, tempfile
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from base import MODELOS, sortear
import modelos_java, modelos_outros  # noqa: F401  (registram os modelos)

AQUI = os.path.dirname(os.path.abspath(__file__))
DESTINO = os.path.join(AQUI, "../../app/src/main/assets/problemas.json")
POR_MODELO = {"Java": 30, "Python": 24, "JavaScript": 24, "C": 24, "SQL": 24}
MAIOR_RESPOSTA = 34
# Evita um monte de variações do mesmo modelo com a mesma resposta.
IGUAIS_POR_MODELO = 6
ERRO = "\0ERRO"


def separar(codigo):
    """Divide em (fora do main, dentro do main)."""
    marca = "// no main:\n"
    return codigo.split(marca) if marca in codigo else ("", codigo)


def rodar_java(codigos, pasta):
    for i, codigo in enumerate(codigos):
        fora, dentro = separar(codigo)
        with open(f"{pasta}/P{i}.java", "w") as f:
            f.write("import java.util.*;\nimport java.util.stream.*;\npublic class P%d {\n%s\n"
                    "public static void main(String[] args) throws Exception {\n%s\n}\n}\n" % (i, fora, dentro))
    subprocess.run(["java", os.path.join(AQUI, "Executor.java"), pasta], check=True, stderr=subprocess.DEVNULL)
    return [open(f"{pasta}/P{i}.out").read() for i in range(len(codigos))]


def processo(comando, **k):
    r = subprocess.run(comando, capture_output=True, text=True, timeout=20, **k)
    return r.stdout if r.returncode == 0 else ERRO + r.stderr


def rodar_c(codigos, pasta):
    def um(par):
        i, codigo = par
        fora, dentro = separar(codigo)
        with open(f"{pasta}/p{i}.c", "w") as f:
            f.write("#include <stdio.h>\n#include <string.h>\n%s\nint main(void) {\n%s\nreturn 0;\n}\n" % (fora, dentro))
        falha = processo(["gcc", "-w", "-O0", "-fsanitize=undefined,address", "-fno-sanitize-recover=all",
                          "-o", f"{pasta}/p{i}", f"{pasta}/p{i}.c"])
        return falha if falha.startswith(ERRO) else processo([f"{pasta}/p{i}"])
    with ThreadPoolExecutor(4) as t:
        return list(t.map(um, enumerate(codigos)))


def rodar_python(codigos, pasta):
    import io, contextlib
    saidas = []
    for codigo in codigos:
        buf = io.StringIO()
        try:
            with contextlib.redirect_stdout(buf):
                exec(codigo, {"__name__": "p"})
            saidas.append(buf.getvalue())
        except Exception as e:
            saidas.append(ERRO + repr(e))
    return saidas


def rodar_js(codigos, pasta):
    json.dump(codigos, open(f"{pasta}/js.json", "w"))
    open(f"{pasta}/r.js", "w").write("""
const vm = require('vm'), cs = JSON.parse(require('fs').readFileSync(process.argv[2]));
(async () => { const r = [];
for (const c of cs) { let s = '';
  const console_ = { log: (...a) => { s += a.map(String).join(' ') + '\\n'; } };
  try { vm.runInNewContext(c, { console: console_, setTimeout, queueMicrotask });
        await new Promise(k => setTimeout(k, 3)); r.push(s); } catch (e) { r.push('\\0ERRO' + e); } }
console.log(JSON.stringify(r)); })();""")
    return json.loads(processo(["node", f"{pasta}/r.js", f"{pasta}/js.json"]))


def rodar_sql(codigos, pasta):
    saidas = []
    for codigo in codigos:
        banco = sqlite3.connect(":memory:")
        banco.execute("CREATE TABLE produto(nome TEXT, tipo TEXT, preco INTEGER)")
        for linha in codigo.split("\n")[1:5]:
            nome, tipo, preco = [x.strip() for x in linha[3:].split(",")]
            banco.execute("INSERT INTO produto VALUES(?,?,?)", (nome, tipo, None if preco == "NULL" else int(preco)))
        try:
            saidas.append("\n".join(" ".join(str(c) for c in l) for l in banco.execute(codigo)))
        except sqlite3.Error as e:
            saidas.append(ERRO + str(e))
    return saidas


RODAR = {"Java": rodar_java, "Python": rodar_python, "JavaScript": rodar_js, "C": rodar_c, "SQL": rodar_sql}


def main():
    sorte = random.Random(2026)
    pedidos = defaultdict(list)  # linguagem -> [(modelo, codigo, opcoes)]
    for m in MODELOS:
        vistos = set()
        for _ in range(POR_MODELO[m["linguagem"]] * 12):
            codigo, opcoes = sortear(m, sorte)
            if codigo not in vistos:
                vistos.add(codigo)
                pedidos[m["linguagem"]].append((m, codigo, opcoes))
            if len(vistos) == POR_MODELO[m["linguagem"]]:
                break
    banco, descartes, usados, repetidas = [], Counter(), Counter(), Counter()
    for linguagem, lista in pedidos.items():
        codigos, donos = [], []
        for k, (m, codigo, opcoes) in enumerate(lista):
            for o in opcoes or [None]:
                codigos.append(codigo if o is None else codigo.replace("____", o))
                donos.append(k)
        pasta = tempfile.mkdtemp()
        saidas = RODAR[linguagem](codigos, pasta)
        shutil.rmtree(pasta)
        por = defaultdict(list)
        for dono, s in zip(donos, saidas):
            por[dono].append(s.strip() if not s.startswith(ERRO) else s)
        for k, (m, codigo, opcoes) in enumerate(lista):
            certa = por[k][0]
            motivo = ("erro" if certa.startswith(ERRO) else "vazia" if not certa else "linhas" if "\n" in certa
                      else "longa" if len(certa) > MAIOR_RESPOSTA else
                      "ambigua" if opcoes and (certa in por[k][1:] or len(set(opcoes)) < 4) else None)
            if motivo:
                descartes[f"{linguagem} {m['nome']} {motivo}"] += 1
                if motivo == "erro" and descartes[f"{linguagem} {m['nome']} {motivo}"] == 1:
                    print(certa[:400].replace("\0", ""), file=sys.stderr)
                continue
            chave = (linguagem, m["nome"], opcoes[0] + certa if opcoes else certa)
            repetidas[chave] += 1
            if repetidas[chave] > IGUAIS_POR_MODELO:
                continue
            p = dict(l=linguagem, n=m["nivel"], m=m["nome"], c=codigo, r=opcoes[0] if opcoes else certa, e=m["porque"])
            if opcoes:
                p["o"], p["s"] = opcoes[1:], certa
            banco.append(p)
            usados[(linguagem, m["nome"])] += 1
    os.makedirs(os.path.dirname(DESTINO), exist_ok=True)
    with open(DESTINO, "w") as f:
        f.write("[\n" + ",\n".join(json.dumps(p, ensure_ascii=False, separators=(",", ":")) for p in banco) + "\n]\n")
    print("total", len(banco), "modelos", len(usados), Counter(p["l"] for p in banco), Counter(p["n"] for p in banco))
    print("descartes", dict(descartes))
    print("modelos sem nenhum:", [(m["linguagem"], m["nome"]) for m in MODELOS if not usados[(m["linguagem"], m["nome"])]])
    print("poucas variações:", {k: v for k, v in usados.items() if v < 8})
    unicos = defaultdict(set)
    for p in banco: unicos[(p["l"], p["m"])].add(p["r"])
    print("sempre a mesma resposta:", [k for k, v in unicos.items() if len(v) == 1 and not k[1].startswith("completa")])


if __name__ == "__main__":
    main()
