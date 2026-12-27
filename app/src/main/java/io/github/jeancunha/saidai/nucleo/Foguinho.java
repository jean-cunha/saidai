package io.github.jeancunha.saidai.nucleo;

import java.time.LocalDateTime;
import java.util.Set;

/** A janela diária que libera o TikTok, aconteça o que acontecer, para acender o foguinho. */
public final class Foguinho {

    public static final int DURACAO_MIN = 10;
    public static final int INICIO_PADRAO = 23 * 60 + 50;

    private static final Set<String> TIKTOK = Set.of(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.zhiliaoapp.musically.go");

    private final Momento janela;

    public Foguinho(boolean ativo, int inicioMin) {
        janela = new Momento("foguinho", "Foguinho", ativo, inicioMin,
                inicioMin + DURACAO_MIN, Momento.TODOS_OS_DIAS, 0);
    }

    public boolean ativo() { return janela.ativo; }

    public int inicioMin() { return janela.inicioMin; }

    public int fimMin() { return janela.fimMin; }

    public static boolean ehTikTok(String pacote) { return TIKTOK.contains(pacote); }

    /** O fim da janela em andamento para este app, ou null se ela não vale agora. */
    LocalDateTime fimSeValendo(String pacote, LocalDateTime agora) {
        if (!ehTikTok(pacote)) return null;
        LocalDateTime inicio = janela.inicioEmAndamento(agora);
        return inicio == null ? null : inicio.plusMinutes(DURACAO_MIN);
    }
}
