package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.databinding.ActivityBloqueioBinding;
import io.github.jeancunha.saidai.nucleo.Decisao;
import io.github.jeancunha.saidai.nucleo.Desafio;
import io.github.jeancunha.saidai.nucleo.Foguinho;

/** A placa de saída que cobre o app bloqueado. */
public final class BloqueioActivity extends BaseActivity {

    private static final String PACOTE = "pacote";

    private final Handler relogio = new Handler(Looper.getMainLooper());
    private ActivityBloqueioBinding vista;

    private final Runnable batida = new Runnable() {
        @Override public void run() {
            atualizar();
            relogio.postDelayed(this, 500);
        }
    };

    public static Intent abrir(Context c, String pacote) {
        return new Intent(c, BloqueioActivity.class).putExtra(PACOTE, pacote)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
    }

    public static Intent telaInicial() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    @Override protected void onCreate(@Nullable Bundle salvo) {
        super.onCreate(salvo);
        // A placa é sempre verde-escura, então os ícones do sistema são sempre claros.
        EdgeToEdge.enable(this, SystemBarStyle.dark(0), SystemBarStyle.dark(0));
        vista = ActivityBloqueioBinding.inflate(getLayoutInflater());
        mostrar(vista.raiz, true);
        vista.furar.setOnClickListener(v -> {
            startActivity(DesafioActivity.paraApp(this, pacote()));
            finish();
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { sair(); }
        });
    }

    @Override protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override protected void onResume() {
        super.onResume();
        relogio.post(batida);
    }

    @Override protected void onPause() {
        relogio.removeCallbacks(batida);
        super.onPause();
    }

    private String pacote() { return getIntent().getStringExtra(PACOTE); }

    private void sair() {
        startActivity(telaInicial());
        finishAndRemoveTask();
    }

    private void atualizar() {
        long agora = Hora.agora();
        Controle controle = Controle.de(this);
        Controle.Quadro q = controle.quadro(pacote(), agora);
        if (q == null) {
            sair();
            return;
        }
        Decisao d = q.decisao;
        String nome = q.regra.nome;
        boolean preso = !d.permitido;
        boolean podeFurar = q.furos < Desafio.MAXIMO_POR_DIA;

        vista.motivo.setText(preso ? motivo(q) : getString(R.string.bloqueio_liberado, nome));
        vista.contagem.setVisibility(preso ? View.VISIBLE : View.GONE);
        vista.libera.setVisibility(preso ? View.VISIBLE : View.GONE);
        if (preso) {
            vista.contagem.setText(Tempo.contagem(d.liberaEmMs - agora));
            vista.libera.setText(getString(R.string.bloqueio_libera, Tempo.hora(d.liberaEmMs)));
        }
        Foguinho fogo = controle.foguinho();
        boolean dica = preso && fogo.ativo() && Foguinho.ehTikTok(q.regra.pacote);
        vista.foguinho.setVisibility(dica ? View.VISIBLE : View.GONE);
        if (dica) vista.foguinho.setText(getString(R.string.bloqueio_foguinho, Tempo.hora(fogo.inicioMin())));

        vista.furar.setVisibility(preso && podeFurar ? View.VISIBLE : View.GONE);
        vista.semFuro.setVisibility(preso && !podeFurar ? View.VISIBLE : View.GONE);
        vista.sair.setText(preso ? getString(R.string.bloqueio_sair) : getString(R.string.bloqueio_abrir, nome));
        vista.sair.setOnClickListener(preso ? v -> sair() : v -> {
            abrirApp(this, q.regra.pacote);
            finishAndRemoveTask();
        });
    }

    private String motivo(Controle.Quadro q) {
        switch (q.decisao.motivo) {
            case MOMENTO: return getString(R.string.bloqueio_momento, q.decisao.momento, q.regra.nome);
            case TETO: return getString(R.string.bloqueio_teto, Tempo.minutos(q.regra.tetoMin), q.regra.nome);
            default: return getString(R.string.bloqueio_ciclo, Tempo.minutos(q.regra.usoMin), q.regra.nome);
        }
    }

    static void abrirApp(Context c, String pacote) {
        Intent abrir = c.getPackageManager().getLaunchIntentForPackage(pacote);
        c.startActivity(abrir != null ? abrir : telaInicial());
    }
}
