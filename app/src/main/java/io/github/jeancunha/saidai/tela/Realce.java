package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.github.jeancunha.saidai.R;

/** Cores leves no código: comentário apagado, texto em verde e palavra reservada em negrito. */
final class Realce {

    private static final String TEXTO = "\"(?:\\\\.|[^\"\\\\\n])*\"|'(?:\\\\.|[^'\\\\\n])*'|`[^`]*`";
    private static final String RESERVADAS = "\\b(?:int|long|double|boolean|byte|char|void|String|var|let|const|"
            + "for|while|do|if|else|elif|switch|case|default|break|continue|return|new|class|record|enum|interface|"
            + "extends|static|try|except|catch|finally|def|in|and|or|not|lambda|yield|pass|function|async|await|"
            + "struct|unsigned|sizeof|print|SELECT|FROM|WHERE|ORDER|BY|GROUP|HAVING|LIMIT|OFFSET|JOIN|ON|AS|UNION|"
            + "ALL|CASE|WHEN|THEN|ELSE|END|IS|NOT|NULL|IN|LIKE|DESC|DISTINCT)\\b";

    private Realce() { }

    static CharSequence pintar(Context c, String codigo, String linguagem) {
        // "//" é divisão em Python e "#" começa macro em C, então o comentário depende da linguagem.
        String comentario = "SQL".equals(linguagem) ? "--[^\n]*" : "Python".equals(linguagem) ? "#[^\n]*" : "//[^\n]*";
        Matcher m = Pattern.compile("(" + TEXTO + ")|(" + comentario + ")|(" + RESERVADAS + ")").matcher(codigo);
        SpannableString pintado = new SpannableString(codigo);
        while (m.find()) {
            Object estilo = m.group(1) != null ? new ForegroundColorSpan(c.getColor(R.color.destaque))
                    : m.group(2) != null ? new ForegroundColorSpan(c.getColor(R.color.tinta_fraca))
                    : new StyleSpan(Typeface.BOLD);
            pintado.setSpan(estilo, m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return pintado;
    }
}
