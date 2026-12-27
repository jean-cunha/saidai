package io.github.jeancunha.saidai.nucleo;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reconhece endereços: adultos, dos apps vigiados e atalhos que driblariam o filtro. */
public final class ListaDeSites {

    /** Trechos que praticamente só aparecem em site adulto e pegam o que a lista ainda não tem. */
    private static final List<String> TRECHOS = List.of("porn", "xvideo", "xnxx", "hentai", "redtube", "xhamster");

    private static final Map<String, List<String>> SITES_DOS_APPS = Map.ofEntries(
            Map.entry("com.instagram.android", List.of("instagram.com")),
            Map.entry("com.instagram.lite", List.of("instagram.com")),
            Map.entry("com.zhiliaoapp.musically", List.of("tiktok.com")),
            Map.entry("com.zhiliaoapp.musically.go", List.of("tiktok.com")),
            Map.entry("com.ss.android.ugc.trill", List.of("tiktok.com")),
            Map.entry("com.google.android.youtube", List.of("youtube.com", "youtu.be")),
            Map.entry("com.facebook.katana", List.of("facebook.com", "fb.com", "fb.watch")),
            Map.entry("com.facebook.lite", List.of("facebook.com", "fb.com", "fb.watch")),
            Map.entry("com.twitter.android", List.of("x.com", "twitter.com")),
            Map.entry("com.instagram.barcelona", List.of("threads.com", "threads.net")),
            Map.entry("com.reddit.frontpage", List.of("reddit.com", "redd.it")),
            Map.entry("com.kwai.video", List.of("kwai.com")),
            Map.entry("com.pinterest", List.of("pinterest.com", "pin.it")),
            Map.entry("tv.twitch.android.app", List.of("twitch.tv")),
            Map.entry("com.netflix.mediaclient", List.of("netflix.com")));

    /**
     * Servidores de DNS criptografado. Sem eles, o navegador volta a usar o DNS do celular, que
     * passa pelo filtro. O primeiro é o sinal oficial do Firefox para isso.
     */
    private static final List<String> DNS_POR_FORA = List.of("use-application-dns.net", "dns.google",
            "cloudflare-dns.com", "one.one.one.one", "dns.quad9.net", "doh.opendns.com", "dns.nextdns.io",
            "doh.cleanbrowsing.org", "dns.adguard-dns.com", "dns.adguard.com", "doh.dns.sb", "dns.sb");

    private final long[] adultos;

    /** @param arquivo números de 64 bits em ordem crescente, um por domínio. */
    public ListaDeSites(byte[] arquivo) {
        adultos = new long[arquivo.length / Long.BYTES];
        ByteBuffer.wrap(arquivo).asLongBuffer().get(adultos);
    }

    public boolean adulto(String endereco) {
        for (String trecho : TRECHOS) if (endereco.contains(trecho)) return true;
        for (String parte = endereco; parte.indexOf('.') > 0; parte = parte.substring(parte.indexOf('.') + 1)) {
            if (Arrays.binarySearch(adultos, numero(parte)) >= 0) return true;
        }
        return false;
    }

    public static boolean dnsPorFora(String endereco) { return pertence(endereco, DNS_POR_FORA); }

    public static List<String> sitesDoApp(String pacote) {
        return SITES_DOS_APPS.getOrDefault(pacote, List.of());
    }

    /** Verdadeiro para o próprio site e para qualquer subdomínio dele. */
    public static boolean pertence(String endereco, Collection<String> sites) {
        for (String site : sites) {
            if (endereco.equals(site) || endereco.endsWith("." + site)) return true;
        }
        return false;
    }

    /** "https://www.Site.com/pagina" vira "site.com". Devolve null se não for um endereço. */
    public static String limpar(String digitado) {
        String s = digitado.trim().toLowerCase(Locale.ROOT).replaceFirst("^[a-z]+://", "")
                .replaceFirst("[/?#:].*$", "").replaceFirst("^(www|m)\\.(?=.*\\.)", "");
        return s.length() <= 253 && s.matches("([a-z0-9]([a-z0-9-]*[a-z0-9])?\\.)+[a-z][a-z0-9-]*[a-z0-9]")
                ? s : null;
    }

    static long numero(String dominio) {
        long h = 0xCBF29CE484222325L;
        for (byte b : dominio.getBytes(StandardCharsets.UTF_8)) h = (h ^ (b & 0xFF)) * 0x100000001B3L;
        return h;
    }
}
