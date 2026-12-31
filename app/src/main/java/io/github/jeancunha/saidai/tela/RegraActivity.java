package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.databinding.ActivityRegraBinding;
import io.github.jeancunha.saidai.nucleo.Regra;

/** Escolhe o limite de um app. */
public final class RegraActivity extends BaseActivity {

    private static final String PACOTE = "pacote";
    /** A partir daqui, o resumo avisa que o ciclo sozinho ainda libera bastante. */
    private static final int MUITO_MIN = 120;

    private ActivityRegraBinding vista;
    private Regra original;
    private CampoMinutos uso;
    private CampoMinutos pausa;
    private CampoMinutos teto;

    static Intent abrir(Context c, String pacote) {
        return new Intent(c, RegraActivity.class).putExtra(PACOTE, pacote);
    }

    @Override protected void onCreate(@Nullable Bundle salvo) {
        super.onCreate(salvo);
        Controle.Quadro quadro = Controle.de(this)
                .quadro(getIntent().getStringExtra(PACOTE), Hora.agora());
        if (quadro == null) {
            finish();
            return;
        }
        original = quadro.regra;
        vista = ActivityRegraBinding.inflate(getLayoutInflater());
        mostrar(vista.raiz, true);
        vista.barra.setTitle(original.nome);
        vista.barra.setNavigationOnClickListener(v -> finish());

        vista.ativa.setChecked(original.ativa);
        vista.modo.check(original.modo == Regra.Modo.CICLO ? R.id.modo_ciclo
                : original.modo == Regra.Modo.TETO ? R.id.modo_teto : R.id.modo_ambos);
        uso = new CampoMinutos(vista.uso, R.string.uso_seguido, 5, 120, original.usoMin, null, this::resumir);
        pausa = new CampoMinutos(vista.pausa, R.string.pausa, 5, 240, original.pausaMin, null, this::resumir);
        teto = new CampoMinutos(vista.teto, R.string.teto, 5, 360, original.tetoMin, null, this::resumir);

        vista.ativa.setOnCheckedChangeListener((b, ligada) -> resumir());
        vista.modo.addOnButtonCheckedListener((g, id, marcado) -> { if (marcado) resumir(); });
        vista.salvar.setOnClickListener(v -> Porteiro.pedir(this, () -> {
            Controle.de(this).salvarRegra(montar());
            finish();
        }));
        vista.remover.setOnClickListener(v -> Porteiro.pedir(this, () -> {
            Controle.de(this).removerRegra(original.pacote);
            finish();
        }));
        resumir();
    }

    private Regra montar() {
        int id = vista.modo.getCheckedButtonId();
        Regra.Modo modo = id == R.id.modo_ciclo ? Regra.Modo.CICLO
                : id == R.id.modo_teto ? Regra.Modo.TETO : Regra.Modo.AMBOS;
        return new Regra(original.pacote, original.nome, vista.ativa.isChecked(), modo,
                uso.valor(), pausa.valor(), teto.valor());
    }

    private void resumir() {
        Regra regra = montar();
        vista.limites.setVisibility(regra.ativa ? View.VISIBLE : View.GONE);
        uso.mostrar(regra.modo.temCiclo());
        pausa.mostrar(regra.modo.temCiclo());
        teto.mostrar(regra.modo.temTeto());
        int maximo = regra.maximoPorDiaMin();
        boolean alto = regra.modo == Regra.Modo.CICLO && maximo >= MUITO_MIN;
        vista.resumo.setText(getString(alto ? R.string.regra_resumo_alto : R.string.regra_resumo,
                Tempo.minutos(maximo)));
    }
}
