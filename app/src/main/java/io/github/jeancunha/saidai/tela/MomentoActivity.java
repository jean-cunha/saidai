package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.UUID;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.databinding.ActivityMomentoBinding;
import io.github.jeancunha.saidai.nucleo.Momento;

/** Cria ou edita um momento. */
public final class MomentoActivity extends BaseActivity {

    private static final String ID = "id";

    private ActivityMomentoBinding vista;
    private CampoMinutos limite;
    private int inicio;
    private int fim;

    static Intent abrir(Context c, @Nullable String id) {
        return new Intent(c, MomentoActivity.class).putExtra(ID, id);
    }

    @Override protected void onCreate(@Nullable Bundle salvo) {
        super.onCreate(salvo);
        Momento guardado = Controle.de(this).momento(getIntent().getStringExtra(ID));
        Momento m = guardado != null ? guardado : new Momento(UUID.randomUUID().toString(), "", true,
                14 * 60, 16 * 60, Momento.TODOS_OS_DIAS, 0);
        inicio = salvo == null ? m.inicioMin : salvo.getInt("inicio");
        fim = salvo == null ? m.fimMin : salvo.getInt("fim");

        vista = ActivityMomentoBinding.inflate(getLayoutInflater());
        mostrar(vista.raiz, true);
        vista.barra.setTitle(guardado == null ? getString(R.string.novo_momento) : m.nome);
        vista.barra.setNavigationOnClickListener(v -> finish());
        vista.nome.setText(m.nome);
        limite = new CampoMinutos(vista.limite, R.string.momento_limite, 0, 60, m.limiteMin,
                getString(R.string.momento_limite_zero), () -> { });
        criarDias(m.dias);
        vista.inicio.setOnClickListener(v -> Relogio.escolher(getSupportFragmentManager(), inicio, min -> {
            inicio = min;
            escreverHoras();
        }));
        vista.fim.setOnClickListener(v -> Relogio.escolher(getSupportFragmentManager(), fim, min -> {
            fim = min;
            escreverHoras();
        }));
        escreverHoras();

        vista.salvar.setOnClickListener(v -> salvar(m));
        vista.apagar.setVisibility(guardado == null ? View.GONE : View.VISIBLE);
        vista.apagar.setOnClickListener(v -> Porteiro.pedir(this, () -> {
            Controle.de(this).removerMomento(m.id);
            finish();
        }));
    }

    @Override protected void onSaveInstanceState(Bundle saida) {
        super.onSaveInstanceState(saida);
        saida.putInt("inicio", inicio);
        saida.putInt("fim", fim);
    }

    private void criarDias(int marcados) {
        String[] letras = getResources().getStringArray(R.array.dias_letras);
        String[] nomes = getResources().getStringArray(R.array.dias_curtos);
        for (int i = 0; i < 7; i++) {
            MaterialButton dia = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            dia.setId(1000 + i);
            dia.setText(letras[i]);
            dia.setContentDescription(nomes[i]);
            dia.setCheckable(true);
            dia.setPadding(0, 0, 0, 0);
            dia.setMinWidth(0);
            dia.setMinimumWidth(0);
            vista.dias.addView(dia, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            if ((marcados & (1 << i)) != 0) vista.dias.check(dia.getId());
        }
    }

    private void escreverHoras() {
        vista.inicio.setText(Tempo.hora(inicio));
        vista.fim.setText(Tempo.hora(fim));
    }

    private void salvar(Momento m) {
        String nome = String.valueOf(vista.nome.getText()).trim();
        vista.caixaNome.setError(nome.isEmpty() ? getString(R.string.momento_nome_vazio) : null);
        if (nome.isEmpty()) return;
        int dias = 0;
        for (int id : vista.dias.getCheckedButtonIds()) dias |= 1 << (id - 1000);
        if (dias == 0) {
            Snackbar.make(vista.salvar, R.string.momento_sem_dia, Snackbar.LENGTH_LONG)
                    .setAnchorView(vista.salvar).show();
            return;
        }
        Momento novo = new Momento(m.id, nome, m.ativo, inicio, fim, dias, limite.valor());
        Porteiro.pedir(this, () -> {
            Controle.de(this).salvarMomento(novo);
            finish();
        });
    }
}
