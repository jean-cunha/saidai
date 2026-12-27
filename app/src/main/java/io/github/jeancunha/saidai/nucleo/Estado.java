package io.github.jeancunha.saidai.nucleo;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** O que já foi usado de um aplicativo. Só o {@link Motor} altera estes valores. */
public final class Estado {

    /** Uso dentro de uma ocorrência de um momento. */
    public static final class UsoNoMomento {
        public final long inicioMs;
        public long usadoMs;

        public UsoNoMomento(long inicioMs, long usadoMs) {
            this.inicioMs = inicioMs;
            this.usadoMs = usadoMs;
        }
    }

    /** Dia (epochDay) a que cota, extra e furos se referem. */
    public long dia;
    /** Uso de hoje que gasta a cota. Não inclui foguinho nem tempo extra. */
    public long cotaMs;
    public long cicloMs;
    /** Fim da pausa do ciclo, ou zero se não há pausa. */
    public long pausaAteMs;
    public long ultimoUsoMs;
    /** Tempo ganho ao cumprir um desafio e ainda não gasto. */
    public long extraMs;
    /** Quantas vezes o bloqueio foi furado hoje. */
    public int furos;

    public final Map<String, UsoNoMomento> momentos = new HashMap<>();
    /** Uso real por dia (epochDay), para o histórico. */
    public final TreeMap<Long, Long> historico = new TreeMap<>();

    public long totalNoDia(long epochDay) {
        Long total = historico.get(epochDay);
        return total == null ? 0 : total;
    }
}
