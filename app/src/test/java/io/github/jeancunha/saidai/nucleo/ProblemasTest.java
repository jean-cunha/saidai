package io.github.jeancunha.saidai.nucleo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class ProblemasTest {

    private static Problema p(String linguagem, String modelo, int n, String resposta) {
        return new Problema(linguagem, 1, modelo, "codigo " + modelo + n, resposta, "", List.of(), null);
    }

    @Test public void aceitaRespostaCertaEscritaDeOutroJeito() {
        assertTrue(p("Java", "m", 1, "[1, 2, 3]").acertou(" [1,2, 3 ] "));
        assertTrue(p("Java", "m", 1, "abc").acertou("\"abc\""));
        assertTrue(p("Python", "m", 1, "True 2").acertou("true 2"));
        assertTrue(p("C", "m", 1, "3 4").acertou("3  4"));
    }

    @Test public void naoAceitaRespostaParecida() {
        assertFalse(p("Java", "m", 1, "aBc").acertou("abc"));
        assertFalse(p("Java", "m", 1, "3 4").acertou("34"));
        assertFalse(p("Java", "m", 1, "-4").acertou("4"));
        assertFalse(p("Java", "m", 1, "true").acertou("false"));
    }

    @Test public void naoRepeteAteAcabarEDepoisRecomeca() {
        List<Problema> banco = new ArrayList<>();
        for (int m = 0; m < 20; m++) for (int n = 0; n < 5; n++) banco.add(p("Java", "m" + m, n, "1"));
        banco.add(p("C", "fora", 1, "1"));
        Sorteio sorteio = new Sorteio(banco, new HashSet<>(), new Random(1));
        Set<Integer> mostrados = new HashSet<>();
        String anterior = "";
        for (int i = 0; i < 100; i++) {
            Problema escolhido = sorteio.proximo(Set.of("Java"), 1);
            assertEquals("Java", escolhido.linguagem);
            assertTrue("repetiu na vez " + i, mostrados.add(escolhido.id()));
            if (i < 60) assertNotEquals(anterior, escolhido.modelo);
            anterior = escolhido.modelo;
        }
        assertFalse(mostrados.add(sorteio.proximo(Set.of("Java"), 1).id()));
    }
}
