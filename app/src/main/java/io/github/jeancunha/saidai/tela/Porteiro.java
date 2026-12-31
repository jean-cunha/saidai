package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.os.SystemClock;

import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.nucleo.Motor;

/** Impede que mudar as regras seja o caminho fácil para escapar de um bloqueio. */
final class Porteiro {

    private static long liberadoAte;

    private Porteiro() { }

    static void liberar() { liberadoAte = SystemClock.elapsedRealtime() + 5 * Motor.MINUTO; }

    /** Afrouxar o bloqueio de sites sempre custa um desafio, porque ele vale o tempo todo. */
    static boolean exigir(Context c, Runnable mudanca) {
        boolean livre = SystemClock.elapsedRealtime() < liberadoAte;
        if (livre) mudanca.run(); else c.startActivity(DesafioActivity.paraAjustes(c));
        return livre;
    }

    /** Executa a mudança, ou abre o desafio se houver algo bloqueado. */
    static boolean pedir(Context c, Runnable mudanca) {
        boolean livre = SystemClock.elapsedRealtime() < liberadoAte
                || !Controle.de(c).algoBloqueado(Hora.agora());
        if (livre) mudanca.run(); else c.startActivity(DesafioActivity.paraAjustes(c));
        return livre;
    }
}
