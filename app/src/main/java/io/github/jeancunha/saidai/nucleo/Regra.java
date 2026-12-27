package io.github.jeancunha.saidai.nucleo;

/** O limite escolhido para um aplicativo. */
public final class Regra {

    public enum Modo {
        /** Usa um pouco, fica bloqueado um tempo e recomeça. */
        CICLO,
        /** Uma cota para o dia inteiro. */
        TETO,
        /** Ciclo com teto diário por cima. */
        AMBOS;

        public boolean temCiclo() { return this != TETO; }

        public boolean temTeto() { return this != CICLO; }
    }

    private static final int MINUTOS_ACORDADO = 16 * 60;

    public final String pacote;
    public final String nome;
    public final boolean ativa;
    public final Modo modo;
    public final int usoMin;
    public final int pausaMin;
    public final int tetoMin;

    public Regra(String pacote, String nome, boolean ativa, Modo modo,
                 int usoMin, int pausaMin, int tetoMin) {
        if (usoMin <= 0 || pausaMin <= 0 || tetoMin <= 0) {
            throw new IllegalArgumentException("Os tempos precisam ser maiores que zero");
        }
        this.pacote = pacote;
        this.nome = nome;
        this.ativa = ativa;
        this.modo = modo;
        this.usoMin = usoMin;
        this.pausaMin = pausaMin;
        this.tetoMin = tetoMin;
    }

    public static Regra padrao(String pacote, String nome) {
        return new Regra(pacote, nome, true, Modo.AMBOS, 20, 60, 60);
    }

    /** O máximo que esta regra deixa usar num dia com 16h acordado. */
    public int maximoPorDiaMin() {
        if (!modo.temCiclo()) return tetoMin;
        int volta = usoMin + pausaMin;
        int ciclo = (MINUTOS_ACORDADO / volta) * usoMin
                + Math.min(MINUTOS_ACORDADO % volta, usoMin);
        return modo.temTeto() ? Math.min(ciclo, tetoMin) : ciclo;
    }
}
