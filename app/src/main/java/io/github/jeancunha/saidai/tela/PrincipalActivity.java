package io.github.jeancunha.saidai.tela;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.databinding.ActivityPrincipalBinding;
import io.github.jeancunha.saidai.monitor.FiltroService;
import io.github.jeancunha.saidai.monitor.MonitorService;

public final class PrincipalActivity extends BaseActivity {

    private ActivityPrincipalBinding vista;

    @Override protected void onCreate(@Nullable Bundle salvo) {
        super.onCreate(salvo);
        vista = ActivityPrincipalBinding.inflate(getLayoutInflater());
        mostrar(vista.raiz, false);
        vista.navegacao.setOnItemSelectedListener(item -> {
            trocar(item.getItemId());
            return true;
        });
        vista.navegacao.setOnItemReselectedListener(item -> { });
        if (salvo == null) trocar(R.id.aba_hoje);
    }

    @Override protected void onResume() {
        super.onResume();
        MonitorService.ligar(this);
        FiltroService.ajustar(this);
    }

    void irPara(int aba) { vista.navegacao.setSelectedItemId(aba); }

    private void trocar(int aba) {
        Fragment nova = aba == R.id.aba_momentos ? new MomentosFragment()
                : aba == R.id.aba_sites ? new SitesFragment()
                : aba == R.id.aba_ajustes ? new AjustesFragment() : new HojeFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.conteudo, nova).commit();
    }
}
