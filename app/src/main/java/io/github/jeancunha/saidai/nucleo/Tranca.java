package io.github.jeancunha.saidai.nucleo;

/**
 * As regras da trava de desinstalação, sem nada de Android.
 *
 * <p>Há sempre uma saída que não depende de lembrar a senha: pedir para destravar e esperar. Ninguém
 * pode ficar preso ao app por ter esquecido uma senha ou perdido contato com quem a guarda.
 */
public final class Tranca {

    public enum Situacao {
        DESLIGADA,
        LIGADA,
        /** Pediram para destravar e a espera está correndo. */
        ESPERANDO,
        /** A espera acabou: dá para destravar sem senha. */
        PRONTA
    }

    private static final long HORA = 60 * Motor.MINUTO;
    public static final int ESPERA_SEM_SENHA_H = 24;
    public static final int ESPERA_COM_SENHA_H = 72;
    /** Depois da espera, o destrave fica disponível por um dia. Se ninguém usar, a trava continua. */
    public static final int VALIDADE_H = 24;

    private static final int ERROS_LIVRES = 5;

    public boolean ligada;
    /** Resumo da senha, ou null se não há senha. */
    public String senha;
    /** Quando pediram para destravar, ou zero. */
    public long pedidoEm;
    public int erros;
    /** Até quando novas tentativas de senha são recusadas. */
    public long castigoAte;

    public Situacao situacao(long agoraMs) {
        if (!ligada) return Situacao.DESLIGADA;
        if (pedidoEm == 0 || agoraMs >= prontaEm() + VALIDADE_H * HORA) return Situacao.LIGADA;
        return agoraMs >= prontaEm() ? Situacao.PRONTA : Situacao.ESPERANDO;
    }

    public int esperaHoras() { return senha == null ? ESPERA_SEM_SENHA_H : ESPERA_COM_SENHA_H; }

    /** Quando o pedido em andamento libera. */
    public long prontaEm() { return pedidoEm + esperaHoras() * HORA; }

    public void ligar(String senhaDigitada) {
        ligada = true;
        senha = senhaDigitada == null || senhaDigitada.isEmpty() ? null : Senha.resumir(senhaDigitada);
        pedidoEm = 0;
        erros = 0;
        castigoAte = 0;
    }

    public void pedir(long agoraMs) {
        if (situacao(agoraMs) == Situacao.LIGADA) pedidoEm = agoraMs;
    }

    public void desistir() { pedidoEm = 0; }

    /** Destrava com a senha. Depois de 5 erros, cada novo erro dobra a pausa entre tentativas. */
    public boolean abrirComSenha(String tentativa, long agoraMs) {
        if (senha == null || agoraMs < castigoAte) return false;
        if (Senha.confere(tentativa, senha)) {
            desligar();
            return true;
        }
        erros++;
        if (erros >= ERROS_LIVRES) {
            castigoAte = agoraMs + (Motor.MINUTO << Math.min(erros - ERROS_LIVRES, 6));
        }
        return false;
    }

    public boolean abrirDepoisDaEspera(long agoraMs) {
        if (situacao(agoraMs) != Situacao.PRONTA) return false;
        desligar();
        return true;
    }

    private void desligar() {
        ligada = false;
        senha = null;
        pedidoEm = 0;
        erros = 0;
        castigoAte = 0;
    }
}
