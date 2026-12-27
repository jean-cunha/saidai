package io.github.jeancunha.saidai.dados;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.JsonReader;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import io.github.jeancunha.saidai.nucleo.ListaDeSites;
import io.github.jeancunha.saidai.nucleo.Problema;
import io.github.jeancunha.saidai.nucleo.Sorteio;

/** O que vem dentro do app: o banco de problemas e a lista de sites. Leitura demorada. */
public final class Arquivos {

    private static final String VISTOS = "vistos";
    private static ListaDeSites sites;

    private Arquivos() { }

    public static synchronized ListaDeSites sites(Context c) {
        if (sites == null) {
            try (InputStream entrada = c.getAssets().open("adulto.bin")) {
                ByteArrayOutputStream tudo = new ByteArrayOutputStream(entrada.available());
                byte[] bloco = new byte[16 * 1024];
                for (int n; (n = entrada.read(bloco)) > 0; ) tudo.write(bloco, 0, n);
                sites = new ListaDeSites(tudo.toByteArray());
            } catch (IOException e) {
                throw new IllegalStateException("Lista de sites ausente", e);
            }
        }
        return sites;
    }

    public static List<Problema> problemas(Context c) {
        List<Problema> banco = new ArrayList<>();
        try (JsonReader r = new JsonReader(new InputStreamReader(
                c.getAssets().open("problemas.json"), StandardCharsets.UTF_8))) {
            r.beginArray();
            while (r.hasNext()) banco.add(ler(r));
        } catch (IOException e) {
            throw new IllegalStateException("Banco de problemas ausente", e);
        }
        return banco;
    }

    private static Problema ler(JsonReader r) throws IOException {
        String linguagem = null, modelo = null, codigo = null, resposta = null, porque = null, saida = null;
        int nivel = 0;
        List<String> erradas = new ArrayList<>();
        r.beginObject();
        while (r.hasNext()) {
            switch (r.nextName()) {
                case "l": linguagem = r.nextString(); break;
                case "n": nivel = r.nextInt(); break;
                case "m": modelo = r.nextString(); break;
                case "c": codigo = r.nextString(); break;
                case "r": resposta = r.nextString(); break;
                case "e": porque = r.nextString(); break;
                case "s": saida = r.nextString(); break;
                case "o":
                    r.beginArray();
                    while (r.hasNext()) erradas.add(r.nextString());
                    r.endArray();
                    break;
                default: r.skipValue();
            }
        }
        r.endObject();
        return new Problema(linguagem, nivel, modelo, codigo, resposta, porque, erradas, saida);
    }

    /** Um sorteio que continua de onde o último desafio parou. */
    public static Sorteio sorteio(Context c, List<Problema> banco) {
        Set<Integer> ids = new HashSet<>();
        for (String id : prefs(c).getStringSet(VISTOS, Set.of())) ids.add(Integer.parseInt(id));
        return new Sorteio(banco, ids, new Random());
    }

    public static void guardarVistos(Context c, Sorteio sorteio) {
        Set<String> textos = new HashSet<>();
        for (Integer id : sorteio.vistos()) textos.add(String.valueOf(id));
        prefs(c).edit().putStringSet(VISTOS, textos).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("problemas", Context.MODE_PRIVATE);
    }
}
