package io.github.jeancunha.saidai.monitor;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.VpnService;
import android.os.Build;
import android.os.Handler;
import android.os.ParcelFileDescriptor;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import io.github.jeancunha.saidai.R;
import io.github.jeancunha.saidai.dados.Arquivos;
import io.github.jeancunha.saidai.dados.Controle;
import io.github.jeancunha.saidai.dados.Hora;
import io.github.jeancunha.saidai.nucleo.ListaDeSites;
import io.github.jeancunha.saidai.nucleo.PacoteDns;

/**
 * Uma VPN que não sai do celular: só as perguntas de DNS passam por aqui. As de sites bloqueados
 * recebem "não existe"; as outras vão para o DNS da rede em uso. O resto do tráfego segue direto.
 */
public final class FiltroService extends VpnService {

    private static final String TAG = "SaidaiFiltro";
    private static final String PARAR = "parar";
    private static final String ENDERECO = "10.111.222.1";
    private static final String DNS = "10.111.222.2";
    private static final int TAMANHO = 4096;
    private static final int ESPERA_MS = 3_000;
    private static final int PERGUNTAS_AO_MESMO_TEMPO = 48;

    private static volatile boolean rodando;

    private final Map<Network, LinkProperties> redes = new ConcurrentHashMap<>();
    private ConnectivityManager conexao;
    /** Fechar esta ponta acorda a linha que lê o túnel, para ela terminar na hora. */
    private ParcelFileDescriptor aviso;

    /** Acompanha as redes de verdade (Wi-Fi, dados), sem contar esta VPN. */
    private final ConnectivityManager.NetworkCallback ouvinte = new ConnectivityManager.NetworkCallback() {
        @Override public void onLinkPropertiesChanged(@NonNull Network rede, @NonNull LinkProperties dados) {
            redes.put(rede, dados);
        }

        @Override public void onLost(@NonNull Network rede) { redes.remove(rede); }
    };

    public static boolean rodando() { return rodando; }

    /** Liga ou desliga conforme a escolha guardada. Sem a autorização do Android, não faz nada. */
    public static void ajustar(Context c) {
        boolean ligar = Controle.de(c).sites().ligado;
        try {
            if (ligar && !rodando && prepare(c) == null) {
                ContextCompat.startForegroundService(c, new Intent(c, FiltroService.class));
            } else if (!ligar && rodando) {
                c.startService(new Intent(c, FiltroService.class).setAction(PARAR));
            }
        } catch (IllegalStateException e) {
            Log.w(TAG, "O sistema não deixou mudar o filtro agora", e);
        }
    }

    /** O DNS particular fixado pelo usuário, que passa por fora do filtro, ou null. */
    @Nullable public static String dnsParticular(Context c) {
        ConnectivityManager conexao = c.getSystemService(ConnectivityManager.class);
        Network ativa = conexao.getActiveNetwork();
        LinkProperties dados = ativa == null ? null : conexao.getLinkProperties(ativa);
        return dados == null ? null : dados.getPrivateDnsServerName();
    }

    @Override public void onCreate() {
        super.onCreate();
        conexao = getSystemService(ConnectivityManager.class);
        conexao.registerNetworkCallback(new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(), ouvinte);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        // Usa a mesma notificação do monitor, para o app não ocupar duas linhas.
        int tipo = Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0;
        ServiceCompat.startForeground(this, Avisos.ID_VIGIA, Avisos.vigia(this,
                getString(R.string.vigia_atento), getString(R.string.vigia_atento_texto)), tipo);
        if (intent != null && PARAR.equals(intent.getAction())) {
            encerrar();
            return START_NOT_STICKY;
        }
        if (aviso == null && !abrir()) {
            encerrar();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override public void onRevoke() {
        // Outra VPN assumiu o lugar, ou o usuário desligou pelas configurações do Android.
        Avisos.filtroCaiu(this);
        encerrar();
    }

    @Override public void onDestroy() {
        fechar();
        conexao.unregisterNetworkCallback(ouvinte);
        super.onDestroy();
    }

    private boolean abrir() {
        Builder vpn = new Builder().setSession(getString(R.string.app_name))
                .addAddress(ENDERECO, 32).addDnsServer(DNS).addRoute(DNS, 32)
                // Sem isto, o Android cortaria o IPv6 de todos os apps.
                .allowFamily(OsConstants.AF_INET).allowFamily(OsConstants.AF_INET6)
                .setMtu(TAMANHO + 28).setBlocking(false);
        if (Build.VERSION.SDK_INT >= 29) vpn.setMetered(false);
        ParcelFileDescriptor tunel = null;
        ParcelFileDescriptor[] cano = null;
        try {
            cano = ParcelFileDescriptor.createPipe();
            vpn.addDisallowedApplication(getPackageName());
            tunel = vpn.establish();
        } catch (PackageManager.NameNotFoundException | IOException | RuntimeException e) {
            Log.e(TAG, "Não deu para abrir a VPN local", e);
        }
        if (tunel == null) {
            if (cano != null) for (ParcelFileDescriptor ponta : cano) fechar(ponta);
            return false;
        }
        aviso = cano[1];
        // Com todos os ajudantes ocupados, a pergunta é descartada e o app pergunta de novo.
        ExecutorService equipe = new ThreadPoolExecutor(0, PERGUNTAS_AO_MESMO_TEMPO, 20, TimeUnit.SECONDS,
                new SynchronousQueue<>(), new ThreadPoolExecutor.DiscardPolicy());
        ParcelFileDescriptor canal = tunel;
        ParcelFileDescriptor fim = cano[0];
        new Thread(() -> {
            try {
                atender(canal, fim, equipe);
            } finally {
                equipe.shutdownNow();
                fechar(canal);
                fechar(fim);
            }
        }, "saidai-filtro").start();
        rodando = true;
        Avisos.filtroVoltou(this);
        return true;
    }

    private void atender(ParcelFileDescriptor canal, ParcelFileDescriptor fim, ExecutorService equipe) {
        ListaDeSites lista = Arquivos.sites(this);
        Controle controle = Controle.de(this);
        FileInputStream entrada = new FileInputStream(canal.getFileDescriptor());
        FileOutputStream saida = new FileOutputStream(canal.getFileDescriptor());
        byte[] pacote = new byte[TAMANHO + 28];
        StructPollfd leitura = vigiar(canal);
        StructPollfd parada = vigiar(fim);
        try {
            while (true) {
                Os.poll(new StructPollfd[]{leitura, parada}, -1);
                if (parada.revents != 0) return;
                int n = entrada.read(pacote);
                PacoteDns pergunta = n <= 0 ? null : PacoteDns.ler(pacote, n);
                if (pergunta == null) continue;
                if (controle.barrarSite(pergunta.endereco, lista, Hora.agora())) {
                    escrever(saida, pergunta.negar());
                } else {
                    equipe.execute(() -> encaminhar(pergunta, saida));
                }
            }
        } catch (IOException | ErrnoException e) {
            Log.w(TAG, "A VPN local caiu", e);
            new Handler(getMainLooper()).post(this::onRevoke);
        }
    }

    private static StructPollfd vigiar(ParcelFileDescriptor ponta) {
        StructPollfd p = new StructPollfd();
        p.fd = ponta.getFileDescriptor();
        p.events = (short) OsConstants.POLLIN;
        return p;
    }

    private void encaminhar(PacoteDns pergunta, FileOutputStream saida) {
        for (Network rede : melhoresRedes()) {
            LinkProperties dados = redes.get(rede);
            if (dados == null) continue;
            for (InetAddress servidor : dados.getDnsServers()) {
                try (DatagramSocket cabo = new DatagramSocket()) {
                    protect(cabo);
                    rede.bindSocket(cabo);
                    cabo.setSoTimeout(ESPERA_MS);
                    cabo.connect(new InetSocketAddress(servidor, 53));
                    cabo.send(new DatagramPacket(pergunta.pergunta, pergunta.pergunta.length));
                    DatagramPacket resposta = new DatagramPacket(new byte[TAMANHO], TAMANHO);
                    cabo.receive(resposta);
                    byte[] d = resposta.getData();
                    if (d[0] != pergunta.pergunta[0] || d[1] != pergunta.pergunta[1]) continue;
                    escrever(saida, pergunta.responder(d, resposta.getLength()));
                    return;
                } catch (IOException e) {
                    Log.d(TAG, "Um servidor de DNS não respondeu; tentando o próximo");
                }
            }
        }
    }

    /** Wi-Fi e cabo antes dos dados móveis, como o próprio Android prefere. */
    private List<Network> melhoresRedes() {
        List<Network> ordem = new ArrayList<>(redes.keySet());
        ordem.sort(Comparator.comparing(rede -> {
            NetworkCapabilities c = conexao.getNetworkCapabilities(rede);
            if (c == null) return 3;
            int nota = c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? 1 : 0;
            return c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ? nota : nota + 1;
        }));
        return ordem;
    }

    private static void escrever(FileOutputStream saida, byte[] pacote) throws IOException {
        synchronized (saida) { saida.write(pacote); }
    }

    private void encerrar() {
        fechar();
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void fechar() {
        rodando = false;
        if (aviso != null) fechar(aviso);
        aviso = null;
    }

    private static void fechar(ParcelFileDescriptor ponta) {
        try {
            ponta.close();
        } catch (IOException e) {
            Log.w(TAG, "Falha ao fechar a VPN local", e);
        }
    }
}
