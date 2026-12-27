package io.github.jeancunha.saidai.nucleo;

/** Uma mudança de tela contada pelo Android. */
public final class Evento {

    public enum Tipo { ABRIU, SAIU, TELA_APAGOU }

    public final long tempoMs;
    public final Tipo tipo;
    public final String pacote;
    public final String tela;

    public Evento(long tempoMs, Tipo tipo, String pacote, String tela) {
        this.tempoMs = tempoMs;
        this.tipo = tipo;
        this.pacote = pacote;
        this.tela = tela;
    }

    String chave() { return tempoMs + "|" + tipo + "|" + pacote + "|" + tela; }
}
