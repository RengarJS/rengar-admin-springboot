package com.rengar.common.util;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * RSA-2048 OAEP-SHA256 密码传输加解密工具（与 FastAPI / NestJS / Gin / 前端 WebCrypto 1:1 兼容）
 */
public final class RsaCryptoUtil {

    private static final int KEY_SIZE = 2048;
    private static final String CIPHER_TRANSFORMATION = "RSA/ECB/OAEPPadding";
    private static final OAEPParameterSpec OAEP_SHA256_PARAMS = new OAEPParameterSpec(
            "SHA-256",
            "MGF1",
            MGF1ParameterSpec.SHA256,
            PSource.PSpecified.DEFAULT
    );
    private static final Base64.Encoder PEM_ENCODER = Base64.getMimeEncoder(64, new byte[]{'\n'});

    private RsaCryptoUtil() {
    }

    public record PemKeyPair(String publicKey, String privateKey) {
    }

    public static PemKeyPair generateKeyPairPem() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(KEY_SIZE);
            KeyPair keyPair = generator.generateKeyPair();

            String publicPem = toPem("PUBLIC KEY", keyPair.getPublic().getEncoded());
            String privatePem = toPem("PRIVATE KEY", keyPair.getPrivate().getEncoded());
            return new PemKeyPair(publicPem, privatePem);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate RSA key pair", ex);
        }
    }

    public static PublicKey parsePublicKey(String publicKeyPem) {
        try {
            byte[] der = decodePem(publicKeyPem);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePublic(new X509EncodedKeySpec(der));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid RSA public key PEM", ex);
        }
    }

    public static PrivateKey parsePrivateKey(String privateKeyPem) {
        try {
            byte[] der = decodePem(privateKeyPem);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid RSA private key PEM", ex);
        }
    }

    public static String encrypt(String plainText, String publicKeyPem) {
        try {
            PublicKey publicKey = parsePublicKey(publicKeyPem);
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, publicKey, OAEP_SHA256_PARAMS);
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encrypt with RSA public key", ex);
        }
    }

    public static String decrypt(String ciphertextBase64, PrivateKey privateKey) throws Exception {
        byte[] cipherBytes = Base64.getDecoder().decode(ciphertextBase64.trim());
        Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, privateKey, OAEP_SHA256_PARAMS);
        byte[] plainBytes = cipher.doFinal(cipherBytes);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }

    private static String toPem(String type, byte[] derBytes) {
        String encoded = PEM_ENCODER.encodeToString(derBytes);
        return "-----BEGIN " + type + "-----\n" + encoded + "\n-----END " + type + "-----\n";
    }

    private static byte[] decodePem(String pem) {
        String cleaned = pem
                .replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(cleaned);
    }
}
