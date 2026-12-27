package io.github.jeancunha.saidai.tela;

import android.os.CountDownTimer;
import android.view.View;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Arquivos;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.databinding.ActivityDesafioBinding;
import io.github.jeancunha.saidai.nucleo.Desafio;
import io.github.jeancunha.saidai.nucleo.Problema;
import io.github.jeancunha.saidai.nucleo.Sorteio;

/** A parte do desafio com problemas de programação. */
final class CadernoDeProblemas {

    /** Pausa depois de errar: dá tempo de ler o porquê e tira a graça de chutar. */
    private static final int LEITURA_S = 10;

    private final DesafioActivity tela;
    private final ActivityDesafioBinding vista;
    private final int furos;
    private final Runnable aoTerminar;
    private Sorteio sorteio;
    private Problema problema;
    private int certos;

    CadernoDeProblemas(DesafioActivity tela, ActivityDesafioBinding vista, int furos, Runnable aoTerminar) {
        this.tela = tela;
        this.vista = vista;
        this.furos = furos;
        this.aoTerminar = aoTerminar;
    }

    void comecar() {
        vista.responder.setOnClickListener(v -> responderDigitado());
        vista.saida.setOnEditorActionListener((v, acao, tecla) -> {
            responderDigitado();
            return true;
        });
        sorteio = Arquivos.sorteio(tela, Arquivos.problemas(tela));
        proximo();
    }

    Problema atual() { return problema; }

    private void proximo() {
        problema = sorteio.proximo(Controle.de(tela).linguagens(), Desafio.nivel(furos));
        Arquivos.guardarVistos(tela, sorteio);

        vista.problemaProgresso.setText(tela.getString(R.string.lista_de_dois, problema.linguagem,
                tela.getString(R.string.problema_progresso, certos + 1, Desafio.problemas(furos))));
        vista.enunciado.setText(problema.multiplaEscolha()
                ? tela.getString(R.string.problema_completar, problema.saida)
                : tela.getString("SQL".equals(problema.linguagem) ? R.string.problema_sql : R.string.problema_saida));
        vista.codigo.setText(Realce.pintar(tela, problema.codigo, problema.linguagem));
        vista.retorno.setVisibility(View.GONE);
        vista.saida.setText(null);
        vista.digitar.setVisibility(problema.multiplaEscolha() ? View.GONE : View.VISIBLE);
        vista.alternativas.removeAllViews();
        if (problema.multiplaEscolha()) criarAlternativas();
        vista.raiz.scrollTo(0, 0);
    }

    private void criarAlternativas() {
        List<String> todas = new ArrayList<>(problema.erradas);
        todas.add(problema.resposta);
        Collections.shuffle(todas);
        for (String opcao : todas) {
            MaterialButton botao = (MaterialButton) tela.getLayoutInflater()
                    .inflate(R.layout.item_alternativa, vista.alternativas, false);
            botao.setText(opcao);
            botao.setOnClickListener(v -> julgar(opcao.equals(problema.resposta)));
            vista.alternativas.addView(botao);
        }
    }

    private void responderDigitado() {
        String resposta = String.valueOf(vista.saida.getText());
        if (!resposta.trim().isEmpty()) julgar(problema.acertou(resposta));
    }

    private void julgar(boolean acertou) {
        if (vista.retorno.getVisibility() == View.VISIBLE) return;
        if (acertou) certos++;
        boolean acabou = certos == Desafio.problemas(furos);
        vista.digitar.setVisibility(View.GONE);
        for (int i = 0; i < vista.alternativas.getChildCount(); i++) {
            vista.alternativas.getChildAt(i).setEnabled(false);
        }
        vista.veredito.setText(acertou ? tela.getString(R.string.problema_certo)
                : tela.getString(R.string.problema_errado, problema.resposta));
        vista.porque.setText(problema.porque);
        vista.retorno.setVisibility(View.VISIBLE);
        vista.proximo.setEnabled(acertou);
        vista.proximo.setText(acabou ? R.string.problema_terminar : R.string.problema_proximo);
        vista.proximo.setOnClickListener(v -> {
            if (acabou) aoTerminar.run(); else proximo();
        });
        if (!acertou) contarLeitura();
        vista.retorno.post(() -> vista.raiz.requestChildFocus(vista.retorno, vista.retorno));
    }

    private void contarLeitura() {
        new CountDownTimer(LEITURA_S * 1_000L, 1_000) {
            @Override public void onTick(long falta) {
                vista.proximo.setText(tela.getString(R.string.problema_leia, (falta + 999) / 1_000));
            }

            @Override public void onFinish() {
                vista.proximo.setText(R.string.problema_proximo);
                vista.proximo.setEnabled(true);
            }
        }.start();
    }
}
