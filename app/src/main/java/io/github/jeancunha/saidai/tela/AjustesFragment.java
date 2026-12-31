package io.github.jeancunha.saidai.tela;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;

import java.util.LinkedHashSet;
import java.util.Set;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.dados.Trava;
import io.github.jeancunha.saidai.databinding.FragmentAjustesBinding;
import io.github.jeancunha.saidai.databinding.ItemPermissaoBinding;
import io.github.jeancunha.saidai.monitor.Permissoes;
import io.github.jeancunha.saidai.nucleo.Tranca;

/** Permissões e explicação de como o app funciona. */
public final class AjustesFragment extends Fragment {

    private FragmentAjustesBinding vista;

    /** Se o pedido direto não resolver (já foi negado antes), abre a tela do sistema. */
    private final ActivityResultLauncher<String> pedirNotificacao = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), liberada -> {
                if (liberada) atualizar(); else startActivity(Permissoes.NOTIFICAR.tela(requireContext()));
            });

    @Override public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup pai, @Nullable Bundle salvo) {
        vista = FragmentAjustesBinding.inflate(inflador, pai, false);
        vista.info.setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null))));
        vista.trava.setOnClickListener(v -> startActivity(new Intent(requireContext(), TravaActivity.class)));
        listarLinguagens();
        return vista.getRoot();
    }

    private void listarLinguagens() {
        Controle controle = Controle.de(requireContext());
        Set<String> escolhidas = controle.linguagens();
        for (String linguagem : Controle.LINGUAGENS) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_linguagem, vista.linguagens, false);
            chip.setId(View.generateViewId());
            chip.setText(linguagem);
            chip.setChecked(escolhidas.contains(linguagem));
            vista.linguagens.addView(chip);
        }
        vista.linguagens.setOnCheckedStateChangeListener((grupo, ids) -> {
            Set<String> novas = new LinkedHashSet<>();
            for (int id : ids) novas.add(((Chip) grupo.findViewById(id)).getText().toString());
            if (!novas.isEmpty()) controle.salvarLinguagens(novas);
            resumirLinguagens();
        });
        resumirLinguagens();
    }

    @Override public void onResume() {
        super.onResume();
        atualizar();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    private void atualizar() {
        if (vista == null) return;
        mostrarTrava();
        vista.permissoes.removeAllViews();
        linha(Permissoes.USO, R.string.perm_uso, R.string.perm_uso_texto);
        linha(Permissoes.SOBREPOR, R.string.perm_sobrepor, R.string.perm_sobrepor_texto);
        linha(Permissoes.NOTIFICAR, R.string.perm_notificar, R.string.perm_notificar_texto);
        linha(Permissoes.BATERIA, R.string.perm_bateria, R.string.perm_bateria_texto);
        vista.restrita.setVisibility(Permissoes.essenciais(requireContext()) ? View.GONE : View.VISIBLE);
    }

    private void resumirLinguagens() {
        vista.linguagensResumo.setText(getString(R.string.linguagens_resumo,
                Descricao.linguagens(requireContext(), Controle.de(requireContext()).linguagens())));
    }

    private void mostrarTrava() {
        Trava trava = Trava.de(requireContext());
        Tranca.Situacao s = trava.situacao();
        vista.travaResumo.setText(s == Tranca.Situacao.DESLIGADA ? getString(R.string.trava_resumo_desligada)
                : s == Tranca.Situacao.LIGADA ? getString(R.string.trava_resumo_ligada)
                : s == Tranca.Situacao.PRONTA ? getString(R.string.trava_resumo_pronta)
                : getString(R.string.trava_resumo_esperando, Tempo.restante(trava.prontaEm() - Hora.agora())));
        vista.trava.setText(s == Tranca.Situacao.DESLIGADA ? R.string.trava_configurar : R.string.trava_abrir);
    }

    private void linha(Permissoes permissao, int nome, int texto) {
        ItemPermissaoBinding item = ItemPermissaoBinding.inflate(getLayoutInflater(), vista.permissoes, true);
        boolean liberada = permissao.liberada(requireContext());
        item.nome.setText(nome);
        item.texto.setText(texto);
        item.acao.setText(liberada ? R.string.perm_ok : R.string.perm_falta);
        item.acao.setEnabled(!liberada);
        item.acao.setOnClickListener(v -> {
            if (permissao == Permissoes.NOTIFICAR && Build.VERSION.SDK_INT >= 33) {
                pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                startActivity(permissao.tela(requireContext()));
            }
        });
    }
}
