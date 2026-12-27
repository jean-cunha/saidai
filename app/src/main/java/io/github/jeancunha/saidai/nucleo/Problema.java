package io.github.jeancunha.saidai.nucleo;

import java.util.List;
import java.util.Locale;

/** Um problema de programação, com o gabarito obtido ao rodar o código de verdade. */
public final class Problema {

    public final String linguagem;
    /** 1 a 3. */
    public final int nivel;
    /** A ideia por trás do problema; vários problemas dividem o mesmo modelo. */
    public final String modelo;
    public final String codigo;
    public final String resposta;
    public final String porque;
    /** Alternativas erradas, ou lista vazia quando a resposta é digitada. */
    public final List<String> erradas;
    /** Na múltipla escolha, o que o código completo deve mostrar. */
    public final String saida;

    public Problema(String linguagem, int nivel, String modelo, String codigo, String resposta,
                    String porque, List<String> erradas, String saida) {
        this.linguagem = linguagem;
        this.nivel = nivel;
        this.modelo = linguagem + "/" + modelo;
        this.codigo = codigo;
        this.resposta = resposta;
        this.porque = porque;
        this.erradas = erradas;
        this.saida = saida;
    }

    public boolean multiplaEscolha() { return !erradas.isEmpty(); }

    public int id() { return (linguagem + codigo + resposta).hashCode(); }

    /** Perdoa espaços a mais, aspas em volta e, em booleanos, a inicial maiúscula. */
    public boolean acertou(String tentativa) {
        String dada = limpar(tentativa);
        String certa = limpar(resposta);
        if (certa.toLowerCase(Locale.ROOT).matches(".*\\b(true|false)\\b.*")) {
            return certa.equalsIgnoreCase(dada);
        }
        return certa.equals(dada);
    }

    private static String limpar(String texto) {
        String t = texto.trim().replaceAll("\\s+", " ").replaceAll(" ?, ?", ",")
                .replaceAll("([\\[({]) ", "$1").replaceAll(" ([\\])}])", "$1");
        if (t.length() > 1 && t.matches("(\"[^\"]*\"|'[^']*')")) t = t.substring(1, t.length() - 1);
        return t;
    }
}
