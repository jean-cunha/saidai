package io.github.jeancunha.saidai.dados;

import android.os.Build;
import android.os.SystemClock;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * A hora que vale para as regras.
 *
 * <p>Adiantar a data do celular renovaria a cota. Por isso, quando o Android 13 ou mais novo sabe a
 * hora da rede e ela não bate com a do aparelho, vale a da rede.
 */
public final class Hora {

    /** Diferenças pequenas são normais e não valem a troca. */
    private static final long TOLERANCIA_MS = 5 * 60_000;
    private static final long VALIDADE_MS = 10 * 60_000;

    private static long redeMs;
    private static long lidaEm = -VALIDADE_MS;

    private Hora() { }

    public static long agora() { return System.currentTimeMillis() + desvio(); }

    public static LocalDate hoje() {
        return Instant.ofEpochMilli(agora()).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Quanto somar à hora do aparelho para chegar à hora que vale. */
    static synchronized long desvio() {
        if (Build.VERSION.SDK_INT < 33) return 0;
        long ligadoHa = SystemClock.elapsedRealtime();
        if (redeMs == 0 || ligadoHa - lidaEm >= VALIDADE_MS) {
            try {
                redeMs = SystemClock.currentNetworkTimeClock().millis();
                lidaEm = ligadoHa;
            } catch (DateTimeException e) {
                // Sem hora da rede desde que ligou; o que já se sabia continua valendo.
                if (redeMs == 0) return 0;
            }
        }
        return escolher(redeMs + ligadoHa - lidaEm, System.currentTimeMillis());
    }

    static long escolher(long rede, long aparelho) {
        long diferenca = rede - aparelho;
        return Math.abs(diferenca) > TOLERANCIA_MS ? diferenca : 0;
    }
}
