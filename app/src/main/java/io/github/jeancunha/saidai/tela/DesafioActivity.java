package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;

import java.util.Random;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.databinding.ActivityDesafioBinding;
import io.github.jeancunha.saidai.nucleo.Desafio;

/** Esperar, fazer contas ou resolver problemas de programação: o preço para furar um bloqueio ou mexer nas regras durante ele. */
public final class DesafioActivity extends BaseActivity {

    private static final String PACOTE = "pacote";

    private final Handler relogio = new Handler(Looper.getMainLooper());
    private final Random sorte = new Random();
    private ActivityDesafioBinding vista;
    private String pacote;
    private int furos;
    private boolean esperando;
    private long fimDaEspera;
    private int feitas;
    private Desafio.Conta conta;

    private final Runnable batida = new Runnable() {
        @Override public void run() {
            long falta = fimDaEspera - SystemClock.elapsedRealtime();
            if (falta <= 0) {
                cumprir();
                return;
            }
            vista.contagem.setText(Tempo.contagem(falta));
            long total = Desafio.esperaMs(furos);
            vista.barra.setProgressCompat((int) (1000 * (total - falta) / total), false);
            relogio.postDelayed(this, 200);
        }
    };

    static Intent paraApp(Context c, String pacote) {
        return new Intent(c, DesafioActivity.class).putExtra(PACOTE, pacote);
    }

    static Intent paraAjustes(Context c) { return new Intent(c, DesafioActivity.class); }

    @Override protected void onCreate(@Nullable Bundle salvo) {
        super.onCreate(salvo);
        pacote = getIntent().getStringExtra(PACOTE);
        vista = ActivityDesafioBinding.inflate(getLayoutInflater());
        mostrar(vista.raiz, true);

        if (pacote == null) {
            vista.titulo.setText(R.string.desafio_ajustes_titulo);
            vista.texto.setText(R.string.desafio_ajustes_texto);
        } else {
            Controle.Quadro q = Controle.de(this).quadro(pacote, Hora.agora());
            if (q == null || q.furos >= Desafio.MAXIMO_POR_DIA) {
                finish();
                return;
            }
            furos = q.furos;
            vista.titulo.setText(R.string.desafio_titulo);
            vista.texto.setText(getString(R.string.desafio_texto, q.regra.nome));
        }
        vista.esperar.setText(getString(R.string.desafio_esperar, Tempo.restante(Desafio.esperaMs(furos))));
        vista.contas.setText(getString(R.string.desafio_contas, Desafio.contas(furos)));
        vista.esperar.setOnClickListener(v -> {
            esperando = true;
            abrirParte(vista.espera);
            comecarEspera();
        });
        vista.contas.setOnClickListener(v -> {
            abrirParte(vista.caderno);
            proximaConta();
            rebaixarDesistir();
            vista.resposta.requestFocus();
        });
        vista.programar.setText(getString(R.string.desafio_problemas,
                Desafio.problemas(furos), Descricao.linguagens(this, Controle.de(this).linguagens())));
        vista.programar.setOnClickListener(v -> {
            abrirParte(vista.editor);
            rebaixarDesistir();
            // O texto de cima sai para o código caber na tela.
            vista.titulo.setVisibility(View.GONE);
            vista.texto.setVisibility(View.GONE);
            new CadernoDeProblemas(this, vista, furos, this::cumprir).comecar();
        });
        vista.conferir.setOnClickListener(v -> conferir());
        vista.resposta.setOnEditorActionListener((v, acao, tecla) -> {
            conferir();
            return true;
        });
        vista.desistir.setOnClickListener(v -> desistir());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { desistir(); }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (esperando) comecarEspera();
    }

    @Override protected void onPause() {
        relogio.removeCallbacks(batida);
        super.onPause();
    }

    /** Com "Conferir" na tela, desistir deixa de ser o botão principal. */
    private void rebaixarDesistir() {
        vista.desistir.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        vista.desistir.setTextColor(getColor(R.color.destaque));
    }

    private void abrirParte(View parte) {
        vista.escolha.setVisibility(View.GONE);
        parte.setVisibility(View.VISIBLE);
    }

    private void comecarEspera() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        fimDaEspera = SystemClock.elapsedRealtime() + Desafio.esperaMs(furos);
        relogio.removeCallbacks(batida);
        relogio.post(batida);
    }

    private void proximaConta() {
        conta = Desafio.sortear(sorte);
        vista.progresso.setText(getString(R.string.desafio_progresso, feitas + 1, Desafio.contas(furos)));
        vista.conta.setText(conta.texto);
        vista.resposta.setText(null);
    }

    private void conferir() {
        String resposta = String.valueOf(vista.resposta.getText());
        if (resposta.isEmpty()) return;
        boolean certa = Integer.parseInt(resposta) == conta.resposta;
        vista.caixa.setError(certa ? null : getString(R.string.desafio_errou));
        if (certa && ++feitas == Desafio.contas(furos)) {
            cumprir();
            return;
        }
        proximaConta();
    }

    private void cumprir() {
        if (isFinishing()) return;
        if (pacote == null) {
            Porteiro.liberar();
        } else {
            Controle.de(this).cumprirDesafio(pacote, Hora.agora());
            BloqueioActivity.abrirApp(this, pacote);
        }
        finish();
    }

    private void desistir() {
        if (pacote != null) startActivity(BloqueioActivity.telaInicial());
        finish();
    }
}
