package io.github.jeancunha.saidai.nucleo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Escolhe problemas sem repetir nenhum até acabarem e sem insistir na mesma ideia. */
public final class Sorteio {

    /** Quantos problemas seguidos precisam ser de modelos diferentes, quando dá. */
    private static final int MODELOS_LEMBRADOS = 12;

    private final List<Problema> banco;
    private final Set<Integer> vistos;
    private final Random sorte;
    private final Deque<String> recentes = new ArrayDeque<>();

    /** @param vistos ids já mostrados; é alterado a cada sorteio. */
    public Sorteio(List<Problema> banco, Set<Integer> vistos, Random sorte) {
        this.banco = banco;
        this.vistos = vistos;
        this.sorte = sorte;
    }

    public Set<Integer> vistos() { return vistos; }

    public Problema proximo(Set<String> linguagens, int nivel) {
        List<Problema> servem = new ArrayList<>();
        for (Problema p : banco) if (linguagens.contains(p.linguagem) && p.nivel == nivel) servem.add(p);
        if (servem.isEmpty()) throw new IllegalArgumentException("Nenhum problema para " + linguagens);

        List<Problema> novos = new ArrayList<>();
        for (Problema p : servem) if (!vistos.contains(p.id())) novos.add(p);
        if (novos.isEmpty()) {
            for (Problema p : servem) vistos.remove(p.id());
            novos = servem;
        }
        // Sorteia primeiro o modelo, para os que têm mais variações não dominarem.
        List<String> modelos = new ArrayList<>();
        for (Problema p : novos) {
            if (!modelos.contains(p.modelo) && !recentes.contains(p.modelo)) modelos.add(p.modelo);
        }
        String modelo = modelos.isEmpty() ? null : modelos.get(sorte.nextInt(modelos.size()));
        List<Problema> finais = new ArrayList<>();
        for (Problema p : novos) if (modelo == null || p.modelo.equals(modelo)) finais.add(p);

        Problema escolhido = finais.get(sorte.nextInt(finais.size()));
        vistos.add(escolhido.id());
        recentes.addLast(escolhido.modelo);
        if (recentes.size() > MODELOS_LEMBRADOS) recentes.removeFirst();
        return escolhido;
    }
}
