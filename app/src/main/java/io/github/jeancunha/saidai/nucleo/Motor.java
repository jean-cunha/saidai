package io.github.jeancunha.saidai.nucleo;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * As regras do Saidaí, sem nada de Android.
 *
 * <p>Ordem de prioridade: foguinho, tempo extra e, por fim, os limites. Quando mais de um limite
 * bloqueia, vale o que demora mais para liberar.
 */
public final class Motor {

    public static final long MINUTO = 60_000L;
    private static final int DIAS_DE_HISTORICO = 30;

    private final ZoneId fuso;

    public Motor(ZoneId fuso) { this.fuso = fuso; }

    public Decisao avaliar(Regra regra, Estado estado, List<Momento> momentos,
                           Foguinho foguinho, long agoraMs) {
        atualizar(regra, estado, agoraMs);
        LocalDateTime agora = local(agoraMs);

        LocalDateTime fimFoguinho = foguinho.fimSeValendo(regra.pacote, agora);
        if (fimFoguinho != null) {
            return Decisao.liberar(Decisao.Motivo.FOGUINHO, epoca(fimFoguinho) - agoraMs);
        }
        if (!regra.ativa) return Decisao.liberar(Decisao.Motivo.LIVRE, Decisao.SEM_LIMITE);
        if (estado.extraMs > 0) return Decisao.liberar(Decisao.Motivo.EXTRA, estado.extraMs);

        Decisao bloqueio = null;
        long restante = Decisao.SEM_LIMITE;

        for (Momento momento : momentos) {
            LocalDateTime inicio = momento.inicioEmAndamento(agora);
            if (inicio == null) continue;
            long sobra = momento.limiteMin * MINUTO - usadoNoMomento(estado, momento, epoca(inicio));
            if (sobra <= 0) {
                long fim = epoca(inicio.plusMinutes(momento.duracaoMin()));
                bloqueio = maisLongo(bloqueio,
                        Decisao.bloquear(Decisao.Motivo.MOMENTO, fim, momento.nome));
            } else {
                restante = Math.min(restante, sobra);
            }
        }
        if (regra.modo.temTeto()) {
            long sobra = regra.tetoMin * MINUTO - estado.cotaMs;
            if (sobra <= 0) {
                long meiaNoite = epoca(agora.toLocalDate().plusDays(1).atStartOfDay());
                bloqueio = maisLongo(bloqueio,
                        Decisao.bloquear(Decisao.Motivo.TETO, meiaNoite, null));
            } else {
                restante = Math.min(restante, sobra);
            }
        }
        if (regra.modo.temCiclo()) {
            if (estado.pausaAteMs > agoraMs) {
                bloqueio = maisLongo(bloqueio,
                        Decisao.bloquear(Decisao.Motivo.CICLO, estado.pausaAteMs, null));
            } else {
                restante = Math.min(restante, regra.usoMin * MINUTO - estado.cicloMs);
            }
        }
        return bloqueio != null ? bloqueio : Decisao.liberar(Decisao.Motivo.LIVRE, restante);
    }

    /** Soma o uso do intervalo {@code [inicioMs, inicioMs + duracaoMs)}. */
    public void registrarUso(Regra regra, Estado estado, List<Momento> momentos,
                             Foguinho foguinho, long inicioMs, long duracaoMs) {
        if (duracaoMs <= 0) return;
        Decisao decisao = avaliar(regra, estado, momentos, foguinho, inicioMs);
        LocalDateTime inicio = local(inicioMs);
        long fimMs = inicioMs + duracaoMs;

        estado.historico.merge(inicio.toLocalDate().toEpochDay(), duracaoMs, Long::sum);
        estado.ultimoUsoMs = fimMs;

        if (!decisao.permitido || decisao.motivo == Decisao.Motivo.FOGUINHO || !regra.ativa) return;
        if (decisao.motivo == Decisao.Motivo.EXTRA) {
            estado.extraMs = Math.max(0, estado.extraMs - duracaoMs);
            return;
        }
        estado.cotaMs += duracaoMs;
        for (Momento momento : momentos) {
            LocalDateTime comeco = momento.inicioEmAndamento(inicio);
            if (comeco == null) continue;
            long usado = usadoNoMomento(estado, momento, epoca(comeco));
            estado.momentos.put(momento.id,
                    new Estado.UsoNoMomento(epoca(comeco), usado + duracaoMs));
        }
        if (regra.modo.temCiclo()) {
            estado.cicloMs += duracaoMs;
            if (estado.cicloMs >= regra.usoMin * MINUTO) {
                estado.pausaAteMs = fimMs + regra.pausaMin * MINUTO;
            }
        }
    }

    /** Vira o dia, encerra pausas vencidas e zera o ciclo de quem já descansou o bastante. */
    private void atualizar(Regra regra, Estado estado, long agoraMs) {
        long hoje = local(agoraMs).toLocalDate().toEpochDay();
        if (hoje != estado.dia) {
            // Voltar o relógio do celular não devolve a cota.
            if (hoje > estado.dia) {
                estado.cotaMs = 0;
                estado.extraMs = 0;
                estado.furos = 0;
                estado.historico.headMap(hoje - DIAS_DE_HISTORICO).clear();
            }
            estado.dia = hoje;
        }
        long pausa = regra.pausaMin * MINUTO;
        if (!regra.modo.temCiclo()) {
            estado.cicloMs = 0;
            estado.pausaAteMs = 0;
        } else if (estado.pausaAteMs > 0) {
            if (agoraMs >= estado.pausaAteMs) {
                estado.pausaAteMs = 0;
                estado.cicloMs = 0;
            } else {
                estado.pausaAteMs = Math.min(estado.pausaAteMs, agoraMs + pausa);
            }
        } else if (estado.cicloMs > 0) {
            if (agoraMs - estado.ultimoUsoMs >= pausa) {
                estado.cicloMs = 0;
            } else if (estado.cicloMs >= regra.usoMin * MINUTO) {
                // O limite foi reduzido para menos do que já tinha sido usado.
                estado.pausaAteMs = agoraMs + pausa;
            }
        }
    }

    private static long usadoNoMomento(Estado estado, Momento momento, long inicioMs) {
        Estado.UsoNoMomento uso = estado.momentos.get(momento.id);
        return uso != null && uso.inicioMs == inicioMs ? uso.usadoMs : 0;
    }

    private static Decisao maisLongo(Decisao atual, Decisao nova) {
        return atual == null || nova.liberaEmMs > atual.liberaEmMs ? nova : atual;
    }

    private LocalDateTime local(long ms) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), fuso);
    }

    private long epoca(LocalDateTime data) { return data.atZone(fuso).toInstant().toEpochMilli(); }
}
