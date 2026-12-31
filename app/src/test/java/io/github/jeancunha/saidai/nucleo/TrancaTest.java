package io.github.jeancunha.saidai.nucleo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.jeancunha.saidai.nucleo.TelaDeRemocao.Alvo;

public class TrancaTest {

    private static final long H = 60 * Motor.MINUTO;
    private static final long T = 1_000 * H;
    private final Tranca tranca = new Tranca();

    @Test public void semSenhaEsperaUmDia() {
        tranca.ligar("");
        assertNull(tranca.senha);
        assertFalse(tranca.abrirComSenha("", T));
        assertFalse(tranca.abrirDepoisDaEspera(T));
        tranca.pedir(T);
        assertEquals(Tranca.Situacao.ESPERANDO, tranca.situacao(T + 24 * H - 1));
        assertFalse(tranca.abrirDepoisDaEspera(T + 24 * H - 1));
        assertEquals(Tranca.Situacao.PRONTA, tranca.situacao(T + 24 * H));
        assertTrue(tranca.abrirDepoisDaEspera(T + 24 * H));
        assertEquals(Tranca.Situacao.DESLIGADA, tranca.situacao(T + 24 * H));
    }

    @Test public void senhaPerdidaNaoPrendeNinguem() {
        tranca.ligar("segredo");
        tranca.pedir(T);
        assertFalse(tranca.abrirDepoisDaEspera(T + 71 * H));
        assertTrue(tranca.abrirDepoisDaEspera(T + 72 * H));
    }

    @Test public void pedidoEsquecidoVenceEPodeSerRefeito() {
        tranca.ligar("");
        tranca.pedir(T);
        assertEquals(Tranca.Situacao.LIGADA, tranca.situacao(T + 48 * H));
        assertFalse(tranca.abrirDepoisDaEspera(T + 48 * H));
        tranca.pedir(T + 48 * H);
        assertEquals(Tranca.Situacao.ESPERANDO, tranca.situacao(T + 49 * H));
    }

    @Test public void pedirDeNovoNaoReiniciaAEspera() {
        tranca.ligar("");
        tranca.pedir(T);
        tranca.pedir(T + 10 * H);
        assertEquals(T + 24 * H, tranca.prontaEm());
        tranca.desistir();
        assertEquals(Tranca.Situacao.LIGADA, tranca.situacao(T + 25 * H));
    }

    @Test public void senhaCertaAbreEErradaNao() {
        tranca.ligar("segredo");
        assertFalse(tranca.senha.contains("segredo"));
        assertFalse(tranca.abrirComSenha("Segredo", T));
        assertTrue(tranca.ligada);
        assertTrue(tranca.abrirComSenha("segredo", T));
        assertFalse(tranca.ligada);
        assertNull(tranca.senha);
    }

    @Test public void chutarSenhaFicaCadaVezMaisLento() {
        tranca.ligar("segredo");
        for (int i = 0; i < 5; i++) assertFalse(tranca.abrirComSenha("x" + i, T));
        assertEquals(T + Motor.MINUTO, tranca.castigoAte);
        assertFalse("nem a certa vale durante a pausa", tranca.abrirComSenha("segredo", T + 1));
        assertFalse(tranca.abrirComSenha("y", T + Motor.MINUTO));
        assertEquals(T + 3 * Motor.MINUTO, tranca.castigoAte);
        assertTrue(tranca.abrirComSenha("segredo", T + 3 * Motor.MINUTO));
    }

    @Test public void mesmaSenhaGeraResumosDiferentes() {
        assertNotEquals(Senha.resumir("abc1"), Senha.resumir("abc1"));
    }

    private static final TelaDeRemocao TELAS = new TelaDeRemocao("Saidaí",
            Map.of(Alvo.GUARDA, "fecha as telas usadas", Alvo.ADMINISTRADOR, "não apaga nem bloqueia"));
    private static final Set<Alvo> TUDO = EnumSet.allOf(Alvo.class);

    private static void fecha(String... textos) { assertTrue(TELAS.perigosa(List.of(textos), TUDO)); }

    private static void deixa(String... textos) { assertFalse(TELAS.perigosa(List.of(textos), TUDO)); }

    @Test public void fechaAsTelasQueRemovemOApp() {
        fecha("Informações do aplicativo", "Saidaí", "Abrir", "Desinstalar", "Forçar parada");
        fecha("Informações do app", "Saidaí", "FORÇAR INTERRUPÇÃO");
        fecha("App info", "Saidaí", "Uninstall", "Force stop");
        fecha("Saidaí", "Armazenamento", "Limpar dados", "Limpar cache");
        fecha("Quer desinstalar este app?", "Saidaí");
        fecha("Administradores do dispositivo", "Saidaí");
        fecha("Usage access", "Saidaí", "Permit usage access");
        fecha("App usage data", "Saidaí", "Permit access to app usage data");
        fecha("Dados de uso do app", "Saidaí");
        fecha("Acesso a dados de uso", "Saidaí");
        fecha("Acesso ao uso", "Saidaí");
        fecha("Aparecer em cima", "Saidaí");
        fecha("Sobrepor a outros apps", "Saidaí");
        fecha("Display over other apps", "Saidaí");
        fecha("Saidaí", "Com a trava ligada, este serviço fecha as telas usadas para remover o app");
    }

    @Test public void deixaUsarOCelularNormalmente() {
        deixa("Aplicativos", "Instagram", "Saidaí", "WhatsApp");
        deixa("Informações do aplicativo", "Instagram", "Desinstalar", "Forçar parada");
        deixa("Acessibilidade", "Apps instalados", "Saidaí", "Desativado", "TalkBack");
        deixa("Saidaí", "Quer atualizar este app?", "Atualizar", "Cancelar");
        deixa("Notificações do app", "Saidaí", "Permitir notificações");
        deixa("Acesso especial", "Acesso ao uso", "Aparecer em cima", "Administradores do dispositivo");
        deixa("Saidaíndo", "Desinstalar");
    }

    @Test public void protecaoQueCaiuPodeSerReligada() {
        Set<Alvo> semAdmin = EnumSet.of(Alvo.APP, Alvo.GUARDA);
        assertFalse(TELAS.perigosa(List.of("Ativar administrador do dispositivo?", "Saidaí",
                "O Saidaí não apaga nem bloqueia o celular"), semAdmin));
        assertFalse(TELAS.perigosa(List.of("Acesso ao uso", "Saidaí"), semAdmin));
    }

    @Test public void vpnSoImportaComOFiltroLigado() {
        List<String> tela = List.of("Saidaí", "Você está conectado à VPN", "Desconectar");
        assertTrue(TELAS.perigosa(tela, TUDO));
        assertFalse(TELAS.perigosa(tela, EnumSet.complementOf(EnumSet.of(Alvo.VPN))));
        deixa("Solicitação de conexão", "Saidaí quer configurar uma conexão VPN", "OK", "Cancelar");
    }
}
