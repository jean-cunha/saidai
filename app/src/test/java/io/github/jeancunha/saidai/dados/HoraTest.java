package io.github.jeancunha.saidai.dados;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HoraTest {

    private static final long DIA = 24 * 3_600_000L;
    private static final long REDE = 20_000 * DIA;

    @Test public void adiantarADataNaoAdianta() {
        assertEquals(-DIA, Hora.escolher(REDE, REDE + DIA));
        assertEquals(DIA, Hora.escolher(REDE, REDE - DIA));
    }

    @Test public void diferencaPequenaFicaComOAparelho() {
        assertEquals(0, Hora.escolher(REDE, REDE + 90_000));
    }
}
