package io.github.jeancunha.saidai.tela;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.telecom.TelecomManager;

/** Apps que nunca podem ser bloqueados. */
final class Essenciais {

    private Essenciais() { }

    static boolean contem(Context c, String pacote) {
        TelecomManager telefone = c.getSystemService(TelecomManager.class);
        return telefone != null && pacote.equals(telefone.getDefaultDialerPackage())
                || resolve(c, new Intent(Settings.ACTION_SETTINGS), pacote)
                || resolve(c, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), pacote);
    }

    private static boolean resolve(Context c, Intent intent, String pacote) {
        ResolveInfo info = c.getPackageManager().resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && pacote.equals(info.activityInfo.packageName);
    }
}
