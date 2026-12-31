package io.github.jeancunha.saidai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.AppOpsManager;
import android.app.Application;
import android.app.Notification;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.os.Process;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowSettings;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import io.github.jeancunha.saidai.dados.Arquivos;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Trava;
import io.github.jeancunha.saidai.monitor.Administrador;
import io.github.jeancunha.saidai.monitor.Avisos;
import io.github.jeancunha.saidai.monitor.GuardaService;
import io.github.jeancunha.saidai.nucleo.Estado;
import io.github.jeancunha.saidai.nucleo.Foguinho;
import io.github.jeancunha.saidai.nucleo.Momento;
import io.github.jeancunha.saidai.nucleo.Problema;
import io.github.jeancunha.saidai.nucleo.Sorteio;
import io.github.jeancunha.saidai.nucleo.Tranca;
import io.github.jeancunha.saidai.tela.BloqueioActivity;
import io.github.jeancunha.saidai.tela.DesafioActivity;
import io.github.jeancunha.saidai.tela.EscolherAppActivity;
import io.github.jeancunha.saidai.tela.MomentoActivity;
import io.github.jeancunha.saidai.tela.PrincipalActivity;
import io.github.jeancunha.saidai.tela.RegraActivity;
import io.github.jeancunha.saidai.tela.TravaActivity;

/** Abre cada tela com dados de exemplo e salva a imagem em app/build/telas. */
@RunWith(RobolectricTestRunner.class)
public class TelasTest {

    private static final String INSTAGRAM = "com.instagram.android";
    private static final String TIKTOK = "com.zhiliaoapp.musically";
    private static final long MIN = 60_000;
    private final Application app = ApplicationProvider.getApplicationContext();

    @Before public void preparar() {
        // O simulador inventa uma hora da rede; aqui vale a do aparelho.
        ShadowSystemClock.setNetworkTimeAvailable(false);
        ReflectionHelpers.setStaticField(Controle.class, "instancia", null);
        ReflectionHelpers.setStaticField(Trava.class, "instancia", null);
        shadowOf(app.getSystemService(AppOpsManager.class)).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(), app.getPackageName(), AppOpsManager.MODE_ALLOWED);
        ShadowSettings.setCanDrawOverlays(true);
        Object dados = ReflectionHelpers.getField(Controle.de(app), "dados");
        Map<String, Estado> estados = ReflectionHelpers.getField(dados, "estados");
        // Perto da meia-noite, muda a janela do foguinho para o resultado não depender da hora do teste.
        if (LocalTime.now().getHour() == 23) Controle.de(app).salvarFoguinho(new Foguinho(true, 12 * 60));
        long agora = System.currentTimeMillis();
        long hoje = LocalDate.now(ZoneId.systemDefault()).toEpochDay();
        long[] passado = {64, 81, 47, 95, 58, 38};
        Estado insta = new Estado();
        insta.dia = hoje;
        insta.cotaMs = 13 * MIN;
        insta.cicloMs = 13 * MIN;
        insta.ultimoUsoMs = agora;
        insta.historico.put(hoje, 13 * MIN);
        for (int i = 0; i < 6; i++) insta.historico.put(hoje - 6 + i, passado[i] * MIN);
        Estado tiktok = new Estado();
        tiktok.dia = hoje;
        tiktok.cotaMs = 20 * MIN;
        tiktok.cicloMs = 20 * MIN;
        tiktok.ultimoUsoMs = agora - 9 * MIN;
        tiktok.pausaAteMs = agora + 51 * MIN - 20_000;
        tiktok.historico.put(hoje, 20 * MIN);
        estados.put(INSTAGRAM, insta);
        estados.put(TIKTOK, tiktok);
    }

    private <T extends Activity> T abrir(Class<T> tela, Intent intent) {
        T aberta = Robolectric.buildActivity(tela, intent).setup().get();
        shadowOf(Looper.getMainLooper()).idle();
        return aberta;
    }

    private Intent com(String chave, String valor) { return new Intent().putExtra(chave, valor); }

    private static void fotografar(Activity tela, String nome) throws IOException {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600));
        View raiz = tela.getWindow().getDecorView();
        Bitmap imagem = Bitmap.createBitmap(raiz.getWidth(), raiz.getHeight(), Bitmap.Config.ARGB_8888);
        raiz.draw(new Canvas(imagem));
        File pasta = new File("build/telas");
        assertTrue(pasta.isDirectory() || pasta.mkdirs());
        try (FileOutputStream saida = new FileOutputStream(new File(pasta, nome + ".png"))) {
            imagem.compress(Bitmap.CompressFormat.PNG, 100, saida);
        }
    }

    private void abas(String sufixo) throws IOException {
        PrincipalActivity tela = abrir(PrincipalActivity.class, new Intent());
        fotografar(tela, "hoje" + sufixo);
        BottomNavigationView abas = tela.findViewById(R.id.navegacao);
        abas.setSelectedItemId(R.id.aba_momentos);
        fotografar(tela, "momentos" + sufixo);
        abas.setSelectedItemId(R.id.aba_sites);
        fotografar(tela, "sites" + sufixo);
        abas.setSelectedItemId(R.id.aba_ajustes);
        fotografar(tela, "ajustes" + sufixo);
    }

    @Test public void abasNoClaro() throws IOException { abas(""); }

    @Test public void abasNoEscuro() throws IOException {
        RuntimeEnvironment.setQualifiers("+night");
        abas("-escuro");
    }

    @Test public void semPermissao() throws IOException {
        ShadowSettings.setCanDrawOverlays(false);
        PrincipalActivity tela = abrir(PrincipalActivity.class, new Intent());
        assertEquals(View.VISIBLE, tela.findViewById(R.id.aviso).getVisibility());
        fotografar(tela, "sem-permissao");
        tela.findViewById(R.id.liberar).performClick();
        fotografar(tela, "ajustes-sem-permissao");
    }

    @Test public void letraGrandeEmTelaPequena() throws IOException {
        RuntimeEnvironment.setQualifiers("w360dp-h640dp-xhdpi");
        RuntimeEnvironment.setFontScale(1.3f);
        fotografar(abrir(PrincipalActivity.class, new Intent()), "hoje-pequena");
        fotografar(abrir(BloqueioActivity.class, com("pacote", TIKTOK)), "bloqueio-pequena");
        fotografar(abrir(RegraActivity.class, com("pacote", INSTAGRAM)), "regra-pequena");
    }

    @Test public void placaDeBloqueio() throws IOException {
        BloqueioActivity tela = abrir(BloqueioActivity.class, com("pacote", TIKTOK));
        fotografar(tela, "bloqueio");
        tela.findViewById(R.id.sair).performClick();
        assertEquals(Intent.CATEGORY_HOME, shadowOf(app).getNextStartedActivity().getCategories().iterator().next());
        assertTrue(tela.isFinishing());
    }

    @Test public void contasCertasLiberamOApp() throws IOException {
        DesafioActivity tela = abrir(DesafioActivity.class, com("pacote", TIKTOK));
        fotografar(tela, "desafio");
        tela.findViewById(R.id.contas).performClick();
        fotografar(tela, "desafio-contas");
        TextView resposta = tela.findViewById(R.id.resposta);
        resposta.setText("1");
        tela.findViewById(R.id.conferir).performClick();
        for (int i = 0; i < 5; i++) {
            String[] p = ((TextView) tela.findViewById(R.id.conta)).getText().toString().split(" ");
            int a = Integer.parseInt(p[0]);
            int b = Integer.parseInt(p[2]);
            resposta.setText(String.valueOf(p[1].equals("+") ? a + b : a * b));
            tela.findViewById(R.id.conferir).performClick();
        }
        assertTrue(tela.isFinishing());
        assertTrue(Controle.de(app).quadro(TIKTOK, System.currentTimeMillis()).decisao.permitido);
    }

    private static Problema problemaAtual(DesafioActivity tela) {
        String codigo = ((TextView) tela.findViewById(R.id.codigo)).getText().toString();
        String enunciado = ((TextView) tela.findViewById(R.id.enunciado)).getText().toString();
        for (Problema p : Arquivos.problemas(tela)) {
            if (p.codigo.equals(codigo) && (p.saida == null || enunciado.contains(p.saida))) return p;
        }
        throw new AssertionError("Problema fora do banco: " + codigo);
    }

    private static void responder(DesafioActivity tela, Problema p, boolean certo) {
        if (p.multiplaEscolha()) {
            ViewGroup opcoes = tela.findViewById(R.id.alternativas);
            for (int i = 0; i < opcoes.getChildCount(); i++) {
                TextView opcao = (TextView) opcoes.getChildAt(i);
                if (opcao.getText().toString().equals(p.resposta) == certo) {
                    opcao.performClick();
                    return;
                }
            }
        }
        ((TextView) tela.findViewById(R.id.saida)).setText(certo ? p.resposta : "nunca");
        tela.findViewById(R.id.responder).performClick();
    }

    @Test public void programarLiberaOAppEErrarFazEsperar() throws IOException {
        DesafioActivity tela = abrir(DesafioActivity.class, com("pacote", TIKTOK));
        tela.findViewById(R.id.programar).performClick();
        fotografar(tela, "programar");
        responder(tela, problemaAtual(tela), false);
        assertFalse(tela.findViewById(R.id.proximo).isEnabled());
        fotografar(tela, "programar-errou");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(11));
        assertTrue(tela.findViewById(R.id.proximo).isEnabled());
        tela.findViewById(R.id.proximo).performClick();
        for (int i = 0; i < 2; i++) {
            assertFalse(tela.isFinishing());
            responder(tela, problemaAtual(tela), true);
            if (i == 0) fotografar(tela, "programar-acertou");
            tela.findViewById(R.id.proximo).performClick();
        }
        assertTrue(tela.isFinishing());
        assertTrue(Controle.de(app).quadro(TIKTOK, System.currentTimeMillis()).decisao.permitido);
    }

    @Test public void soCaiALinguagemMarcada() throws IOException {
        PrincipalActivity tela = abrir(PrincipalActivity.class, new Intent());
        ((BottomNavigationView) tela.findViewById(R.id.navegacao)).setSelectedItemId(R.id.aba_ajustes);
        shadowOf(Looper.getMainLooper()).idle();
        ViewGroup chips = tela.findViewById(R.id.linguagens);
        assertTrue(((Chip) chips.getChildAt(0)).isChecked());
        assertFalse(((Chip) chips.getChildAt(1)).isChecked());
        ScrollView rolagem = (ScrollView) chips.getParent().getParent();
        rolagem.scrollTo(0, chips.getTop() - 300);
        fotografar(tela, "linguagens-java");
        chips.getChildAt(0).performClick();
        assertTrue("a última marcada não pode sair", ((Chip) chips.getChildAt(0)).isChecked());

        Sorteio sorteio = Arquivos.sorteio(app, Arquivos.problemas(app));
        for (int nivel = 1; nivel <= 3; nivel++) {
            for (int i = 0; i < 300; i++) {
                assertEquals("Java", sorteio.proximo(Controle.de(app).linguagens(), nivel).linguagem);
            }
        }
        chips.getChildAt(4).performClick();
        assertEquals(java.util.Set.of("Java", "SQL"), Controle.de(app).linguagens());
        fotografar(tela, "linguagens-duas");
    }

    @Test public void alternativasCabemNaTela() throws IOException {
        // Força um problema de múltipla escolha para conferir o visual.
        for (int volta = 0; volta < 60; volta++) {
            DesafioActivity tela = abrir(DesafioActivity.class, com("pacote", TIKTOK));
            tela.findViewById(R.id.programar).performClick();
            if (problemaAtual(tela).multiplaEscolha()) {
                fotografar(tela, "programar-alternativas");
                return;
            }
        }
        throw new AssertionError("Nenhuma múltipla escolha em 60 sorteios");
    }

    @Test public void sitesComListaEFiltroParado() throws IOException {
        PrincipalActivity tela = abrir(PrincipalActivity.class, new Intent());
        ((BottomNavigationView) tela.findViewById(R.id.navegacao)).setSelectedItemId(R.id.aba_sites);
        shadowOf(Looper.getMainLooper()).idle();
        ((TextView) tela.findViewById(R.id.campo)).setText("https://www.Exemplo.com/x");
        tela.findViewById(R.id.adicionar).performClick();
        assertEquals(List.of("exemplo.com"), Controle.de(app).sites().meus);
        Controle.de(app).salvarSites(Controle.de(app).sites().comLigado(true));

        // Afrouxar pede desafio e não muda nada antes dele.
        ((CompoundButton) tela.findViewById(R.id.adultos)).performClick();
        assertTrue(Controle.de(app).sites().adultos);
        assertEquals(DesafioActivity.class.getName(),
                shadowOf(tela).getNextStartedActivity().getComponent().getClassName());
        fotografar(tela, "sites-parado");
    }

    private void ligarProtecoes() {
        shadowOf(app.getSystemService(DevicePolicyManager.class)).setActiveAdmin(Administrador.nome(app));
        AccessibilityServiceInfo guarda = new AccessibilityServiceInfo();
        ReflectionHelpers.callInstanceMethod(guarda, "setComponentName", ReflectionHelpers.ClassParameter.from(
                ComponentName.class, new ComponentName(app, GuardaService.class)));
        shadowOf(app.getSystemService(AccessibilityManager.class))
                .setEnabledAccessibilityServiceList(List.of(guarda));
    }

    @Test public void travaDoInicioAoFim() throws IOException {
        TravaActivity tela = abrir(TravaActivity.class, new Intent());
        assertFalse(tela.findViewById(R.id.principal).isEnabled());
        fotografar(tela, "trava-passos");

        ligarProtecoes();
        tela = abrir(TravaActivity.class, new Intent());
        fotografar(tela, "trava-pronta-para-ligar");
        TextView senha = tela.findViewById(R.id.senha);
        senha.setText("abc");
        tela.findViewById(R.id.principal).performClick();
        assertFalse("senha curta", Trava.de(app).vigiando());
        senha.setText("abcd");
        tela.findViewById(R.id.principal).performClick();
        assertTrue(Trava.de(app).vigiando());
        assertTrue(Trava.de(app).temSenha());
        fotografar(tela, "trava-ligada");

        tela.findViewById(R.id.segunda).performClick();
        fotografar(tela, "trava-esperando");

        // A trava sobrevive ao processo morrer.
        ReflectionHelpers.setStaticField(Trava.class, "instancia", null);
        assertTrue(Trava.de(app).vigiando());
        tela = abrir(TravaActivity.class, new Intent().putExtra("barrado", true));
        fotografar(tela, "trava-barrado");
        senha = tela.findViewById(R.id.senha);
        senha.setText("errada");
        tela.findViewById(R.id.principal).performClick();
        assertTrue(Trava.de(app).vigiando());
        senha.setText("abcd");
        tela.findViewById(R.id.principal).performClick();
        assertFalse(Trava.de(app).vigiando());
        assertFalse(Administrador.ativo(app));
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        assertEquals(View.GONE, tela.findViewById(R.id.placa).getVisibility());

        while (shadowOf(tela).getNextStartedActivity() != null) { /* limpa */ }
        tela.findViewById(R.id.segunda).performClick();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        assertEquals(Intent.ACTION_DELETE, shadowOf(tela).getNextStartedActivity().getAction());
    }

    @Test public void travaDepoisDaEspera() throws IOException {
        ligarProtecoes();
        Trava.de(app).ligar("");
        Trava.de(app).pedir();
        Object tranca = ReflectionHelpers.getField(Trava.de(app), "tranca");
        ReflectionHelpers.setField(tranca, "pedidoEm", System.currentTimeMillis() - 25 * 60 * MIN);
        assertFalse(Trava.de(app).vigiando());
        TravaActivity tela = abrir(TravaActivity.class, new Intent());
        fotografar(tela, "trava-espera-acabou");
        tela.findViewById(R.id.principal).performClick();
        assertEquals(Tranca.Situacao.DESLIGADA, Trava.de(app).situacao());
    }

    @Test public void notificacaoCabeComLetraGrande() throws IOException {
        for (float escala : new float[]{1f, 1.5f}) {
            RuntimeEnvironment.setFontScale(escala);
            Notification aviso = ReflectionHelpers.callStaticMethod(Avisos.class, "vigia",
                    ReflectionHelpers.ClassParameter.from(Context.class, app),
                    ReflectionHelpers.ClassParameter.from(String.class, "Restam 1h 05min"),
                    ReflectionHelpers.ClassParameter.from(String.class, "de Instagram"));
            Activity moldura = Robolectric.buildActivity(Activity.class).setup().get();
            LinearLayout pilha = new LinearLayout(moldura);
            pilha.setOrientation(LinearLayout.VERTICAL);
            Notification.Builder b = Notification.Builder.recoverBuilder(app, aviso);
            pilha.addView(b.createContentView().apply(moldura, pilha));
            pilha.addView(b.createBigContentView().apply(moldura, pilha));
            moldura.setContentView(pilha);
            fotografar(moldura, "notificacao-" + (int) (escala * 10));
        }
    }

    @Test public void sairDaEsperaRecomeca() throws IOException {
        var controle = Robolectric.buildActivity(DesafioActivity.class, com("pacote", TIKTOK)).setup();
        DesafioActivity tela = controle.get();
        tela.findViewById(R.id.esperar).performClick();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(110));
        fotografar(tela, "desafio-espera");
        controle.pause().resume();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(110));
        assertTrue(!tela.isFinishing());
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(11));
        assertTrue(tela.isFinishing());
    }

    @Test public void editores() throws IOException {
        fotografar(abrir(RegraActivity.class, com("pacote", INSTAGRAM)), "regra");
        fotografar(abrir(MomentoActivity.class, com("id", "acordar")), "momento");
        fotografar(abrir(EscolherAppActivity.class, new Intent()), "escolher");
    }

    @Test public void mudarRegraComAppBloqueadoPedeDesafio() {
        RegraActivity tela = abrir(RegraActivity.class, com("pacote", INSTAGRAM));
        tela.findViewById(R.id.salvar).performClick();
        assertEquals(DesafioActivity.class.getName(),
                shadowOf(app).getNextStartedActivity().getComponent().getClassName());
        assertTrue(!tela.isFinishing());
    }

    @Test public void salvarMomentoGuardaOLimite() {
        Controle.de(app).removerRegra(TIKTOK);
        MomentoActivity tela = abrir(MomentoActivity.class, com("id", "pausa"));
        tela.findViewById(R.id.salvar).performClick();
        Momento salvo = Controle.de(app).momento("pausa");
        assertEquals(10, salvo.limiteMin);
        assertEquals(Momento.TODOS_OS_DIAS, salvo.dias);
        assertTrue(tela.isFinishing());
    }
}
