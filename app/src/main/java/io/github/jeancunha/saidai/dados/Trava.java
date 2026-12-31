package io.github.jeancunha.saidai.dados;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.function.Consumer;

import io.github.jeancunha.saidai.nucleo.Tranca;

/** Guarda a {@link Tranca} no aparelho. Cada mudança é gravada na hora. */
public final class Trava {

    private static Trava instancia;

    private final SharedPreferences prefs;
    private final Tranca tranca = new Tranca();

    public static synchronized Trava de(Context c) {
        if (instancia == null) instancia = new Trava(c.getApplicationContext());
        return instancia;
    }

    private Trava(Context c) {
        prefs = c.getSharedPreferences("trava", Context.MODE_PRIVATE);
        tranca.ligada = prefs.getBoolean("ligada", false);
        tranca.senha = prefs.getString("senha", null);
        tranca.pedidoEm = prefs.getLong("pedidoEm", 0);
        tranca.erros = prefs.getInt("erros", 0);
        tranca.castigoAte = prefs.getLong("castigoAte", 0);
    }

    public synchronized Tranca.Situacao situacao() { return tranca.situacao(Hora.agora()); }

    /** Com a espera cumprida, a pessoa já pode sair; o guarda não atrapalha mais. */
    public boolean vigiando() {
        Tranca.Situacao s = situacao();
        return s == Tranca.Situacao.LIGADA || s == Tranca.Situacao.ESPERANDO;
    }

    public synchronized boolean temSenha() { return tranca.senha != null; }

    public synchronized int esperaHoras() { return tranca.esperaHoras(); }

    public synchronized long prontaEm() { return tranca.prontaEm(); }

    public synchronized long castigoAte() { return tranca.castigoAte; }

    public void ligar(String senha) { mudar(t -> t.ligar(senha)); }

    public void pedir() { mudar(t -> t.pedir(Hora.agora())); }

    public void desistir() { mudar(Tranca::desistir); }

    public boolean abrirComSenha(String senha) {
        boolean[] abriu = new boolean[1];
        mudar(t -> abriu[0] = t.abrirComSenha(senha, Hora.agora()));
        return abriu[0];
    }

    public boolean abrirDepoisDaEspera() {
        boolean[] abriu = new boolean[1];
        mudar(t -> abriu[0] = t.abrirDepoisDaEspera(Hora.agora()));
        return abriu[0];
    }

    private synchronized void mudar(Consumer<Tranca> mudanca) {
        mudanca.accept(tranca);
        prefs.edit().putBoolean("ligada", tranca.ligada).putString("senha", tranca.senha)
                .putLong("pedidoEm", tranca.pedidoEm).putInt("erros", tranca.erros)
                .putLong("castigoAte", tranca.castigoAte).apply();
    }
}
