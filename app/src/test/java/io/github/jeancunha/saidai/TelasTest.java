package io.github.jeancunha.saidai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.AppOpsManager;
import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.os.Process;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowSettings;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Map;

import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.nucleo.Estado;
import io.github.jeancunha.saidai.nucleo.Foguinho;
import io.github.jeancunha.saidai.nucleo.Momento;
import io.github.jeancunha.saidai.tela.BloqueioActivity;
import io.github.jeancunha.saidai.tela.DesafioActivity;
import io.github.jeancunha.saidai.tela.EscolherAppActivity;
import io.github.jeancunha.saidai.tela.MomentoActivity;
import io.github.jeancunha.saidai.tela.PrincipalActivity;
import io.github.jeancunha.saidai.tela.RegraActivity;

/** Abre cada tela com dados de exemplo e salva a imagem em app/build/telas. */
@RunWith(RobolectricTestRunner.class)
public class TelasTest {

    private static final String INSTAGRAM = "com.instagram.android";
    private static final String TIKTOK = "com.zhiliaoapp.musically";
    private static final long MIN = 60_000;
    private final Application app = ApplicationProvider.getApplicationContext();

    @Before public void preparar() {
        ReflectionHelpers.setStaticField(Controle.class, "instancia", null);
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
