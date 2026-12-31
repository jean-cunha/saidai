package io.github.jeancunha.saidai.nucleo;

import java.text.Normalizer;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reconhece as telas do sistema que serviriam para tirar o Saidaí do caminho.
 *
 * <p>Uma lista que só cita o Saidaí entre outros apps não conta: o guarda não pode atrapalhar o uso
 * normal do celular. É preciso o nome do app e, junto, uma ação perigosa.
 */
public final class TelaDeRemocao {

    /** O que a trava pode proteger. Só vale vigiar o que está de pé: o que caiu precisa ser religado. */
    public enum Alvo { APP, ADMINISTRADOR, PERMISSOES, GUARDA, VPN }

    // Radicais sem acento, em português, inglês e espanhol, incluindo os termos da Samsung.
    private static final Map<Alvo, Pattern> ACOES = new EnumMap<>(Map.of(
            Alvo.APP, Pattern.compile("desinstal|uninstall"
                    + "|forcar (a )?(parada|interrupcao)|force stop|forzar (la )?(detencion|interrupcion)|parar app"
                    + "|(limpar|apagar|excluir) (os )?dados|clear (storage|data)|borrar datos"),
            Alvo.ADMINISTRADOR, Pattern.compile("administrador(es)? d(o|e) (dispositivo|aparelho)|device admin"),
            Alvo.PERMISSOES, Pattern.compile("(acesso|acceso) a(o|os|l)? (dados |datos )?(de )?uso"
                    + "|(dados|datos) de uso|usage (data )?access|usage data"
                    + "|(sobrepor|sobrepo|aparecer|exibir|mostrar)\\S* (a|em|na|no|sobre|por|encima)( |$)"
                    + "|display over|appear on top"),
            Alvo.VPN, Pattern.compile("desconectar|disconnect|esquecer|forget|olvidar"
                    + "|(excluir|remover|delete|remove).{0,12}vpn")));

    private final Pattern nome;
    private final Map<Alvo, String> marcas = new EnumMap<>(Alvo.class);

    /**
     * @param nome   o nome do app como aparece nas telas
     * @param marcas textos que só o Saidaí tem, como a descrição do serviço de acessibilidade. Bastam
     *               sozinhos, sem o nome nem outra palavra na tela
     */
    public TelaDeRemocao(String nome, Map<Alvo, String> marcas) {
        this.nome = Pattern.compile("\\b" + Pattern.quote(simples(nome)) + "\\b");
        marcas.forEach((alvo, marca) -> this.marcas.put(alvo, simples(marca)));
    }

    public boolean perigosa(Collection<String> textos, Set<Alvo> protegidos) {
        boolean citado = false;
        boolean acao = false;
        for (String texto : textos) {
            String t = simples(texto);
            citado |= nome.matcher(t).find();
            for (Alvo alvo : protegidos) {
                String marca = marcas.get(alvo);
                if (marca != null && t.contains(marca)) return true;
                Pattern p = ACOES.get(alvo);
                acao |= p != null && p.matcher(t).find();
            }
        }
        return citado && acao;
    }

    private static String simples(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
