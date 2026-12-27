package io.github.jeancunha.saidai.monitor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Volta a vigiar depois de reiniciar o celular ou atualizar o app. */
public final class InicioReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context contexto, Intent intent) {
        String acao = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(acao) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(acao)) {
            MonitorService.ligar(contexto);
            FiltroService.ajustar(contexto);
        }
    }
}
