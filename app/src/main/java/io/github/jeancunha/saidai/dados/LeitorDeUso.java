package io.github.jeancunha.saidai.dados;

import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;

import java.util.ArrayList;
import java.util.List;

import io.github.jeancunha.saidai.nucleo.Evento;

/** Lê do Android quais telas abriram e fecharam. */
final class LeitorDeUso {

    // MOVE_TO_* têm os mesmos valores de ACTIVITY_RESUMED/PAUSED e existem desde a API 21.
    private static final int ABRIU = 1;
    private static final int SAIU = 2;
    private static final int TELA_APAGOU = 16;
    private static final int DESLIGOU = 26;
    private static final int LIGOU = 27;

    private final UsageStatsManager uso;

    LeitorDeUso(Context contexto) { uso = contexto.getSystemService(UsageStatsManager.class); }

    /** Pergunta e responde na hora que vale; o Android só conhece a do aparelho. */
    List<Evento> ler(long inicioMs, long fimMs) {
        List<Evento> lidos = new ArrayList<>();
        long desvio = Hora.desvio();
        UsageEvents eventos = uso.queryEvents(inicioMs - desvio, fimMs - desvio);
        if (eventos == null) return lidos;
        UsageEvents.Event e = new UsageEvents.Event();
        while (eventos.getNextEvent(e)) {
            Evento.Tipo tipo;
            switch (e.getEventType()) {
                case ABRIU: tipo = Evento.Tipo.ABRIU; break;
                case SAIU: tipo = Evento.Tipo.SAIU; break;
                case TELA_APAGOU: case DESLIGOU: case LIGOU: tipo = Evento.Tipo.TELA_APAGOU; break;
                default: continue;
            }
            lidos.add(new Evento(e.getTimeStamp() + desvio, tipo, e.getPackageName(), e.getClassName()));
        }
        return lidos;
    }
}
