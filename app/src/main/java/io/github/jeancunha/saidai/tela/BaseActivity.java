package io.github.jeancunha.saidai.tela;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Cuida das bordas da tela, que desde o Android 15 ficam embaixo das barras do sistema. */
abstract class BaseActivity extends AppCompatActivity {

    @Override protected void onCreate(@Nullable Bundle salvo) {
        EdgeToEdge.enable(this);
        super.onCreate(salvo);
    }

    final void mostrar(View raiz, boolean respeitarBaixo) {
        setContentView(raiz);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, bordas) -> {
            Insets b = bordas.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, respeitarBaixo ? b.bottom : 0);
            return bordas;
        });
    }
}
