package io.github.jeancunha.saidai.tela;

import io.github.jeancunha.saidai.databinding.CampoMinutosBinding;

/** Rótulo, valor e controle deslizante de 5 em 5 minutos. */
final class CampoMinutos {

    private static final int PASSO = 5;
    private final CampoMinutosBinding vista;

    CampoMinutos(CampoMinutosBinding vista, int rotulo, int minimo, int maximo, int valor,
                 String textoDoZero, Runnable aoMudar) {
        this.vista = vista;
        vista.rotulo.setText(rotulo);
        vista.controle.setContentDescription(vista.getRoot().getContext().getString(rotulo));
        vista.controle.setValueFrom(minimo);
        vista.controle.setValueTo(maximo);
        vista.controle.setStepSize(PASSO);
        vista.controle.setLabelFormatter(v -> escrever((int) v, textoDoZero));
        int naEscala = Math.round(valor / (float) PASSO) * PASSO;
        vista.controle.setValue(Math.max(minimo, Math.min(maximo, naEscala)));
        vista.controle.addOnChangeListener((s, v, u) -> {
            vista.valor.setText(escrever((int) v, textoDoZero));
            aoMudar.run();
        });
        vista.valor.setText(escrever(valor(), textoDoZero));
    }

    int valor() { return (int) vista.controle.getValue(); }

    void mostrar(boolean visivel) {
        vista.getRoot().setVisibility(visivel ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private static String escrever(int minutos, String textoDoZero) {
        return minutos == 0 && textoDoZero != null ? textoDoZero : Tempo.minutos(minutos);
    }
}
