package io.github.jeancunha.saidai.monitor;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.tela.PrincipalActivity;

/** Notificações do Saidaí. */
public final class Avisos {

    static final int ID_VIGIA = 1;
    private static final int ID_ACABANDO = 2;
    private static final String CANAL_VIGIA = "vigia";
    private static final String CANAL_ACABANDO = "acabando";

    private Avisos() { }

    public static void criarCanais(Context c) {
        NotificationManager gerente = c.getSystemService(NotificationManager.class);
        NotificationChannel vigia = new NotificationChannel(CANAL_VIGIA,
                c.getString(R.string.canal_vigia), NotificationManager.IMPORTANCE_LOW);
        vigia.setShowBadge(false);
        gerente.createNotificationChannel(vigia);
        gerente.createNotificationChannel(new NotificationChannel(CANAL_ACABANDO,
                c.getString(R.string.canal_acabando), NotificationManager.IMPORTANCE_HIGH));
    }

    static Notification vigia(Context c, String texto) {
        return base(c, CANAL_VIGIA).setContentTitle(texto).setOngoing(true).setSilent(true)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .build();
    }

    static void atualizarVigia(Context c, String texto) { mostrar(c, ID_VIGIA, vigia(c, texto)); }

    static void acabando(Context c, String titulo, String texto) {
        mostrar(c, ID_ACABANDO, base(c, CANAL_ACABANDO).setContentTitle(titulo).setContentText(texto)
                .setAutoCancel(true).setTimeoutAfter(60_000).build());
    }

    private static NotificationCompat.Builder base(Context c, String canal) {
        PendingIntent abrir = PendingIntent.getActivity(c, 0,
                new Intent(c, PrincipalActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(c, canal).setSmallIcon(R.drawable.ic_saida)
                .setColor(c.getColor(R.color.placa)).setContentIntent(abrir);
    }

    private static void mostrar(Context c, int id, Notification aviso) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManagerCompat.from(c).notify(id, aviso);
    }
}
