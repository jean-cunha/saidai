package io.github.jeancunha.saidai.monitor;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.dados.Trava;
import io.github.jeancunha.saidai.nucleo.Decisao;
import io.github.jeancunha.saidai.nucleo.Motor;
import io.github.jeancunha.saidai.tela.BloqueioActivity;
import io.github.jeancunha.saidai.tela.Tempo;

/** Confere uma vez por segundo, com a tela ligada, se o app aberto ainda pode ser usado. */
public final class MonitorService extends Service {

    private static final String TAG = "Saidai";
    private static final long INTERVALO_MS = 1_000;
    private static final long AVISAR_FALTANDO_MS = 2 * Motor.MINUTO;
    /** Se a tela de bloqueio não aparecer neste número de tentativas, volta para o início. */
    private static final int TENTATIVAS_ANTES_DE_SAIR = 3;

    private static final int BATIDAS_POR_TRAVA = 10;

    private final Set<String> avisados = new HashSet<>();
    private HandlerThread linha;
    private Handler relogio;
    private Controle controle;
    private String textoAtual;
    private int tentativas;
    private int batidas;
    private boolean travaFraca;

    private final Runnable batida = new Runnable() {
        @Override public void run() {
            relogio.removeCallbacks(this);
            try {
                conferir(Hora.agora());
            } catch (RuntimeException e) {
                // Uma falha não pode derrubar a vigilância; a próxima batida tenta de novo.
                Log.e(TAG, "Falha ao conferir o uso", e);
            }
            if (getSystemService(PowerManager.class).isInteractive()) {
                relogio.postDelayed(this, INTERVALO_MS);
            }
        }
    };

    private final BroadcastReceiver tela = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            relogio.post(batida);
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                relogio.post(() -> controle.gravar(Hora.agora()));
            }
        }
    };

    public static void ligar(Context c) {
        if (!Permissoes.essenciais(c)) return;
        try {
            ContextCompat.startForegroundService(c, new Intent(c, MonitorService.class));
        } catch (IllegalStateException e) {
            // O Android pode recusar em segundo plano; abrir o app liga de novo.
            Log.w(TAG, "O sistema não deixou ligar a vigilância agora", e);
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        controle = Controle.de(this);
        linha = new HandlerThread("saidai-vigia");
        linha.start();
        relogio = new Handler(linha.getLooper());
        IntentFilter filtro = new IntentFilter(Intent.ACTION_SCREEN_ON);
        filtro.addAction(Intent.ACTION_SCREEN_OFF);
        ContextCompat.registerReceiver(this, tela, filtro, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        int tipo = Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0;
        ServiceCompat.startForeground(this, Avisos.ID_VIGIA,
                Avisos.vigia(this, getString(R.string.vigia_atento), getString(R.string.vigia_atento_texto)), tipo);
        relogio.post(batida);
        return START_STICKY;
    }

    @Override public void onDestroy() {
        unregisterReceiver(tela);
        linha.quitSafely();
        controle.gravar(Hora.agora());
        super.onDestroy();
    }

    @Nullable @Override public IBinder onBind(Intent intent) { return null; }

    /** Avisa se alguém tirou uma das proteções com a trava ligada. */
    private void conferirTrava() {
        boolean fraca = Trava.de(this).vigiando()
                && !(Administrador.ativo(this) && GuardaService.ligado(this) && Permissoes.essenciais(this));
        if (fraca == travaFraca) return;
        travaFraca = fraca;
        if (fraca) Avisos.travaFraca(this); else Avisos.travaInteira(this);
    }

    private void conferir(long agora) {
        if (batidas++ % BATIDAS_POR_TRAVA == 0) conferirTrava();
        if (!Permissoes.essenciais(this)) {
            escrever(getString(R.string.vigia_sem_permissao), getString(R.string.vigia_sem_permissao_texto));
            return;
        }
        controle.sincronizar(agora);
        List<Controle.Quadro> quadros = controle.quadros(agora);
        String titulo = getString(R.string.vigia_atento);
        String texto = getString(R.string.vigia_atento_texto);
        boolean barrado = false;
        for (Controle.Quadro q : quadros) {
            Decisao d = q.decisao;
            if (!d.permitido || d.restanteMs > AVISAR_FALTANDO_MS) avisados.remove(q.regra.pacote);
            if (!q.naFrente) continue;
            if (!d.permitido) {
                barrado = true;
                barrar(q.regra.pacote);
            } else if (d.restanteMs != Decisao.SEM_LIMITE) {
                titulo = getString(R.string.app_livre, Tempo.restante(d.restanteMs));
                texto = getString(R.string.vigia_app, q.regra.nome);
                if (d.restanteMs <= AVISAR_FALTANDO_MS && avisados.add(q.regra.pacote)) {
                    Avisos.acabando(this, titulo, getString(R.string.aviso_acabando, q.regra.nome));
                }
            }
        }
        if (!barrado) tentativas = 0;
        escrever(titulo, texto);
    }

    private void barrar(String pacote) {
        if (++tentativas > TENTATIVAS_ANTES_DE_SAIR) startActivity(BloqueioActivity.telaInicial());
        startActivity(BloqueioActivity.abrir(this, pacote));
    }

    private void escrever(String titulo, String texto) {
        String novo = titulo + texto;
        if (novo.equals(textoAtual)) return;
        textoAtual = novo;
        Avisos.atualizarVigia(this, titulo, texto);
    }
}
