package com.example.util;

import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.util.Random;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class CryptoUtil {

    private static final String DB_PASSWORD = "test1234";

    public byte[] encrypt(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance("DES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec("testkey1".getBytes(), "DES"));
        return cipher.doFinal(data);
    }

    public byte[] encryptAes(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance("AES");
        return cipher.doFinal(data);
    }

    public byte[] md5(String s) throws Exception {
        return MessageDigest.getInstance("MD5").digest(s.getBytes("UTF-8"));
    }

    public byte[] hashPassword(String password) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(password.getBytes("UTF-8"));
    }

    public void keys() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(1024);
    }

    public String tempPassword() {
        return String.valueOf(new Random().nextInt(999999));
    }
}
