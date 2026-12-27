"""Registro dos modelos e sorteio dos valores."""
import random

MODELOS = []
PALAVRAS = ["teclado", "saida", "codigo", "janela", "mochila", "bicicleta", "placa", "tempo", "livro", "foguete",
            "caderno", "garrafa", "estrela", "padaria", "violao", "martelo", "cadeira", "espelho", "montanha", "relogio"]
NOMES = ["ana", "bruno", "carla", "davi", "elisa", "fabio", "gabi", "hugo", "igor", "julia", "leo", "marina",
         "nina", "otavio", "paula", "rafa", "sofia", "tiago", "vitor", "yara"]


def saida(linguagem, nivel, nome, valores, codigo, porque):
    """Problema em que a pessoa escreve o que o código mostra."""
    MODELOS.append(dict(tipo="saida", linguagem=linguagem, nivel=nivel, nome=nome, valores=valores,
                        codigo=codigo, porque=porque, opcoes=None))


def completar(linguagem, nivel, nome, valores, codigo, opcoes, porque):
    """Problema de múltipla escolha. A primeira opção é a certa."""
    MODELOS.append(dict(tipo="completar", linguagem=linguagem, nivel=nivel, nome=nome, valores=valores,
                        codigo=codigo, porque=porque, opcoes=opcoes))


def sortear(modelo, sorte):
    v = {}
    for nome, regra in modelo["valores"].items():
        livres = [x for x in regra if x not in v.values()] if isinstance(regra, list) and len(regra) > 6 else regra
        v[nome] = sorte.choice(livres) if isinstance(livres, list) else sorte.randint(*livres)

    def trocar(texto):
        for nome, valor in v.items():
            texto = texto.replace("«" + nome + "»", str(valor))
        assert "«" not in texto, (modelo["nome"], texto)
        return texto
    return trocar(modelo["codigo"]), [trocar(o) for o in modelo["opcoes"] or []]
