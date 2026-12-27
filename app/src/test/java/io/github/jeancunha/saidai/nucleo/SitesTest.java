package io.github.jeancunha.saidai.nucleo;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class SitesTest {

    /** Monta um pacote como o Android entrega: IPv4, UDP e a pergunta de DNS. */
    private static byte[] pacote(String endereco) {
        ByteArrayOutputStream dns = new ByteArrayOutputStream();
        dns.writeBytes(new byte[]{0x12, 0x34, 1, 0, 0, 1, 0, 0, 0, 0, 0, 1});
        for (String parte : endereco.split("\\.")) {
            dns.write(parte.length());
            dns.writeBytes(parte.getBytes(StandardCharsets.US_ASCII));
        }
        dns.writeBytes(new byte[]{0, 0, 1, 0, 1});
        dns.writeBytes(new byte[]{0, 0, 41, 16, 0, 0, 0, 0, 0, 0, 0}); // EDNS
        byte[] d = dns.toByteArray();
        byte[] p = new byte[28 + d.length];
        p[0] = 0x45;
        p[3] = (byte) p.length;
        p[9] = 17;
        System.arraycopy(new byte[]{10, 0, 0, 1, 10, 0, 0, 2}, 0, p, 12, 8);
        p[20] = 0x30;
        p[21] = 0x39;
        p[23] = 53;
        p[25] = (byte) (8 + d.length);
        System.arraycopy(d, 0, p, 28, d.length);
        return p;
    }

    @Test public void leAPerguntaENega() {
        byte[] p = pacote("Www.Exemplo.com");
        PacoteDns pergunta = PacoteDns.ler(p, p.length);
        assertNotNull(pergunta);
        assertEquals("www.exemplo.com", pergunta.endereco);

        byte[] r = pergunta.negar();
        assertArrayEquals(new byte[]{10, 0, 0, 2, 10, 0, 0, 1}, Arrays.copyOfRange(r, 12, 20));
        assertArrayEquals(new byte[]{0, 53, 0x30, 0x39}, Arrays.copyOfRange(r, 20, 24));
        assertArrayEquals(new byte[]{0x12, 0x34, (byte) 0x81, (byte) 0x83, 0, 1, 0, 0, 0, 0, 0, 0},
                Arrays.copyOfRange(r, 28, 40));
        assertEquals(r.length, r[3]);
        int soma = 0;
        for (int i = 0; i < 20; i += 2) soma += (r[i] & 0xFF) << 8 | r[i + 1] & 0xFF;
        assertEquals("soma do cabeçalho IP", 0xFFFF, (soma & 0xFFFF) + (soma >> 16));
    }

    @Test public void pacoteEstranhoNaoDerruba() {
        byte[] p = pacote("a.com");
        for (int n = 0; n < p.length - 11; n++) assertNull("tamanho " + n, PacoteDns.ler(p, Math.min(n, 27)));
        java.util.Random sorte = new java.util.Random(7);
        for (int i = 0; i < 20_000; i++) {
            byte[] q = p.clone();
            for (int k = 0; k < 4; k++) q[sorte.nextInt(q.length)] = (byte) sorte.nextInt();
            PacoteDns lido = PacoteDns.ler(q, sorte.nextInt(q.length + 1));
            if (lido != null) lido.negar();
        }
        p[9] = 6; // TCP
        assertNull(PacoteDns.ler(p, p.length));
    }

    @Test public void limpaOQueFoiDigitado() {
        assertEquals("site.com", ListaDeSites.limpar(" https://www.Site.com/pagina?x=1 "));
        assertEquals("site.com.br", ListaDeSites.limpar("m.site.com.br:8080"));
        assertEquals("m.com", ListaDeSites.limpar("m.com"));
        for (String ruim : List.of("", "site", "com espaço.com", "..", "http://", "-a.com", "1.2.3.4")) {
            assertNull(ruim, ListaDeSites.limpar(ruim));
        }
    }

    @Test public void subdominioEntraMasNomeParecidoNao() {
        assertTrue(ListaDeSites.pertence("a.b.x.com", List.of("x.com")));
        assertFalse(ListaDeSites.pertence("netflix.com", List.of("x.com")));
    }
}
