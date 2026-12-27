package io.github.jeancunha.saidai.tela;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.databinding.FragmentHojeBinding;
import io.github.jeancunha.saidai.databinding.ItemAppBinding;
import io.github.jeancunha.saidai.monitor.Permissoes;
import io.github.jeancunha.saidai.nucleo.Decisao;
import io.github.jeancunha.saidai.nucleo.Motor;
import io.github.jeancunha.saidai.nucleo.Regra;

/** Quanto já foi usado hoje e quanto resta de cada app. */
public final class HojeFragment extends Fragment {

    private static final int DIAS = 7;

    private final Handler relogio = new Handler(Looper.getMainLooper());
    private final Map<String, ItemAppBinding> cartoes = new HashMap<>();
    private FragmentHojeBinding vista;

    private final Runnable batida = new Runnable() {
        @Override public void run() {
            atualizar();
            relogio.postDelayed(this, 1_000);
        }
    };

    @Override public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup pai, @Nullable Bundle salvo) {
        vista = FragmentHojeBinding.inflate(inflador, pai, false);
        vista.liberar.setOnClickListener(v -> ((PrincipalActivity) requireActivity()).irPara(R.id.aba_ajustes));
        vista.adicionar.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EscolherAppActivity.class)));
        return vista.getRoot();
    }

    @Override public void onResume() {
        super.onResume();
        vista.apps.removeAllViews();
        cartoes.clear();
        relogio.post(batida);
    }

    @Override public void onPause() {
        relogio.removeCallbacks(batida);
        super.onPause();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    private void atualizar() {
        long agora = System.currentTimeMillis();
        Controle controle = Controle.de(requireContext());
        controle.sincronizar(agora);
        List<Controle.Quadro> quadros = controle.quadros(agora);
        long total = 0;
        for (Controle.Quadro q : quadros) {
            total += q.hojeMs;
            preencher(cartoes.computeIfAbsent(q.regra.pacote, p -> criar(q.regra)), q);
        }
        vista.total.setText(Tempo.usado(total));
        vista.aviso.setVisibility(Permissoes.essenciais(requireContext()) ? View.GONE : View.VISIBLE);
        vista.semana.mostrar(controle.ultimosDias(DIAS, LocalDate.now().toEpochDay()));
    }

    private ItemAppBinding criar(Regra regra) {
        ItemAppBinding item = ItemAppBinding.inflate(getLayoutInflater(), vista.apps, true);
        try {
            item.icone.setImageDrawable(requireContext().getPackageManager().getApplicationIcon(regra.pacote));
        } catch (PackageManager.NameNotFoundException e) {
            item.icone.setImageResource(R.drawable.ic_app_ausente);
            item.icone.setTag(regra.pacote);
        }
        item.cartao.setOnClickListener(v -> Porteiro.pedir(requireContext(),
                () -> startActivity(RegraActivity.abrir(requireContext(), regra.pacote))));
        return item;
    }

    private void preencher(ItemAppBinding item, Controle.Quadro q) {
        Decisao d = q.decisao;
        item.nome.setText(getString(R.string.dois_pontos, q.regra.nome,
                getString(R.string.app_usado, Tempo.usado(q.hojeMs))));
        item.situacao.setText(situacao(q));
        item.regra.setText(Descricao.regra(requireContext(), q.regra));

        boolean parado = !d.permitido;
        item.cartao.setCardBackgroundColor(cor(parado ? R.color.parado : R.color.cartao));
        item.nome.setTextColor(cor(parado ? R.color.sobre_parado_fraca : R.color.tinta_fraca));
        item.regra.setTextColor(cor(parado ? R.color.sobre_parado_fraca : R.color.tinta_fraca));
        item.situacao.setTextColor(cor(parado ? R.color.sobre_parado : R.color.tinta));

        if (item.icone.getTag() != null) {
            item.icone.setImageTintList(ColorStateList.valueOf(cor(parado ? R.color.sobre_parado_fraca : R.color.tinta_fraca)));
        }

        boolean temBarra = q.regra.ativa && d.permitido && d.motivo == Decisao.Motivo.LIVRE;
        item.barra.setVisibility(temBarra ? View.VISIBLE : View.GONE);
        if (temBarra) {
            long sobraDoLimite = d.restanteMs;
            long usado = q.regra.modo.temCiclo() ? q.cicloMs : q.cotaMs;
            long cheio = Math.max(1, usado + sobraDoLimite);
            item.barra.setProgressCompat((int) (1000 * usado / cheio), false);
            boolean acabando = sobraDoLimite <= 2 * Motor.MINUTO;
            item.barra.setIndicatorColor(cor(acabando ? R.color.amarelo : R.color.destaque));
        }
    }

    private String situacao(Controle.Quadro q) {
        Decisao d = q.decisao;
        long agora = System.currentTimeMillis();
        if (!d.permitido) return getString(R.string.app_bloqueado, Tempo.hora(d.liberaEmMs));
        switch (d.motivo) {
            case FOGUINHO: return getString(R.string.app_foguinho, Tempo.hora(agora + d.restanteMs));
            case EXTRA: return getString(R.string.app_extra, Tempo.restante(d.restanteMs));
            default: return d.restanteMs == Decisao.SEM_LIMITE ? getString(R.string.app_sem_limite)
                    : getString(R.string.app_livre, Tempo.restante(d.restanteMs));
        }
    }

    private int cor(int id) { return requireContext().getColor(id); }
}
