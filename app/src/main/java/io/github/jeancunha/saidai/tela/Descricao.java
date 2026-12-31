package io.github.jeancunha.saidai.tela;

import android.content.Context;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.nucleo.Momento;
import io.github.jeancunha.saidai.nucleo.Regra;

/** Regras e momentos em uma frase. */
final class Descricao {

    private Descricao() { }

    static String regra(Context c, Regra r) {
        String uso = Tempo.minutos(r.usoMin);
        String pausa = Tempo.minutos(r.pausaMin);
        String teto = Tempo.minutos(r.tetoMin);
        switch (r.modo) {
            case CICLO: return c.getString(R.string.regra_ciclo, uso, pausa);
            case TETO: return c.getString(R.string.regra_teto, teto);
            default: return c.getString(R.string.regra_ambos, uso, pausa, teto);
        }
    }

    /** "Java", "Java e SQL", "Java, C e SQL". */
    static String linguagens(Context c, Collection<String> escolhidas) {
        List<String> nomes = new ArrayList<>(escolhidas);
        String ultima = nomes.remove(nomes.size() - 1);
        return nomes.isEmpty() ? ultima : c.getString(R.string.lista_final, String.join(", ", nomes), ultima);
    }

    static String momento(Context c, Momento m) {
        String limite = m.limiteMin == 0 ? c.getString(R.string.momento_bloqueia)
                : c.getString(R.string.momento_libera, Tempo.minutos(m.limiteMin));
        return c.getString(R.string.lista_de_dois, dias(c, m.dias), limite);
    }

    private static String dias(Context c, int dias) {
        if (dias == Momento.TODOS_OS_DIAS) return c.getString(R.string.todo_dia);
        if (dias == 0b0011111) return c.getString(R.string.dias_uteis);
        if (dias == 0b1100000) return c.getString(R.string.fim_de_semana);
        String[] nomes = c.getResources().getStringArray(R.array.dias_curtos);
        List<String> escolhidos = new ArrayList<>();
        for (int i = 0; i < 7; i++) if ((dias & (1 << i)) != 0) escolhidos.add(nomes[i]);
        return String.join(", ", escolhidos);
    }
}
