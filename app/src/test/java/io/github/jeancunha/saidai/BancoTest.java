package io.github.jeancunha.saidai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.jeancunha.saidai.dados.Arquivos;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.nucleo.ListaDeSites;
import io.github.jeancunha.saidai.nucleo.Problema;

/** Confere os arquivos que vão dentro do app. */
@RunWith(RobolectricTestRunner.class)
public class BancoTest {

    private final Application app = ApplicationProvider.getApplicationContext();

    @Test public void bancoDeProblemasInteiro() {
        List<Problema> banco = Arquivos.problemas(app);
        assertTrue(banco.size() > 4000);
        Set<Integer> ids = new HashSet<>();
        Set<String> grupos = new HashSet<>();
        for (Problema p : banco) {
            assertTrue("id repetido: " + p.codigo, ids.add(p.id()));
            assertFalse(p.codigo.contains("«"));
            assertTrue(p.acertou(p.resposta));
            assertEquals(p.multiplaEscolha(), p.codigo.contains("____"));
            if (p.multiplaEscolha()) assertFalse(p.erradas.contains(p.resposta));
            grupos.add(p.linguagem + p.nivel);
        }
        for (String l : Controle.LINGUAGENS) for (int n = 1; n <= 3; n++) assertTrue(grupos.contains(l + n));
    }

    @Test public void listaDeSitesNaoPegaSiteComum() {
        ListaDeSites lista = Arquivos.sites(app);
        for (String adulto : List.of("pornhub.com", "www.xvideos.com", "br.redtube.com", "onlyfans.com")) {
            assertTrue(adulto, lista.adulto(adulto));
        }
        for (String comum : List.of("google.com", "www.google.com.br", "globo.com", "uol.com.br", "github.com",
                "instagram.com", "tiktok.com", "whatsapp.com", "nubank.com.br", "gov.br", "senac.br", "palora.com.br",
                "essex.ac.uk", "mercadolivre.com.br", "youtube.com", "caixa.gov.br", "wikipedia.org")) {
            assertFalse(comum, lista.adulto(comum));
        }
    }
}
