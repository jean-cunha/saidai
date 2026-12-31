package io.github.jeancunha.saidai.tela;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.databinding.ActivityEscolherAppBinding;
import io.github.jeancunha.saidai.databinding.ItemEscolhaBinding;
import io.github.jeancunha.saidai.nucleo.Regra;

/** Lista os apps instalados que ainda não são vigiados. */
public final class EscolherAppActivity extends BaseActivity {

    private static final class Opcao {
        final String pacote;
        final String nome;
        final ResolveInfo info;

        Opcao(String pacote, String nome, ResolveInfo info) {
            this.pacote = pacote;
            this.nome = nome;
            this.info = info;
        }
    }

    @Override protected void onCreate(@Nullable Bundle salvo) {
        super.onCreate(salvo);
        ActivityEscolherAppBinding vista = ActivityEscolherAppBinding.inflate(getLayoutInflater());
        mostrar(vista.raiz, true);
        vista.barra.setNavigationOnClickListener(v -> finish());
        List<Opcao> opcoes = buscar();
        vista.lista.setAdapter(new ArrayAdapter<Opcao>(this, 0, opcoes) {
            @NonNull @Override public View getView(int i, @Nullable View antiga, @NonNull ViewGroup pai) {
                ItemEscolhaBinding item = antiga == null
                        ? ItemEscolhaBinding.inflate(getLayoutInflater(), pai, false)
                        : ItemEscolhaBinding.bind(antiga);
                item.nome.setText(opcoes.get(i).nome);
                item.icone.setImageDrawable(opcoes.get(i).info.loadIcon(getPackageManager()));
                return item.getRoot();
            }
        });
        vista.lista.setOnItemClickListener((l, v, i, id) -> {
            Opcao opcao = opcoes.get(i);
            Controle.de(this).salvarRegra(Regra.padrao(opcao.pacote, opcao.nome));
            startActivity(RegraActivity.abrir(this, opcao.pacote));
            finish();
        });
    }

    private List<Opcao> buscar() {
        PackageManager pm = getPackageManager();
        Set<String> pulados = new HashSet<>();
        pulados.add(getPackageName());
        for (Controle.Quadro q : Controle.de(this).quadros(Hora.agora())) {
            pulados.add(q.regra.pacote);
        }
        List<Opcao> opcoes = new ArrayList<>();
        Intent iniciais = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo info : pm.queryIntentActivities(iniciais, 0)) {
            String pacote = info.activityInfo.packageName;
            // Telefone e configurações ficam de fora: bloquear isso pode deixar alguém na mão.
            if (Essenciais.contem(this, pacote) || !pulados.add(pacote)) continue;
            opcoes.add(new Opcao(pacote, info.loadLabel(pm).toString(), info));
        }
        Collator ordem = Collator.getInstance();
        opcoes.sort((a, b) -> ordem.compare(a.nome, b.nome));
        return opcoes;
    }
}
