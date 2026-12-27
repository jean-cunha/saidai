package io.github.jeancunha.saidai.nucleo;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Um horário do dia com limite próprio, como "ao acordar" ou "estudo". */
public final class Momento {

    public static final int TODOS_OS_DIAS = 0b1111111;
    private static final int MINUTOS_DO_DIA = 24 * 60;

    public final String id;
    public final String nome;
    public final boolean ativo;
    public final int inicioMin;
    public final int fimMin;
    /** Bit 0 = segunda, bit 6 = domingo. Vale o dia em que o momento começa. */
    public final int dias;
    /** Minutos liberados dentro do momento. Zero bloqueia tudo. */
    public final int limiteMin;

    public Momento(String id, String nome, boolean ativo, int inicioMin, int fimMin,
                   int dias, int limiteMin) {
        this.id = id;
        this.nome = nome;
        this.ativo = ativo;
        this.inicioMin = Math.floorMod(inicioMin, MINUTOS_DO_DIA);
        this.fimMin = Math.floorMod(fimMin, MINUTOS_DO_DIA);
        this.dias = dias & TODOS_OS_DIAS;
        this.limiteMin = Math.max(0, limiteMin);
    }

    /** Duração em minutos. Início igual ao fim vale 24 horas. */
    public int duracaoMin() {
        int duracao = Math.floorMod(fimMin - inicioMin, MINUTOS_DO_DIA);
        return duracao == 0 ? MINUTOS_DO_DIA : duracao;
    }

    /** Quando começou a ocorrência em andamento, ou null se não há nenhuma agora. */
    public LocalDateTime inicioEmAndamento(LocalDateTime agora) {
        if (!ativo) return null;
        LocalDate hoje = agora.toLocalDate();
        for (LocalDate dia : new LocalDate[]{hoje, hoje.minusDays(1)}) {
            if (!valeNoDia(dia)) continue;
            LocalDateTime inicio = dia.atStartOfDay().plusMinutes(inicioMin);
            if (!agora.isBefore(inicio) && agora.isBefore(inicio.plusMinutes(duracaoMin()))) {
                return inicio;
            }
        }
        return null;
    }

    private boolean valeNoDia(LocalDate dia) {
        return (dias & (1 << (dia.getDayOfWeek().getValue() - 1))) != 0;
    }
}
