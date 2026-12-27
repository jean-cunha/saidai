package io.github.jeancunha.saidai.nucleo;

import java.util.Arrays;
import java.util.Locale;

/** Uma pergunta de DNS tirada de um pacote IPv4/UDP, e as respostas para ela. */
public final class PacoteDns {

    private static final int UDP = 17;
    private static final int PORTA_DNS = 53;
    private static final int CABECALHO_DNS = 12;
    private static final int NAO_EXISTE = 3;

    /** O conteúdo DNS, pronto para ser encaminhado. */
    public final byte[] pergunta;
    public final String endereco;

    private final byte[] origem;
    private final byte[] destino;
    private final int portaDeOrigem;
    private final int fimDaQuestao;

    private PacoteDns(byte[] pergunta, String endereco, int fimDaQuestao,
                      byte[] origem, byte[] destino, int portaDeOrigem) {
        this.pergunta = pergunta;
        this.endereco = endereco;
        this.fimDaQuestao = fimDaQuestao;
        this.origem = origem;
        this.destino = destino;
        this.portaDeOrigem = portaDeOrigem;
    }

    /** Lê o pacote, ou devolve null se não for uma pergunta de DNS inteira e bem formada. */
    public static PacoteDns ler(byte[] p, int tamanho) {
        if (tamanho < 28 || p[0] >> 4 != 4) return null;
        int ip = (p[0] & 0xF) * 4;
        boolean fragmentado = (dois(p, 6) & 0x3FFF) != 0;
        if (ip < 20 || tamanho < ip + 8 + CABECALHO_DNS || p[9] != UDP || fragmentado
                || dois(p, ip + 2) != PORTA_DNS) {
            return null;
        }
        int fim = Math.min(tamanho, ip + dois(p, ip + 4));
        if (fim < ip + 8 + CABECALHO_DNS) return null;
        byte[] dns = Arrays.copyOfRange(p, ip + 8, fim);
        boolean resposta = (dns[2] & 0x80) != 0;
        if (resposta || dois(dns, 4) != 1) return null;

        StringBuilder nome = new StringBuilder();
        int i = CABECALHO_DNS;
        while (i < dns.length && dns[i] != 0) {
            int letras = dns[i] & 0xFF;
            if (letras > 63 || i + letras >= dns.length) return null;
            if (nome.length() > 0) nome.append('.');
            for (int k = 1; k <= letras; k++) nome.append((char) (dns[i + k] & 0xFF));
            i += letras + 1;
        }
        if (i + 5 > dns.length) return null;
        return new PacoteDns(dns, nome.toString().toLowerCase(Locale.ROOT), i + 5,
                Arrays.copyOfRange(p, 12, 16), Arrays.copyOfRange(p, 16, 20), dois(p, ip));
    }

    /** O pacote que diz que o endereço não existe. */
    public byte[] negar() {
        byte[] dns = Arrays.copyOf(pergunta, fimDaQuestao);
        dns[2] = (byte) (dns[2] & 0x01 | 0x80);
        dns[3] = (byte) (0x80 | NAO_EXISTE);
        Arrays.fill(dns, 6, CABECALHO_DNS, (byte) 0);
        return responder(dns, dns.length);
    }

    /** Embrulha a resposta do servidor de volta para quem perguntou. */
    public byte[] responder(byte[] dns, int tamanho) {
        int total = 28 + tamanho;
        byte[] p = new byte[total];
        p[0] = 0x45;
        gravar(p, 2, total);
        p[6] = 0x40;
        p[8] = 64;
        p[9] = UDP;
        System.arraycopy(destino, 0, p, 12, 4);
        System.arraycopy(origem, 0, p, 16, 4);
        gravar(p, 10, somaDoCabecalho(p));
        gravar(p, 20, PORTA_DNS);
        gravar(p, 22, portaDeOrigem);
        gravar(p, 24, 8 + tamanho);
        // Soma do UDP em zero significa "não calculada", o que o IPv4 permite.
        System.arraycopy(dns, 0, p, 28, tamanho);
        return p;
    }

    private static int somaDoCabecalho(byte[] p) {
        int soma = 0;
        for (int i = 0; i < 20; i += 2) soma += dois(p, i);
        while (soma >> 16 != 0) soma = (soma & 0xFFFF) + (soma >> 16);
        return ~soma & 0xFFFF;
    }

    private static int dois(byte[] p, int i) { return (p[i] & 0xFF) << 8 | p[i + 1] & 0xFF; }

    private static void gravar(byte[] p, int i, int valor) {
        p[i] = (byte) (valor >> 8);
        p[i + 1] = (byte) valor;
    }
}
