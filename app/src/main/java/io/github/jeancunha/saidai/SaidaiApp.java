package io.github.jeancunha.saidai;

import android.app.Application;

import io.github.jeancunha.saidai.monitor.Avisos;

public final class SaidaiApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Avisos.criarCanais(this);
    }
}
