package io.github.jeancunha.saidai.monitor;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Trava;
import io.github.jeancunha.saidai.nucleo.TelaDeRemocao;
import io.github.jeancunha.saidai.nucleo.TelaDeRemocao.Alvo;
import io.github.jeancunha.saidai.tela.TravaActivity;

/**
 * Com a trava ligada, sai das telas do sistema usadas para remover o Saidaí.
 *
 * <p>O arquivo xml/guarda.xml limita o serviço às Configurações, ao instalador e ao aviso de VPN. O
 * Android nem entrega o que acontece nos outros apps, e nada do que é lido aqui é guardado.
 */
public final class GuardaService extends AccessibilityService {

    private static final int MAXIMO_DE_PARTES = 500;
    private static final long[] RELER_MS = {250, 800, 2_000};
    private static final long EXPLICAR_DEPOIS_MS = 600;

    private final Handler depois = new Handler(Looper.getMainLooper());
    private TelaDeRemocao telas;
    private long fechouEm;

    public static boolean ligado(Context c) {
        ComponentName guarda = new ComponentName(c, GuardaService.class);
        for (AccessibilityServiceInfo s : c.getSystemService(AccessibilityManager.class)
                .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (guarda.equals(ComponentName.unflattenFromString(s.getId()))) return true;
        }
        return false;
    }

    public static Intent pedir() { return new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS); }

    @Override protected void onServiceConnected() {
        telas = new TelaDeRemocao(getString(R.string.app_name),
                Map.of(Alvo.GUARDA, getString(R.string.guarda_marca),
                        Alvo.ADMINISTRADOR, getString(R.string.admin_marca)));
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent evento) {
        // Um evento de antes do último fechamento fala de uma tela que já saiu.
        if (telas == null || evento.getEventTime() < fechouEm || !Trava.de(this).vigiando()) return;
        List<String> textos = new ArrayList<>();
        for (CharSequence t : evento.getText()) if (t != null) textos.add(t.toString());
        CharSequence pacote = evento.getPackageName();
        if (conferir(textos, pacote)) return;
        // O Android nem sempre avisa quando o conteúdo termina de carregar, então olha de novo.
        depois.removeCallbacksAndMessages(null);
        for (long espera : RELER_MS) depois.postDelayed(() -> conferir(new ArrayList<>(), pacote), espera);
    }

    /** Fecha a tela da frente se for de remoção. */
    private boolean conferir(List<String> textos, CharSequence pacote) {
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        // A janela da frente pode já ser outra, até a do próprio Saidaí.
        if (raiz != null && TextUtils.equals(raiz.getPackageName(), pacote)) ler(raiz, textos);
        if (!telas.perigosa(textos, protegidos())) return false;

        depois.removeCallbacksAndMessages(null);
        fechouEm = SystemClock.uptimeMillis();
        performGlobalAction(GLOBAL_ACTION_HOME);
        // Ir para o início leva um instante; aberta junto, a explicação ficaria escondida atrás dele.
        depois.postDelayed(() -> startActivity(TravaActivity.barrado(this)), EXPLICAR_DEPOIS_MS);
        return true;
    }

    @Override public void onDestroy() {
        depois.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private Set<Alvo> protegidos() {
        Set<Alvo> alvos = EnumSet.of(Alvo.APP, Alvo.GUARDA);
        if (Administrador.ativo(this)) alvos.add(Alvo.ADMINISTRADOR);
        if (Permissoes.essenciais(this)) alvos.add(Alvo.PERMISSOES);
        if (Controle.de(this).sites().ligado && FiltroService.rodando()) alvos.add(Alvo.VPN);
        return alvos;
    }

    @Override public void onInterrupt() { }

    private static void ler(AccessibilityNodeInfo raiz, List<String> textos) {
        Deque<AccessibilityNodeInfo> fila = new ArrayDeque<>();
        fila.add(raiz);
        for (int i = 0; i < MAXIMO_DE_PARTES && !fila.isEmpty(); i++) {
            AccessibilityNodeInfo no = fila.poll();
            if (no.getText() != null) textos.add(no.getText().toString());
            if (no.getContentDescription() != null) textos.add(no.getContentDescription().toString());
            for (int k = 0; k < no.getChildCount(); k++) {
                AccessibilityNodeInfo filho = no.getChild(k);
                if (filho != null) fila.add(filho);
            }
        }
    }
}
