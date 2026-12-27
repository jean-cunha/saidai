package io.github.jeancunha.saidai.tela;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Locale;

/** Escreve tempos do jeito que se fala: "1h 05min", "23h50". */
public final class Tempo {

    private static final Locale BR = Locale.forLanguageTag("pt-BR");

    private Tempo() { }

    public static String minutos(long total) {
        long h = total / 60;
        long m = total % 60;
        if (h == 0) return m + " min";
        return m == 0 ? h + "h" : String.format(BR, "%dh %02dmin", h, m);
    }

    /** Tempo já usado: arredonda para baixo. */
    public static String usado(long ms) { return minutos(ms / 60_000); }

    /** Tempo que falta: arredonda para cima e mostra segundos no último minuto. */
    public static String restante(long ms) {
        return ms < 60_000 ? Math.max(0, (ms + 999) / 1000) + " s" : minutos((ms + 59_999) / 60_000);
    }

    /** "04:59" ou "1:04:59". */
    public static String contagem(long ms) {
        long s = Math.max(0, (ms + 999) / 1000);
        return s >= 3600 ? String.format(BR, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format(BR, "%02d:%02d", s / 60, s % 60);
    }

    /** Minutos desde a meia-noite viram "23h50". */
    public static String hora(int minutos) {
        return String.format(BR, "%dh%02d", minutos / 60, minutos % 60);
    }

    public static String hora(long epocaMs) {
        ZonedDateTime z = Instant.ofEpochMilli(epocaMs).atZone(ZoneId.systemDefault());
        return hora(z.getHour() * 60 + z.getMinute());
    }
}
