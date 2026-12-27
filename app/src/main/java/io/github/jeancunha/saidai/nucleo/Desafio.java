package io.github.jeancunha.saidai.nucleo;

import java.util.Random;

/** O preço para furar um bloqueio. Fica mais caro a cada vez e acaba depois de três no dia. */
public final class Desafio {

    public static final int MAXIMO_POR_DIA = 3;
    public static final int EXTRA_MIN = 5;

    public static final class Conta {
        public final String texto;
        public final int resposta;

        Conta(String texto, int resposta) {
            this.texto = texto;
            this.resposta = resposta;
        }
    }

    private Desafio() { }

    public static boolean disponivel(Estado estado) { return estado.furos < MAXIMO_POR_DIA; }

    /** 2, 4 e 8 minutos. */
    public static long esperaMs(int furos) { return (2L << furos) * Motor.MINUTO; }

    /** 2, 3 e 4 problemas de programação. */
    public static int problemas(int furos) { return furos + 2; }

    /** Os problemas também ficam mais difíceis: níveis 1, 2 e 3. */
    public static int nivel(int furos) { return Math.min(3, furos + 1); }

    /** 5, 10 e 15 contas. */
    public static int contas(int furos) { return 5 * (furos + 1); }

    public static void cumprir(Estado estado) {
        if (!disponivel(estado)) throw new IllegalStateException("Os furos de hoje acabaram");
        estado.furos++;
        estado.extraMs += EXTRA_MIN * Motor.MINUTO;
    }

    public static Conta sortear(Random sorte) {
        if (sorte.nextBoolean()) {
            int a = 13 + sorte.nextInt(77);
            int b = 13 + sorte.nextInt(77);
            return new Conta(a + " + " + b, a + b);
        }
        int a = 12 + sorte.nextInt(18);
        int b = 3 + sorte.nextInt(7);
        return new Conta(a + " × " + b, a * b);
    }
}
