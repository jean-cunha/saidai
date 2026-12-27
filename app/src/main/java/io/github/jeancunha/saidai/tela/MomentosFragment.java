package io.github.jeancunha.saidai.tela;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.databinding.FragmentMomentosBinding;
import io.github.jeancunha.saidai.databinding.ItemMomentoBinding;
import io.github.jeancunha.saidai.nucleo.Foguinho;
import io.github.jeancunha.saidai.nucleo.Momento;

/** Horários com limite próprio e a janela do foguinho. */
public final class MomentosFragment extends Fragment {

    private FragmentMomentosBinding vista;

    @Override public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup pai, @Nullable Bundle salvo) {
        vista = FragmentMomentosBinding.inflate(inflador, pai, false);
        vista.novo.setOnClickListener(v -> Porteiro.pedir(requireContext(),
                () -> startActivity(MomentoActivity.abrir(requireContext(), null))));
        vista.foguinhoHorario.setOnClickListener(v -> Porteiro.pedir(requireContext(), () ->
                Relogio.escolher(getParentFragmentManager(), controle().foguinho().inicioMin(), minutos -> {
                    controle().salvarFoguinho(new Foguinho(true, minutos));
                    atualizar();
                })));
        return vista.getRoot();
    }

    @Override public void onResume() {
        super.onResume();
        atualizar();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    private Controle controle() { return Controle.de(requireContext()); }

    private void atualizar() {
        Foguinho fogo = controle().foguinho();
        vista.foguinho.setOnCheckedChangeListener(null);
        vista.foguinho.setChecked(fogo.ativo());
        vista.foguinho.setOnCheckedChangeListener((b, ligado) -> {
            Porteiro.pedir(requireContext(),
                    () -> controle().salvarFoguinho(new Foguinho(ligado, fogo.inicioMin())));
            atualizar();
        });
        vista.foguinhoTexto.setText(fogo.ativo() ? getString(R.string.foguinho_texto,
                Tempo.hora(fogo.inicioMin()), Tempo.hora(fogo.fimMin())) : getString(R.string.foguinho_desligado));
        vista.foguinhoHorario.setVisibility(fogo.ativo() ? View.VISIBLE : View.GONE);

        vista.lista.removeAllViews();
        for (Momento m : controle().momentos()) {
            ItemMomentoBinding item = ItemMomentoBinding.inflate(getLayoutInflater(), vista.lista, true);
            item.nome.setText(m.nome);
            item.horario.setText(getString(R.string.momento_horario, Tempo.hora(m.inicioMin), Tempo.hora(m.fimMin)));
            item.detalhe.setText(Descricao.momento(requireContext(), m));
            item.chave.setContentDescription(m.nome);
            item.chave.setChecked(m.ativo);
            item.chave.setOnCheckedChangeListener((b, ligado) -> {
                Porteiro.pedir(requireContext(), () -> controle().salvarMomento(new Momento(
                        m.id, m.nome, ligado, m.inicioMin, m.fimMin, m.dias, m.limiteMin)));
                vista.lista.post(this::atualizarSeVisivel);
            });
            item.cartao.setOnClickListener(v -> Porteiro.pedir(requireContext(),
                    () -> startActivity(MomentoActivity.abrir(requireContext(), m.id))));
        }
    }

    private void atualizarSeVisivel() {
        if (vista != null) atualizar();
    }
}
