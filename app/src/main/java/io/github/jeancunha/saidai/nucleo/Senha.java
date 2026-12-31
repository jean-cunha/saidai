package io.github.jeancunha.saidai.nucleo;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Guarda só um resumo da senha (PBKDF2 com sal), nunca a senha. */
final class Senha {

    private static final int VOLTAS = 120_000;
    private static final int BITS = 256;

    private Senha() { }

    static String resumir(String senha) {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        Base64.Encoder base64 = Base64.getEncoder();
        return base64.encodeToString(sal) + ":" + base64.encodeToString(calcular(senha, sal));
    }

    static boolean confere(String senha, String resumo) {
        String[] partes = resumo.split(":");
        byte[] sal = Base64.getDecoder().decode(partes[0]);
        // Comparação de tempo constante.
        return MessageDigest.isEqual(calcular(senha, sal), Base64.getDecoder().decode(partes[1]));
    }

    private static byte[] calcular(String senha, byte[] sal) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(senha.toCharArray(), sal, VOLTAS, BITS)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
