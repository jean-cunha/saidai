package io.github.jeancunha.saidai.nucleo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public class MotorTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final String TIKTOK = "com.zhiliaoapp.musically";
    private static final String INSTAGRAM = "com.instagram.android";
    private static final long MIN = Motor.MINUTO;

    private final Motor motor = new Motor(FUSO);
    private final Estado estado = new Estado();
    private final List<Momento> momentos = new ArrayList<>();
    private Foguinho foguinho = new Foguinho(true, Foguinho.INICIO_PADRAO);

    /** 28/12/2026 é uma segunda-feira. */
    private static long as(int dia, int hora, int minuto) {
        return LocalDateTime.of(2026, 12, dia, hora, minuto).atZone(FUSO).toInstant().toEpochMilli();
    }

    private static Regra regra(String pacote, Regra.Modo modo, int uso, int pausa, int teto) {
        return new Regra(pacote, "App", true, modo, uso, pausa, teto);
    }

    private void usar(Regra regra, long inicio, int minutos) {
        for (int i = 0; i < minutos; i++) {
            motor.registrarUso(regra, estado, momentos, foguinho, inicio + i * MIN, MIN);
        }
    }

    private Decisao ver(Regra regra, long quando) {
        return motor.avaliar(regra, estado, momentos, foguinho, quando);
    }

    @Test public void cicloBloqueiaDepoisDoUsoELiberaDepoisDaPausa() {
        Regra r = regra(INSTAGRAM, Regra.Modo.CICLO, 20, 60, 60);
        usar(r, as(28, 10, 0), 19);
        assertEquals(MIN, ver(r, as(28, 10, 19)).restanteMs);
        usar(r, as(28, 10, 19), 1);

        Decisao d = ver(r, as(28, 10, 20));
        assertFalse(d.permitido);
        assertEquals(Decisao.Motivo.CICLO, d.motivo);
        assertEquals(as(28, 11, 20), d.liberaEmMs);
        assertFalse(ver(r, as(28, 11, 19)).permitido);

        d = ver(r, as(28, 11, 20));
        assertTrue(d.permitido);
        assertEquals(20 * MIN, d.restanteMs);
    }

    @Test public void descansarPorContaPropriaRenovaOCiclo() {
        Regra r = regra(INSTAGRAM, Regra.Modo.CICLO, 20, 60, 60);
        usar(r, as(28, 10, 0), 15);
        assertEquals(5 * MIN, ver(r, as(28, 11, 14)).restanteMs);
        assertEquals(20 * MIN, ver(r, as(28, 11, 15)).restanteMs);
    }

    @Test public void tetoBloqueiaAteMeiaNoite() {
        Regra r = regra(INSTAGRAM, Regra.Modo.TETO, 20, 60, 30);
        usar(r, as(28, 10, 0), 30);
        Decisao d = ver(r, as(28, 15, 0));
        assertEquals(Decisao.Motivo.TETO, d.motivo);
        assertEquals(as(29, 0, 0), d.liberaEmMs);
        assertTrue(ver(r, as(29, 0, 0)).permitido);
    }

    @Test public void osDoisJuntosValemPeloQueDemoraMais() {
        Regra r = regra(INSTAGRAM, Regra.Modo.AMBOS, 20, 60, 40);
        usar(r, as(28, 10, 0), 20);
        assertEquals(Decisao.Motivo.CICLO, ver(r, as(28, 10, 20)).motivo);
        usar(r, as(28, 12, 0), 20);
        assertEquals(Decisao.Motivo.TETO, ver(r, as(28, 12, 20)).motivo);
    }

    @Test public void foguinhoAbreOTikTokMesmoComTudoEstourado() {
        momentos.add(new Momento("noite", "À noite", true, 22 * 60, 6 * 60, Momento.TODOS_OS_DIAS, 0));
        Regra r = regra(TIKTOK, Regra.Modo.AMBOS, 20, 60, 20);
        usar(r, as(28, 10, 0), 20);

        assertFalse(ver(r, as(28, 23, 49)).permitido);
        Decisao d = ver(r, as(28, 23, 50));
        assertTrue(d.permitido);
        assertEquals(Decisao.Motivo.FOGUINHO, d.motivo);
        assertEquals(10 * MIN, d.restanteMs);
        assertTrue(ver(r, as(28, 23, 59)).permitido);
        assertFalse(ver(r, as(29, 0, 0)).permitido);
    }

    @Test public void foguinhoNaoGastaACotaMasApareceNoHistorico() {
        Regra r = regra(TIKTOK, Regra.Modo.AMBOS, 5, 60, 20);
        usar(r, as(28, 23, 50), 10);
        assertEquals(0, estado.cotaMs);
        assertEquals(0, estado.pausaAteMs);
        assertEquals(10 * MIN, estado.totalNoDia(java.time.LocalDate.of(2026, 12, 28).toEpochDay()));
    }

    @Test public void foguinhoSoValeParaOTikTok() {
        Regra r = regra(INSTAGRAM, Regra.Modo.TETO, 20, 60, 10);
        usar(r, as(28, 10, 0), 10);
        assertFalse(ver(r, as(28, 23, 55)).permitido);
        foguinho = new Foguinho(false, Foguinho.INICIO_PADRAO);
        Regra t = regra(TIKTOK, Regra.Modo.TETO, 20, 60, 10);
        assertFalse(ver(t, as(28, 23, 55)).permitido);
    }

    @Test public void momentoBloqueiaSoNoHorarioENosDiasEscolhidos() {
        momentos.add(new Momento("m", "Ao acordar", true, 6 * 60, 8 * 60, 0b0000001, 0));
        Regra r = regra(INSTAGRAM, Regra.Modo.TETO, 20, 60, 60);
        assertTrue(ver(r, as(28, 5, 59)).permitido);
        Decisao d = ver(r, as(28, 6, 0));
        assertEquals(Decisao.Motivo.MOMENTO, d.motivo);
        assertEquals("Ao acordar", d.momento);
        assertEquals(as(28, 8, 0), d.liberaEmMs);
        assertTrue(ver(r, as(28, 8, 0)).permitido);
        assertTrue(ver(r, as(29, 7, 0)).permitido);
    }

    @Test public void momentoComLimiteLiberaSoOsMinutosDele() {
        momentos.add(new Momento("p", "Pausa", true, 12 * 60, 13 * 60, Momento.TODOS_OS_DIAS, 10));
        Regra r = regra(INSTAGRAM, Regra.Modo.TETO, 20, 60, 60);
        assertEquals(10 * MIN, ver(r, as(28, 12, 0)).restanteMs);
        usar(r, as(28, 12, 0), 10);
        assertFalse(ver(r, as(28, 12, 10)).permitido);
        assertEquals(50 * MIN, ver(r, as(28, 13, 0)).restanteMs);
        assertEquals(10 * MIN, ver(r, as(29, 12, 0)).restanteMs);
    }

    @Test public void momentoQueViraODiaContaPeloDiaEmQueComecou() {
        momentos.add(new Momento("n", "À noite", true, 22 * 60, 6 * 60, 0b0000001, 0));
        Regra r = regra(INSTAGRAM, Regra.Modo.TETO, 20, 60, 60);
        assertFalse(ver(r, as(28, 23, 0)).permitido);
        assertFalse(ver(r, as(29, 5, 59)).permitido);
        assertTrue(ver(r, as(29, 6, 0)).permitido);
        assertTrue(ver(r, as(29, 23, 0)).permitido);
    }

    @Test public void furarDaCincoMinutosEFicaMaisCaro() {
        Regra r = regra(INSTAGRAM, Regra.Modo.TETO, 20, 60, 10);
        usar(r, as(28, 10, 0), 10);
        assertEquals(2 * MIN, Desafio.esperaMs(estado.furos));
        Desafio.cumprir(estado);
        Decisao d = ver(r, as(28, 10, 15));
        assertEquals(Decisao.Motivo.EXTRA, d.motivo);
        usar(r, as(28, 10, 15), 5);
        assertFalse(ver(r, as(28, 10, 20)).permitido);
        assertEquals(4 * MIN, Desafio.esperaMs(estado.furos));
        Desafio.cumprir(estado);
        Desafio.cumprir(estado);
        assertFalse(Desafio.disponivel(estado));
        ver(r, as(29, 9, 0));
        assertTrue(Desafio.disponivel(estado));
    }

    @Test public void voltarORelogioNaoDevolveACota() {
        Regra r = regra(INSTAGRAM, Regra.Modo.TETO, 20, 60, 10);
        usar(r, as(28, 10, 0), 10);
        assertFalse(ver(r, as(27, 10, 0)).permitido);
        assertFalse(ver(r, as(27, 12, 0)).permitido);
    }

    @Test public void diminuirOLimiteNoMeioDoCicloBloqueia() {
        usar(regra(INSTAGRAM, Regra.Modo.CICLO, 20, 60, 60), as(28, 10, 0), 15);
        assertFalse(ver(regra(INSTAGRAM, Regra.Modo.CICLO, 10, 30, 60), as(28, 10, 15)).permitido);
    }

    @Test public void regraDesligadaNaoBloqueiaNemGastaCota() {
        Regra r = new Regra(INSTAGRAM, "App", false, Regra.Modo.TETO, 5, 5, 5);
        usar(r, as(28, 10, 0), 30);
        assertTrue(ver(r, as(28, 10, 30)).permitido);
        assertEquals(0, estado.cotaMs);
    }

    @Test public void maximoPorDiaMostraQueSoOCicloEPouco() {
        assertEquals(240, regra(INSTAGRAM, Regra.Modo.CICLO, 20, 60, 60).maximoPorDiaMin());
        assertEquals(60, regra(INSTAGRAM, Regra.Modo.AMBOS, 20, 60, 60).maximoPorDiaMin());
    }
}
