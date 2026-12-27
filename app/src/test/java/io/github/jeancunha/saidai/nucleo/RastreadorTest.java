package io.github.jeancunha.saidai.nucleo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RastreadorTest {

    private final Map<String, Long> uso = new HashMap<>();
    private final Rastreador rastreador = new Rastreador(0);

    private static Evento abriu(long t, String app, String tela) {
        return new Evento(t, Evento.Tipo.ABRIU, app, tela);
    }

    private static Evento saiu(long t, String app, String tela) {
        return new Evento(t, Evento.Tipo.SAIU, app, tela);
    }

    private void avancar(long agora, Evento... eventos) {
        rastreador.avancar(List.of(eventos), agora, (p, i, d) -> uso.merge(p, d, Long::sum));
    }

    @Test public void contaPeloHorarioDosEventos() {
        avancar(60_000, abriu(10_000, "a", "x"), saiu(37_500, "a", "x"));
        assertEquals(27_500L, (long) uso.get("a"));
        assertTrue(rastreador.naFrente().isEmpty());
    }

    @Test public void eventoLidoDuasVezesContaUma() {
        avancar(12_000, abriu(10_000, "a", "x"));
        avancar(14_000, abriu(10_000, "a", "x"), saiu(13_000, "a", "x"));
        avancar(16_000, saiu(13_000, "a", "x"));
        assertEquals(3_000L, (long) uso.get("a"));
    }

    @Test public void trocarDeTelaDentroDoAppNaoPara() {
        avancar(30_000, abriu(0, "a", "x"), saiu(10_000, "a", "x"), abriu(10_000, "a", "y"));
        assertEquals(30_000L, (long) uso.get("a"));
    }

    @Test public void telaApagadaPara() {
        avancar(60_000, abriu(0, "a", "x"), new Evento(20_000, Evento.Tipo.TELA_APAGOU, "android", ""));
        assertEquals(20_000L, (long) uso.get("a"));
    }

    @Test public void telaDivididaContaOsDois() {
        avancar(10_000, abriu(0, "a", "x"), abriu(4_000, "b", "y"));
        assertEquals(10_000L, (long) uso.get("a"));
        assertEquals(6_000L, (long) uso.get("b"));
    }

    @Test public void servicoQueVoltaRecuperaOTempoPerdido() {
        Rastreador novo = new Rastreador(100_000);
        novo.reconstruir(List.of(abriu(90_000, "a", "x")));
        novo.avancar(List.of(saiu(160_000, "a", "x")), 200_000, (p, i, d) -> uso.merge(p, d, Long::sum));
        assertEquals(60_000L, (long) uso.get("a"));
    }
}
