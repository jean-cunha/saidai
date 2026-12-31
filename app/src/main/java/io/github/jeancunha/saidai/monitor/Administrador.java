package io.github.jeancunha.saidai.monitor;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import io.github.jeancunha.saidai.R;

/**
 * Torna o Saidaí administrador do aparelho, sem pedir nenhum poder: ele não pode apagar o celular,
 * trancar a tela nem mudar senhas. Só interessa o efeito: o Android não desinstala administradores.
 */
public final class Administrador extends DeviceAdminReceiver {

    public static ComponentName nome(Context c) { return new ComponentName(c, Administrador.class); }

    public static boolean ativo(Context c) {
        return c.getSystemService(DevicePolicyManager.class).isAdminActive(nome(c));
    }

    public static Intent pedir(Context c) {
        return new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, nome(c))
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, c.getString(R.string.admin_descricao));
    }

    public static void sair(Context c) {
        if (ativo(c)) c.getSystemService(DevicePolicyManager.class).removeActiveAdmin(nome(c));
    }

    @Override public CharSequence onDisableRequested(Context c, Intent intent) {
        return c.getString(R.string.admin_ao_sair);
    }
}
