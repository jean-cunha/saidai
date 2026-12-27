package io.github.jeancunha.saidai.nucleo;

/** O veredito sobre um app num instante: pode usar ou não, por quê e até quando. */
public final class Decisao {

    public enum Motivo { LIVRE, FOGUINHO, EXTRA, MOMENTO, TETO, CICLO }

    public static final long SEM_LIMITE = Long.MAX_VALUE;

    public final boolean permitido;
    public final Motivo motivo;
    /** Se permitido, quanto ainda dá para usar. */
    public final long restanteMs;
    /** Se bloqueado, quando libera. */
    public final long liberaEmMs;
    /** Nome do momento responsável, quando houver. */
    public final String momento;

    private Decisao(boolean permitido, Motivo motivo, long restanteMs, long liberaEmMs, String momento) {
        this.permitido = permitido;
        this.motivo = motivo;
        this.restanteMs = restanteMs;
        this.liberaEmMs = liberaEmMs;
        this.momento = momento;
    }

    static Decisao liberar(Motivo motivo, long restanteMs) {
        return new Decisao(true, motivo, restanteMs, 0, null);
    }

    static Decisao bloquear(Motivo motivo, long liberaEmMs, String momento) {
        return new Decisao(false, motivo, 0, liberaEmMs, momento);
    }
}
