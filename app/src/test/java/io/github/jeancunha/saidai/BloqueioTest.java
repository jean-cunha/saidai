package io.github.jeancunha.saidai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.AppOpsManager;
import android.app.Application;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.os.HandlerThread;
import android.os.Process;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowSettings;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.shadows.ShadowUsageStatsManager;
import org.robolectric.util.ReflectionHelpers;

import java.util.List;
import java.util.Set;

import io.github.jeancunha.saidai.dados.Arquivos;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.monitor.MonitorService;
import io.github.jeancunha.saidai.nucleo.Decisao;
import io.github.jeancunha.saidai.nucleo.Foguinho;
import io.github.jeancunha.saidai.nucleo.ListaDeSites;
import io.github.jeancunha.saidai.nucleo.Momento;
import io.github.jeancunha.saidai.nucleo.Regra;
import io.github.jeancunha.saidai.tela.BloqueioActivity;

/** Do evento do Android até a tela de bloqueio, passando pela gravação em disco. */
@RunWith(RobolectricTestRunner.class)
public class BloqueioTest {

    private static final long MIN = 60_000;
    private static final String INSTAGRAM = "com.instagram.android";

    private final Application app = ApplicationProvider.getApplicationContext();
    private final long agora = System.currentTimeMillis();
    private ShadowUsageStatsManager uso;

    @Before public void preparar() {
        // O simulador inventa uma hora da rede; aqui vale a do aparelho.
        ShadowSystemClock.setNetworkTimeAvailable(false);
        reabrir();
        uso = shadowOf(app.getSystemService(UsageStatsManager.class));
        shadowOf(app.getSystemService(AppOpsManager.class)).setMode(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.getPackageName(),
                AppOpsManager.MODE_ALLOWED);
        ShadowSettings.setCanDrawOverlays(true);
    }

    /** Simula o processo morrer: a próxima leitura vem do disco. */
    private static void reabrir() { ReflectionHelpers.setStaticField(Controle.class, "instancia", null); }

    private void evento(long quando, int tipo) {
        uso.addEvent(ShadowUsageStatsManager.EventBuilder.buildEvent().setTimeStamp(quando)
                .setEventType(tipo).setPackage(INSTAGRAM).setClass("Feed").build());
    }

    private Controle.Quadro ver(long quando) { return Controle.de(app).quadro(INSTAGRAM, quando); }

    private void semFoguinhoNemTeto() {
        Controle.de(app).salvarRegra(new Regra(INSTAGRAM, "Instagram", true, Regra.Modo.CICLO, 20, 60, 60));
    }

    @Test public void vinteMinutosAbertoBloqueiaEContinuaBloqueadoDepoisDeReabrir() {
        semFoguinhoNemTeto();
        Controle.de(app).sincronizar(agora);
        evento(agora + 1_000, UsageEvents.Event.ACTIVITY_RESUMED);
        for (long t = agora + 1_000; t <= agora + 10 * MIN; t += 1_000) Controle.de(app).sincronizar(t);
        assertTrue(ver(agora + 10 * MIN).decisao.permitido);

        // O sistema mata o app no meio do uso; ao voltar, o intervalo perdido é contado.
        Controle.de(app).gravar(agora + 10 * MIN);
        reabrir();
        long fim = agora + 22 * MIN;
        Controle.de(app).sincronizar(fim);
        assertFalse(ver(fim).decisao.permitido);
        assertEquals(Decisao.Motivo.CICLO, ver(fim).decisao.motivo);

        Controle.de(app).gravar(fim);
        reabrir();
        assertFalse(ver(fim).decisao.permitido);
    }

    @Test public void desafioLiberaENaoPodeSerRepetidoParaAcumular() {
        Controle.de(app).salvarMomento(new Momento("x", "Sempre", true, 0, 0, Momento.TODOS_OS_DIAS, 0));
        assertTrue(Controle.de(app).algoBloqueado(agora));
        assertTrue(Controle.de(app).cumprirDesafio(INSTAGRAM, agora));
        assertEquals(Decisao.Motivo.EXTRA, ver(agora).decisao.motivo);
        assertFalse(Controle.de(app).cumprirDesafio(INSTAGRAM, agora));
        // Com tempo extra correndo, as regras continuam protegidas.
        assertTrue(Controle.de(app).algoBloqueado(agora));
    }

    @Test public void configuracaoSobreviveAoReabrir() {
        Controle.de(app).salvarFoguinho(new Foguinho(true, 23 * 60));
        Controle.de(app).salvarMomento(new Momento("x", "Aula", true, 780, 900, 0b11111, 5));
        Controle.de(app).removerRegra(INSTAGRAM);
        reabrir();
        assertEquals(23 * 60, Controle.de(app).foguinho().inicioMin());
        assertEquals("Aula", Controle.de(app).momento("x").nome);
        assertEquals(5, Controle.de(app).momento("x").limiteMin);
        assertNull(ver(agora));
    }

    @Test public void siteDoAppSegueOBloqueioDoApp() {
        Controle c = Controle.de(app);
        ListaDeSites lista = Arquivos.sites(app);
        semFoguinhoNemTeto();
        assertFalse(c.barrarSite("www.instagram.com", lista, agora));
        c.salvarMomento(new Momento("x", "Sempre", true, 0, 0, Momento.TODOS_OS_DIAS, 0));
        assertTrue(c.barrarSite("www.instagram.com", lista, agora));
        assertFalse(c.barrarSite("wikipedia.org", lista, agora));
        c.salvarSites(c.sites().comSitesDosApps(false).comMeus(List.of("exemplo.com")));
        assertFalse(c.barrarSite("www.instagram.com", lista, agora));
        assertTrue(c.barrarSite("loja.exemplo.com", lista, agora));
        assertTrue(c.barrarSite("dns.google", lista, agora));
        reabrir();
        assertEquals(List.of("exemplo.com"), Controle.de(app).sites().meus);
    }

    /** Quem instalou a etapa 1 tem uma configuração sem sites nem linguagens. */
    @Test public void atualizarDaVersaoAnteriorMantemAsRegras() {
        app.getSharedPreferences("saidai", 0).edit().putString("config",
                "{\"regras\":[{\"pacote\":\"" + INSTAGRAM + "\",\"nome\":\"Instagram\",\"ativa\":true,"
                        + "\"modo\":\"TETO\",\"uso\":15,\"pausa\":30,\"teto\":45}],\"momentos\":[],"
                        + "\"foguinho\":{\"ativo\":true,\"inicio\":1430}}").commit();
        reabrir();
        assertEquals(45, ver(agora).regra.tetoMin);
        assertFalse(Controle.de(app).sites().ligado);
        assertEquals(Set.of("Java"), Controle.de(app).linguagens());
    }

    /** Na 0.3.0, quem tocou em Java para escolher acabou tirando o Java. */
    @Test public void escolhaTrocadaDaVersaoAnteriorVoltaParaJava() {
        app.getSharedPreferences("saidai", 0).edit().putString("config", "{\"regras\":[],\"momentos\":[],"
                + "\"foguinho\":{\"ativo\":true,\"inicio\":1430},"
                + "\"linguagens\":[\"Python\",\"JavaScript\",\"C\",\"SQL\"]}").commit();
        reabrir();
        assertEquals(Set.of("Java"), Controle.de(app).linguagens());
        Controle.de(app).salvarLinguagens(Set.of("SQL"));
        reabrir();
        assertEquals(Set.of("SQL"), Controle.de(app).linguagens());
    }

    @Test public void servicoAbreAPlacaQuandoOAppBloqueadoEstaNaFrente() {
        Controle.de(app).salvarMomento(new Momento("x", "Sempre", true, 0, 0, Momento.TODOS_OS_DIAS, 0));
        evento(agora - 1_000, UsageEvents.Event.ACTIVITY_RESUMED);
        MonitorService servico = Robolectric.buildService(MonitorService.class).create().startCommand(0, 1).get();
        HandlerThread linha = ReflectionHelpers.getField(servico, "linha");
        shadowOf(linha.getLooper()).idle();

        Intent aberta = shadowOf(app).getNextStartedActivity();
        assertNotNull("A tela de bloqueio deveria abrir", aberta);
        assertEquals(BloqueioActivity.class.getName(), aberta.getComponent().getClassName());
        assertEquals(INSTAGRAM, aberta.getStringExtra("pacote"));
    }

    @Test public void servicoNaoIncomodaQuemEstaDentroDoLimite() {
        semFoguinhoNemTeto();
        evento(agora - 1_000, UsageEvents.Event.ACTIVITY_RESUMED);
        MonitorService servico = Robolectric.buildService(MonitorService.class).create().startCommand(0, 1).get();
        HandlerThread linha = ReflectionHelpers.getField(servico, "linha");
        shadowOf(linha.getLooper()).idle();
        assertNull(shadowOf(app).getNextStartedActivity());
    }
}
