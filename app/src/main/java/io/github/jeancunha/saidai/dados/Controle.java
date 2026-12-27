package io.github.jeancunha.saidai.dados;

import android.content.Context;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import io.github.jeancunha.saidai.nucleo.Decisao;
import io.github.jeancunha.saidai.nucleo.Desafio;
import io.github.jeancunha.saidai.nucleo.Estado;
import io.github.jeancunha.saidai.nucleo.Foguinho;
import io.github.jeancunha.saidai.nucleo.ListaDeSites;
import io.github.jeancunha.saidai.nucleo.Momento;
import io.github.jeancunha.saidai.nucleo.Motor;
import io.github.jeancunha.saidai.nucleo.Rastreador;
import io.github.jeancunha.saidai.nucleo.Regra;

/** Ponto único entre o serviço, as telas e as regras. Seguro para várias threads. */
public final class Controle {

    public static final List<String> LINGUAGENS = List.of("Java", "Python", "JavaScript", "C", "SQL");

    private static final long HORA = 60 * Motor.MINUTO;
    private static final long INTERVALO_DE_GRAVACAO = 10_000;
    private static Controle instancia;

    /** Retrato de um app vigiado num instante. */
    public static final class Quadro {
        public final Regra regra;
        public final Decisao decisao;
        public final long hojeMs;
        public final long cotaMs;
        public final long cicloMs;
        public final int furos;
        public final boolean naFrente;

        Quadro(Regra regra, Decisao decisao, Estado estado, boolean naFrente) {
            this.regra = regra;
            this.decisao = decisao;
            this.hojeMs = estado.totalNoDia(estado.dia);
            this.cotaMs = estado.cotaMs;
            this.cicloMs = estado.cicloMs;
            this.furos = estado.furos;
            this.naFrente = naFrente;
        }
    }

    private final Repositorio dados;
    private final LeitorDeUso leitor;
    private Rastreador rastreador;
    private long gravadoEm;

    public static synchronized Controle de(Context contexto) {
        if (instancia == null) instancia = new Controle(contexto.getApplicationContext());
        return instancia;
    }

    private Controle(Context contexto) {
        dados = new Repositorio(contexto);
        leitor = new LeitorDeUso(contexto);
    }

    private static Motor motor() { return new Motor(ZoneId.systemDefault()); }

    /** Traz a contagem até agora. Pode ser chamado de qualquer lugar, quantas vezes for. */
    public synchronized void sincronizar(long agoraMs) {
        if (rastreador == null) {
            long inicio = dados.contadoAteMs == 0 ? agoraMs
                    : Math.min(agoraMs, Math.max(dados.contadoAteMs, agoraMs - 24 * HORA));
            rastreador = new Rastreador(inicio);
            rastreador.reconstruir(leitor.ler(inicio - 3 * HORA, inicio));
        }
        if (agoraMs < rastreador.ateMs() - 2_000) rastreador.relogioVoltou(agoraMs);

        Motor motor = motor();
        rastreador.avancar(
                leitor.ler(rastreador.ateMs() - Rastreador.SOBREPOSICAO_MS, agoraMs), agoraMs,
                (pacote, inicio, duracao) -> {
                    Regra regra = dados.regras.get(pacote);
                    if (regra != null) {
                        motor.registrarUso(regra, dados.estado(pacote), dados.momentos,
                                dados.foguinho, inicio, duracao);
                    }
                });
        dados.contadoAteMs = rastreador.ateMs();
        if (Math.abs(agoraMs - gravadoEm) >= INTERVALO_DE_GRAVACAO) gravar(agoraMs);
    }

    public synchronized void gravar(long agoraMs) {
        gravadoEm = agoraMs;
        dados.salvarUso();
    }

    public synchronized List<Quadro> quadros(long agoraMs) {
        Set<String> naFrente = rastreador == null ? Set.of() : rastreador.naFrente();
        List<Quadro> lista = new ArrayList<>();
        for (Regra regra : dados.regras.values()) {
            lista.add(montar(regra, agoraMs, naFrente.contains(regra.pacote)));
        }
        return lista;
    }

    /** O retrato de um app, ou null se ele não é vigiado. */
    public synchronized Quadro quadro(String pacote, long agoraMs) {
        Regra regra = dados.regras.get(pacote);
        return regra == null ? null : montar(regra, agoraMs, false);
    }

    private Quadro montar(Regra regra, long agoraMs, boolean naFrente) {
        Estado estado = dados.estado(regra.pacote);
        Decisao decisao = motor().avaliar(regra, estado, dados.momentos, dados.foguinho, agoraMs);
        return new Quadro(regra, decisao, estado, naFrente);
    }

    /** Uso somado de todos os apps em cada um dos últimos dias, do mais antigo para hoje. */
    public synchronized long[] ultimosDias(int quantos, long hojeEpochDay) {
        long[] soma = new long[quantos];
        for (String pacote : dados.regras.keySet()) {
            Estado estado = dados.estado(pacote);
            for (int i = 0; i < quantos; i++) {
                soma[i] += estado.totalNoDia(hojeEpochDay - (quantos - 1 - i));
            }
        }
        return soma;
    }

    /** Enquanto algo está bloqueado, mexer nas regras custa um desafio. */
    public synchronized boolean algoBloqueado(long agoraMs) {
        for (Quadro quadro : quadros(agoraMs)) {
            if (!quadro.decisao.permitido || quadro.decisao.motivo == Decisao.Motivo.EXTRA) return true;
        }
        return false;
    }

    public synchronized boolean cumprirDesafio(String pacote, long agoraMs) {
        Quadro quadro = quadro(pacote, agoraMs);
        Estado estado = dados.estado(pacote);
        if (quadro == null || quadro.decisao.permitido || !Desafio.disponivel(estado)) return false;
        Desafio.cumprir(estado);
        gravar(agoraMs);
        return true;
    }

    public synchronized void salvarRegra(Regra regra) {
        dados.por(regra);
        dados.salvarConfig();
    }

    public synchronized void removerRegra(String pacote) {
        // O uso continua guardado, para remover e pôr de novo não zerar a cota.
        dados.regras.remove(pacote);
        dados.salvarConfig();
    }

    public synchronized List<Momento> momentos() { return new ArrayList<>(dados.momentos); }

    public synchronized Momento momento(String id) {
        for (Momento m : dados.momentos) if (m.id.equals(id)) return m;
        return null;
    }

    public synchronized void salvarMomento(Momento momento) {
        for (int i = 0; i < dados.momentos.size(); i++) {
            if (dados.momentos.get(i).id.equals(momento.id)) {
                dados.momentos.set(i, momento);
                dados.salvarConfig();
                return;
            }
        }
        dados.momentos.add(momento);
        dados.salvarConfig();
    }

    public synchronized void removerMomento(String id) {
        dados.momentos.removeIf(m -> m.id.equals(id));
        dados.salvarConfig();
    }

    public synchronized OpcoesDeSites sites() { return dados.sites; }

    public synchronized void salvarSites(OpcoesDeSites opcoes) {
        dados.sites = opcoes;
        dados.salvarConfig();
    }

    /** O endereço deve ser barrado agora? */
    public boolean barrarSite(String endereco, ListaDeSites lista, long agoraMs) {
        OpcoesDeSites opcoes = sites();
        if (ListaDeSites.dnsPorFora(endereco) || ListaDeSites.pertence(endereco, opcoes.meus)) return true;
        if (opcoes.adultos && lista.adulto(endereco)) return true;
        return opcoes.sitesDosApps && doAppBloqueado(endereco, agoraMs);
    }

    private synchronized boolean doAppBloqueado(String endereco, long agoraMs) {
        for (Regra regra : dados.regras.values()) {
            if (ListaDeSites.pertence(endereco, ListaDeSites.sitesDoApp(regra.pacote))
                    && !montar(regra, agoraMs, false).decisao.permitido) {
                return true;
            }
        }
        return false;
    }

    public synchronized Set<String> linguagens() { return new LinkedHashSet<>(dados.linguagens); }

    public synchronized void salvarLinguagens(Set<String> escolhidas) {
        dados.linguagens = new LinkedHashSet<>(escolhidas);
        dados.salvarConfig();
    }

    public synchronized Foguinho foguinho() { return dados.foguinho; }

    public synchronized void salvarFoguinho(Foguinho foguinho) {
        dados.foguinho = foguinho;
        dados.salvarConfig();
    }
}
