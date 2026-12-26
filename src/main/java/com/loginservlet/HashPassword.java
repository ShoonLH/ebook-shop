package com.loginservlet;
import java.security.*;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
final class HashPassword {
    private static final int ITERATIONS=310000;
    private static byte[] derive(String password,byte[] salt) throws GeneralSecurityException {
        PBEKeySpec key=new PBEKeySpec(password.toCharArray(),salt,ITERATIONS,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).getEncoded(); }
        finally { key.clearPassword(); }
    }
    static String hash(String password) throws GeneralSecurityException {
        byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(derive(password,salt));
    }
    static boolean verify(String password,String value) throws GeneralSecurityException {
        try { String[] parts=value.split(":"); return parts.length==2&&MessageDigest.isEqual(Base64.getDecoder().decode(parts[1]),derive(password,Base64.getDecoder().decode(parts[0]))); }
        catch(IllegalArgumentException e){ return false; }
    }
}
