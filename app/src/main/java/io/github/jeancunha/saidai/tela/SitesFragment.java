package io.github.jeancunha.saidai.tela;

import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.OpcoesDeSites;
import io.github.jeancunha.saidai.databinding.FragmentSitesBinding;
import io.github.jeancunha.saidai.databinding.ItemSiteBinding;
import io.github.jeancunha.saidai.monitor.FiltroService;
import io.github.jeancunha.saidai.nucleo.ListaDeSites;

/** Bloqueio de sites. Apertar é livre; afrouxar custa um desafio. */
public final class SitesFragment extends Fragment {

    /** O serviço leva um instante para subir; só depois disso faz sentido dizer que ele parou. */
    private static final long TEMPO_PARA_LIGAR_MS = 1_500;

    private FragmentSitesBinding vista;

    private final ActivityResultLauncher<Intent> pedirVpn = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() == Activity.RESULT_OK) ligar();
                atualizar();
            });

    @Override public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup pai, @Nullable Bundle salvo) {
        vista = FragmentSitesBinding.inflate(inflador, pai, false);
        vista.religar.setOnClickListener(v -> pedirELigar());
        vista.adicionar.setOnClickListener(v -> adicionar());
        vista.campo.setOnEditorActionListener((v, acao, tecla) -> {
            adicionar();
            return true;
        });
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

    private void pedirELigar() {
        Intent pedido = VpnService.prepare(requireContext());
        if (pedido == null) ligar(); else pedirVpn.launch(pedido);
    }

    private void ligar() {
        controle().salvarSites(controle().sites().comLigado(true));
        FiltroService.ajustar(requireContext());
        vista.getRoot().postDelayed(this::atualizar, TEMPO_PARA_LIGAR_MS);
    }

    private void atualizar() {
        if (vista == null) return;
        OpcoesDeSites o = controle().sites();
        marcar(vista.ligar, o.ligado, ligado -> {
            if (ligado) {
                pedirELigar();
            } else {
                Porteiro.exigir(requireContext(), () -> {
                    controle().salvarSites(controle().sites().comLigado(false));
                    FiltroService.ajustar(requireContext());
                });
            }
        });
        marcar(vista.adultos, o.adultos, ligado -> mudar(ligado, x -> x.comAdultos(ligado)));
        marcar(vista.dosApps, o.sitesDosApps, ligado -> mudar(ligado, x -> x.comSitesDosApps(ligado)));

        boolean parado = o.ligado && !FiltroService.rodando();
        vista.estado.setText(!o.ligado ? R.string.sites_desligado
                : parado ? R.string.sites_parado : R.string.sites_ligado);
        vista.religar.setVisibility(parado ? View.VISIBLE : View.GONE);
        String dns = o.ligado ? FiltroService.dnsParticular(requireContext()) : null;
        vista.aviso.setVisibility(dns == null ? View.GONE : View.VISIBLE);
        if (dns != null) vista.avisoTexto.setText(getString(R.string.sites_dns_privado, dns));

        vista.lista.removeAllViews();
        for (String site : o.meus) {
            ItemSiteBinding item = ItemSiteBinding.inflate(getLayoutInflater(), vista.lista, true);
            item.nome.setText(site);
            item.tirar.setContentDescription(getString(R.string.sites_tirar, site));
            item.tirar.setOnClickListener(v -> {
                mudar(false, x -> {
                    List<String> resto = new ArrayList<>(x.meus);
                    resto.remove(site);
                    return x.comMeus(resto);
                });
                atualizar();
            });
        }
    }

    private void adicionar() {
        String site = ListaDeSites.limpar(String.valueOf(vista.campo.getText()));
        vista.caixa.setError(site == null ? getString(R.string.sites_invalido) : null);
        if (site == null) return;
        vista.campo.setText(null);
        if (!controle().sites().meus.contains(site)) {
            mudar(true, x -> {
                List<String> novos = new ArrayList<>(x.meus);
                novos.add(0, site);
                return x.comMeus(novos);
            });
        }
        atualizar();
    }

    private void mudar(boolean aperta, Function<OpcoesDeSites, OpcoesDeSites> mudanca) {
        Runnable salvar = () -> controle().salvarSites(mudanca.apply(controle().sites()));
        if (aperta) salvar.run(); else Porteiro.exigir(requireContext(), salvar);
    }

    private interface Escolha { void mudou(boolean ligado); }

    /** Depois de cada toque a tela volta a mostrar o que está valendo, e não o que foi pedido. */
    private void marcar(CompoundButton chave, boolean valor, Escolha escolha) {
        chave.setOnCheckedChangeListener(null);
        chave.setChecked(valor);
        chave.setOnCheckedChangeListener((b, ligado) -> {
            escolha.mudou(ligado);
            chave.post(this::atualizar);
        });
    }
}
