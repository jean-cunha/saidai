package io.github.jeancunha.saidai.tela;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.dados.Trava;
import io.github.jeancunha.saidai.databinding.ActivityTravaBinding;
import io.github.jeancunha.saidai.databinding.ItemPermissaoBinding;
import io.github.jeancunha.saidai.monitor.Administrador;
import io.github.jeancunha.saidai.monitor.GuardaService;
import io.github.jeancunha.saidai.nucleo.Tranca;

/** Liga a trava, destrava e, com ela aberta, desinstala. */
public final class TravaActivity extends BaseActivity {

    private static final String BARRADO = "barrado";
    private static final int SENHA_MINIMA = 4;
    /** O Android leva um instante para aceitar que o app deixou de ser administrador. */
    private static final long ESPERA_DO_ADMIN_MS = 700;

    private final Handler relogio = new Handler(Looper.getMainLooper());
    private ActivityTravaBinding vista;
    private Trava trava;
    private Tranca.Situacao mostrada;

    private final Runnable batida = new Runnable() {
        @Override public void run() {
            if (trava.situacao() != mostrada) desenhar(); else contar();
            relogio.postDelayed(this, 1_000);
        }
    };

    /** Aberta pelo guarda, no lugar da tela do sistema que ele fechou. */
    public static Intent barrado(Context c) {
        return new Intent(c, TravaActivity.class).putExtra(BARRADO, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    @Override protected void onCreate(@Nullable Bundle salvo) {
        super.onCreate(salvo);
        trava = Trava.de(this);
        vista = ActivityTravaBinding.inflate(getLayoutInflater());
        mostrar(vista.raiz, true);
        vista.barra.setNavigationOnClickListener(v -> finish());
        vista.info.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null))));
        vista.saidasTexto.setText(getString(R.string.trava_saidas_texto,
                Tranca.ESPERA_SEM_SENHA_H, Tranca.ESPERA_COM_SENHA_H));
        vista.senha.setOnEditorActionListener((v, acao, tecla) -> {
            if (vista.principal.isEnabled()) vista.principal.performClick();
            return true;
        });
    }

    @Override protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override protected void onResume() {
        super.onResume();
        desenhar();
        relogio.postDelayed(batida, 1_000);
    }

    @Override protected void onPause() {
        relogio.removeCallbacks(batida);
        super.onPause();
    }

    private void desenhar() {
        mostrada = trava.situacao();
        boolean desligada = mostrada == Tranca.Situacao.DESLIGADA;
        boolean pronta = mostrada == Tranca.Situacao.PRONTA;
        boolean admin = Administrador.ativo(this);
        boolean guarda = GuardaService.ligado(this);
        boolean inteira = admin && guarda;

        ver(vista.barrado, !desligada && !pronta && getIntent().getBooleanExtra(BARRADO, false));
        ver(vista.placa, !desligada);
        vista.explicacao.setText(desligada ? R.string.trava_texto : R.string.trava_religar);
        ver(vista.explicacao, desligada || !inteira && !pronta);
        vista.passos.removeAllViews();
        if (desligada || !admin && !pronta) {
            passo(R.string.trava_passo_admin, R.string.trava_passo_admin_texto, admin, Administrador.pedir(this));
        }
        if (desligada || !guarda && !pronta) {
            passo(R.string.trava_passo_guarda, R.string.trava_passo_guarda_texto, guarda, GuardaService.pedir());
        }
        ver(vista.restrita, !inteira && !pronta);
        ver(vista.saidas, desligada);

        if (desligada) desenharDesligada(inteira);
        else if (pronta) desenharPronta();
        else desenharLigada();
        contar();
    }

    private void desenharDesligada(boolean inteira) {
        campoDeSenha(true, R.string.trava_senha_rotulo, getString(R.string.trava_senha_ajuda));
        vista.principal.setText(inteira ? R.string.trava_ligar : R.string.trava_falta_passo);
        vista.principal.setEnabled(inteira);
        ver(vista.principal, true);
        vista.principal.setOnClickListener(v -> ligar());
        ver(vista.segundaTexto, false);
        vista.segunda.setText(R.string.trava_desinstalar);
        vista.segunda.setOnClickListener(v -> desinstalar());
    }

    private void desenharLigada() {
        boolean esperando = mostrada == Tranca.Situacao.ESPERANDO;
        campoDeSenha(trava.temSenha(), R.string.trava_senha, null);
        vista.principal.setText(R.string.trava_destravar);
        vista.principal.setEnabled(true);
        ver(vista.principal, trava.temSenha());
        vista.principal.setOnClickListener(v -> destravarComSenha());
        vista.segundaTexto.setText(getString(R.string.trava_pedir_texto, Tranca.VALIDADE_H));
        ver(vista.segundaTexto, true);
        vista.segunda.setText(esperando ? getString(R.string.trava_cancelar)
                : getString(R.string.trava_pedir, trava.esperaHoras()));
        vista.segunda.setOnClickListener(v -> {
            if (esperando) trava.desistir(); else trava.pedir();
            desenhar();
        });
    }

    private void desenharPronta() {
        campoDeSenha(false, R.string.trava_senha, null);
        vista.principal.setText(R.string.trava_destravar);
        vista.principal.setEnabled(true);
        ver(vista.principal, true);
        vista.principal.setOnClickListener(v -> {
            if (trava.abrirDepoisDaEspera()) destravou(); else desenhar();
        });
        ver(vista.segundaTexto, false);
        vista.segunda.setText(R.string.trava_manter);
        vista.segunda.setOnClickListener(v -> {
            trava.desistir();
            desenhar();
        });
    }

    /** A parte da placa que muda com o tempo. */
    private void contar() {
        switch (mostrada) {
            case LIGADA:
                placa(null, getString(R.string.trava_ligada), getString(R.string.trava_ligada_texto));
                break;
            case ESPERANDO:
                placa(getString(R.string.trava_esperando), Tempo.contagem(trava.prontaEm() - Hora.agora()), null);
                break;
            case PRONTA:
                long fim = trava.prontaEm() + Tranca.VALIDADE_H * 3_600_000L;
                placa(null, getString(R.string.trava_pronta), getString(R.string.trava_pronta_texto, Tempo.hora(fim)));
                break;
            default:
        }
    }

    private void placa(String situacao, String destaque, String detalhe) {
        ver(vista.situacao, situacao != null);
        vista.situacao.setText(situacao);
        vista.destaque.setText(destaque);
        ver(vista.detalhe, detalhe != null);
        vista.detalhe.setText(detalhe);
    }

    private void campoDeSenha(boolean visivel, int rotulo, String ajuda) {
        ver(vista.caixa, visivel);
        vista.caixa.setHint(getString(rotulo));
        vista.caixa.setHelperText(ajuda);
    }

    private void passo(int nome, int texto, boolean feito, Intent abrir) {
        ItemPermissaoBinding item = ItemPermissaoBinding.inflate(getLayoutInflater(), vista.passos, true);
        item.nome.setText(nome);
        item.texto.setText(texto);
        item.acao.setText(feito ? R.string.perm_ok : R.string.perm_falta);
        item.acao.setEnabled(!feito);
        item.acao.setOnClickListener(v -> startActivity(abrir));
    }

    private void ligar() {
        String senha = String.valueOf(vista.senha.getText());
        boolean curta = !senha.isEmpty() && senha.length() < SENHA_MINIMA;
        vista.caixa.setError(curta ? getString(R.string.trava_senha_curta) : null);
        if (curta) return;
        vista.senha.setText(null);
        trava.ligar(senha);
        desenhar();
    }

    private void destravarComSenha() {
        String senha = String.valueOf(vista.senha.getText());
        if (senha.isEmpty()) return;
        vista.senha.setText(null);
        if (trava.abrirComSenha(senha)) {
            destravou();
            return;
        }
        boolean castigo = Hora.agora() < trava.castigoAte();
        vista.caixa.setError(castigo ? getString(R.string.trava_castigo, Tempo.hora(trava.castigoAte()))
                : getString(R.string.trava_senha_errada));
    }

    private void destravou() {
        vista.caixa.setError(null);
        getIntent().removeExtra(BARRADO);
        Administrador.sair(this);
        relogio.postDelayed(this::desenhar, ESPERA_DO_ADMIN_MS);
    }

    private void desinstalar() {
        Administrador.sair(this);
        relogio.postDelayed(() -> {
            try {
                startActivity(new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", getPackageName(), null)));
            } catch (ActivityNotFoundException e) {
                vista.info.performClick();
            }
        }, ESPERA_DO_ADMIN_MS);
    }

    private static void ver(View v, boolean visivel) { v.setVisibility(visivel ? View.VISIBLE : View.GONE); }
}
