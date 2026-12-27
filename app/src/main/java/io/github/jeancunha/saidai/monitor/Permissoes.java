package io.github.jeancunha.saidai.monitor;

import android.annotation.SuppressLint;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.PowerManager;
import android.os.Process;
import android.provider.Settings;

import androidx.core.app.NotificationManagerCompat;

/** As permissões de que o Saidaí precisa e onde liberar cada uma. */
public enum Permissoes {
    USO, SOBREPOR, NOTIFICAR, BATERIA;

    /** Sem estas duas o bloqueio não funciona. */
    public static boolean essenciais(Context c) { return USO.liberada(c) && SOBREPOR.liberada(c); }

    public static boolean todas(Context c) {
        for (Permissoes p : values()) if (!p.liberada(c)) return false;
        return true;
    }

    public boolean liberada(Context c) {
        switch (this) {
            case USO:
                AppOpsManager ops = c.getSystemService(AppOpsManager.class);
                return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
            case SOBREPOR:
                return Settings.canDrawOverlays(c);
            case NOTIFICAR:
                return NotificationManagerCompat.from(c).areNotificationsEnabled();
            default:
                return c.getSystemService(PowerManager.class)
                        .isIgnoringBatteryOptimizations(c.getPackageName());
        }
    }

    // O app é distribuído fora da Play Store, e sem isto o sistema encerra a vigilância.
    @SuppressLint("BatteryLife")
    public Intent tela(Context c) {
        Uri app = Uri.fromParts("package", c.getPackageName(), null);
        switch (this) {
            case USO: return new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            case SOBREPOR: return new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, app);
            case NOTIFICAR:
                return new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
            default: return new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, app);
        }
    }
}
