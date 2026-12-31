package io.github.jeancunha.saidai.dados;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.nucleo.Estado;
import io.github.jeancunha.saidai.nucleo.Foguinho;
import io.github.jeancunha.saidai.nucleo.Momento;
import io.github.jeancunha.saidai.nucleo.Regra;

/** Guarda regras e uso no próprio aparelho, em JSON. */
final class Repositorio {

    /**
     * Até a 0.3.0 a chave era "linguagens" e todas vinham marcadas, então tocar em Java o tirava da
     * lista. Com o nome novo, essas escolhas trocadas são esquecidas e todos começam só com Java.
     */
    private static final String LINGUAGENS = "linguagensEscolhidas";

    final Map<String, Regra> regras = new LinkedHashMap<>();
    final List<Momento> momentos = new ArrayList<>();
    final Map<String, Estado> estados = new LinkedHashMap<>();
    Foguinho foguinho = new Foguinho(true, Foguinho.INICIO_PADRAO);
    OpcoesDeSites sites = OpcoesDeSites.padrao();
    /** Linguagens que podem aparecer nos problemas de programação. */
    Set<String> linguagens = new LinkedHashSet<>(List.of("Java"));
    /** Até quando o uso já foi contado. */
    long contadoAteMs;

    private final SharedPreferences prefs;

    Repositorio(Context contexto) {
        prefs = contexto.getSharedPreferences("saidai", Context.MODE_PRIVATE);
        try {
            String config = prefs.getString("config", null);
            if (config == null) criarPadrao(contexto); else lerConfig(new JSONObject(config));
            String uso = prefs.getString("uso", null);
            if (uso != null) lerUso(new JSONObject(uso));
        } catch (JSONException e) {
            throw new IllegalStateException("Dados do Saidaí ilegíveis", e);
        }
    }

    Estado estado(String pacote) { return estados.computeIfAbsent(pacote, p -> new Estado()); }

    private void criarPadrao(Context c) {
        por(Regra.padrao("com.instagram.android", "Instagram"));
        por(Regra.padrao("com.zhiliaoapp.musically", "TikTok"));
        int todos = Momento.TODOS_OS_DIAS;
        momentos.add(new Momento("acordar", c.getString(R.string.momento_acordar), false, 6 * 60, 8 * 60, todos, 0));
        momentos.add(new Momento("estudo", c.getString(R.string.momento_estudo), false, 9 * 60, 11 * 60, todos, 0));
        momentos.add(new Momento("pausa", c.getString(R.string.momento_pausa), false, 12 * 60, 13 * 60, todos, 10));
        momentos.add(new Momento("noite", c.getString(R.string.momento_noite), false, 22 * 60, 6 * 60, todos, 0));
        salvarConfig();
    }

    void por(Regra regra) { regras.put(regra.pacote, regra); }

    void salvarConfig() {
        try {
            JSONArray listaRegras = new JSONArray();
            for (Regra r : regras.values()) {
                listaRegras.put(new JSONObject().put("pacote", r.pacote).put("nome", r.nome)
                        .put("ativa", r.ativa).put("modo", r.modo.name())
                        .put("uso", r.usoMin).put("pausa", r.pausaMin).put("teto", r.tetoMin));
            }
            JSONArray listaMomentos = new JSONArray();
            for (Momento m : momentos) {
                listaMomentos.put(new JSONObject().put("id", m.id).put("nome", m.nome)
                        .put("ativo", m.ativo).put("inicio", m.inicioMin).put("fim", m.fimMin)
                        .put("dias", m.dias).put("limite", m.limiteMin));
            }
            JSONObject raiz = new JSONObject().put("regras", listaRegras).put("momentos", listaMomentos)
                    .put("foguinho", new JSONObject().put("ativo", foguinho.ativo())
                            .put("inicio", foguinho.inicioMin()))
                    .put("sites", new JSONObject().put("ligado", sites.ligado).put("adultos", sites.adultos)
                            .put("dosApps", sites.sitesDosApps).put("meus", new JSONArray(sites.meus)))
                    .put(LINGUAGENS, new JSONArray(linguagens));
            prefs.edit().putString("config", raiz.toString()).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private void lerConfig(JSONObject raiz) throws JSONException {
        JSONArray lista = raiz.getJSONArray("regras");
        for (int i = 0; i < lista.length(); i++) {
            JSONObject o = lista.getJSONObject(i);
            por(new Regra(o.getString("pacote"), o.getString("nome"), o.getBoolean("ativa"),
                    Regra.Modo.valueOf(o.getString("modo")),
                    o.getInt("uso"), o.getInt("pausa"), o.getInt("teto")));
        }
        lista = raiz.getJSONArray("momentos");
        for (int i = 0; i < lista.length(); i++) {
            JSONObject o = lista.getJSONObject(i);
            momentos.add(new Momento(o.getString("id"), o.getString("nome"), o.getBoolean("ativo"),
                    o.getInt("inicio"), o.getInt("fim"), o.getInt("dias"), o.getInt("limite")));
        }
        JSONObject fogo = raiz.getJSONObject("foguinho");
        foguinho = new Foguinho(fogo.getBoolean("ativo"), fogo.getInt("inicio"));

        // Quem vem da versão 0.1 ainda não tem os campos abaixo.
        JSONObject s = raiz.optJSONObject("sites");
        if (s != null) {
            sites = new OpcoesDeSites(s.getBoolean("ligado"), s.getBoolean("adultos"),
                    s.getBoolean("dosApps"), textos(s.getJSONArray("meus")));
        }
        JSONArray escolhidas = raiz.optJSONArray(LINGUAGENS);
        if (escolhidas != null) linguagens = new LinkedHashSet<>(textos(escolhidas));
    }

    private static List<String> textos(JSONArray lista) throws JSONException {
        List<String> textos = new ArrayList<>();
        for (int i = 0; i < lista.length(); i++) textos.add(lista.getString(i));
        return textos;
    }

    void salvarUso() {
        try {
            JSONObject apps = new JSONObject();
            for (Map.Entry<String, Estado> item : estados.entrySet()) {
                Estado e = item.getValue();
                JSONObject historico = new JSONObject();
                for (Map.Entry<Long, Long> d : e.historico.entrySet()) {
                    historico.put(String.valueOf(d.getKey()), (long) d.getValue());
                }
                JSONObject usos = new JSONObject();
                for (Map.Entry<String, Estado.UsoNoMomento> m : e.momentos.entrySet()) {
                    usos.put(m.getKey(), new JSONArray().put(m.getValue().inicioMs).put(m.getValue().usadoMs));
                }
                apps.put(item.getKey(), new JSONObject().put("dia", e.dia).put("cota", e.cotaMs)
                        .put("ciclo", e.cicloMs).put("pausaAte", e.pausaAteMs)
                        .put("ultimoUso", e.ultimoUsoMs).put("extra", e.extraMs)
                        .put("furos", e.furos).put("historico", historico).put("momentos", usos));
            }
            prefs.edit().putString("uso", new JSONObject().put("contadoAte", contadoAteMs)
                    .put("apps", apps).toString()).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private void lerUso(JSONObject raiz) throws JSONException {
        contadoAteMs = raiz.getLong("contadoAte");
        JSONObject apps = raiz.getJSONObject("apps");
        for (Iterator<String> nomes = apps.keys(); nomes.hasNext(); ) {
            String pacote = nomes.next();
            JSONObject o = apps.getJSONObject(pacote);
            Estado e = estado(pacote);
            e.dia = o.getLong("dia");
            e.cotaMs = o.getLong("cota");
            e.cicloMs = o.getLong("ciclo");
            e.pausaAteMs = o.getLong("pausaAte");
            e.ultimoUsoMs = o.getLong("ultimoUso");
            e.extraMs = o.getLong("extra");
            e.furos = o.getInt("furos");
            JSONObject historico = o.getJSONObject("historico");
            for (Iterator<String> dias = historico.keys(); dias.hasNext(); ) {
                String dia = dias.next();
                e.historico.put(Long.parseLong(dia), historico.getLong(dia));
            }
            JSONObject usos = o.getJSONObject("momentos");
            for (Iterator<String> ids = usos.keys(); ids.hasNext(); ) {
                String id = ids.next();
                JSONArray par = usos.getJSONArray(id);
                e.momentos.put(id, new Estado.UsoNoMomento(par.getLong(0), par.getLong(1)));
            }
        }
    }
}
