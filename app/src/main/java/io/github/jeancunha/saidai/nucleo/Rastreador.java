package io.github.jeancunha.saidai.nucleo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Transforma os eventos do Android em intervalos de uso.
 *
 * <p>Usa o horário de cada evento, e não a hora em que foi lido. Assim, se o sistema matar o
 * serviço, o tempo perdido é contado quando ele voltar.
 */
public final class Rastreador {

    /** Recebe cada pedaço de uso de um app. */
    public interface Ouvinte {
        void usou(String pacote, long inicioMs, long duracaoMs);
    }

    /** Eventos podem chegar atrasados; por isso cada leitura volta um pouco no tempo. */
    public static final long SOBREPOSICAO_MS = 5_000;
    /** Fatias curtas, para um intervalo longo respeitar limites que mudam no meio dele. */
    private static final long FATIA_MS = 5_000;

    private final Set<String> abertas = new LinkedHashSet<>();
    private final Map<String, Long> vistos = new HashMap<>();
    private long ateMs;

    public Rastreador(long inicioMs) { ateMs = inicioMs; }

    public long ateMs() { return ateMs; }

    /** Descobre o que estava aberto antes de começar a contar. */
    public void reconstruir(List<Evento> anteriores) {
        for (Evento evento : anteriores) {
            if (evento.tempoMs <= ateMs) aplicar(evento);
        }
    }

    public void avancar(List<Evento> eventos, long agoraMs, Ouvinte ouvinte) {
        for (Evento evento : eventos) {
            if (evento.tempoMs > agoraMs) continue;
            if (vistos.putIfAbsent(evento.chave(), evento.tempoMs) != null) continue;
            contarAte(evento.tempoMs, ouvinte);
            aplicar(evento);
        }
        contarAte(agoraMs, ouvinte);
        vistos.values().removeIf(tempo -> tempo < ateMs - 2 * SOBREPOSICAO_MS);
    }

    /** Se o relógio voltou, recomeça dali em vez de esperar o horário antigo chegar. */
    public void relogioVoltou(long agoraMs) {
        ateMs = agoraMs;
        vistos.clear();
    }

    public Set<String> naFrente() {
        Set<String> pacotes = new LinkedHashSet<>();
        for (String chave : abertas) pacotes.add(chave.substring(0, chave.indexOf('/')));
        return pacotes;
    }

    private void contarAte(long fimMs, Ouvinte ouvinte) {
        Set<String> pacotes = new HashSet<>(naFrente());
        while (ateMs < fimMs) {
            long passo = Math.min(FATIA_MS, fimMs - ateMs);
            for (String pacote : pacotes) ouvinte.usou(pacote, ateMs, passo);
            ateMs += passo;
        }
    }

    private void aplicar(Evento evento) {
        switch (evento.tipo) {
            case ABRIU: abertas.add(evento.pacote + "/" + evento.tela); break;
            case SAIU: abertas.remove(evento.pacote + "/" + evento.tela); break;
            case TELA_APAGOU: abertas.clear(); break;
        }
    }
}
