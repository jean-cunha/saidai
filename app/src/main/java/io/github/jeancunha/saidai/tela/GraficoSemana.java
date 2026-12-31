package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import java.time.LocalDate;
import java.util.Arrays;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Hora;

/** Uma barra por dia, com o tempo escrito em cima. Hoje aparece em destaque. */
public final class GraficoSemana extends View {

    private final Paint barra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String[] nomes = getResources().getStringArray(R.array.dias_curtos);
    private long[] dias = new long[7];

    public GraficoSemana(Context c, @Nullable AttributeSet a) {
        super(c, a);
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setTextSize(px(TypedValue.COMPLEX_UNIT_SP, 12));
        texto.setTypeface(ResourcesCompat.getFont(c, R.font.overpass_bold));
    }

    void mostrar(long[] novos) {
        if (Arrays.equals(novos, dias) && getContentDescription() != null) return;
        dias = novos.clone();
        StringBuilder leitura = new StringBuilder();
        for (int i = 0; i < dias.length; i++) {
            if (i > 0) leitura.append(", ");
            leitura.append(nome(i)).append(' ').append(Tempo.usado(dias[i]));
        }
        setContentDescription(getContext().getString(R.string.grafico_descricao, leitura));
        invalidate();
    }

    @Override protected void onDraw(Canvas tela) {
        float linha = texto.getTextSize() * 1.6f;
        float base = getHeight() - linha;
        float altura = base - linha;
        float passo = getWidth() / (float) dias.length;
        float largura = Math.min(passo * 0.56f, px(TypedValue.COMPLEX_UNIT_DIP, 36));
        float canto = px(TypedValue.COMPLEX_UNIT_DIP, 5);
        long maior = Math.max(1, Arrays.stream(dias).max().orElse(1));

        for (int i = 0; i < dias.length; i++) {
            boolean hoje = i == dias.length - 1;
            float centro = passo * (i + 0.5f);
            float topo = base - Math.max(px(TypedValue.COMPLEX_UNIT_DIP, 2), altura * dias[i] / maior);
            barra.setColor(getContext().getColor(dias[i] == 0 ? R.color.linha
                    : hoje ? R.color.destaque : R.color.barra_passada));
            tela.drawRoundRect(centro - largura / 2, topo, centro + largura / 2, base, canto, canto, barra);
            texto.setColor(getContext().getColor(hoje ? R.color.tinta : R.color.tinta_fraca));
            if (dias[i] >= 60_000) tela.drawText(curto(dias[i]), centro, topo - linha * 0.3f, texto);
            tela.drawText(nome(i), centro, getHeight() - linha * 0.2f, texto);
        }
    }

    private String nome(int i) {
        LocalDate dia = Hora.hoje().minusDays(dias.length - 1L - i);
        return nomes[dia.getDayOfWeek().getValue() - 1];
    }

    private static String curto(long ms) {
        long m = ms / 60_000;
        return m < 60 ? m + "m" : m / 60 + "h" + (m % 60 == 0 ? "" : (m % 60 < 10 ? "0" : "") + m % 60);
    }

    private float px(int unidade, float valor) {
        return TypedValue.applyDimension(unidade, valor, getResources().getDisplayMetrics());
    }
}
