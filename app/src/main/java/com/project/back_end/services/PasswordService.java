package com.project.back_end.services;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

@Component
public class PasswordService {

  private static final String PREFIX = "pbkdf2_sha256";
  private static final int ITERATIONS = 310_000;
  private static final int KEY_LENGTH = 256;
  private static final int SALT_LENGTH = 16;
  private final SecureRandom secureRandom = new SecureRandom();

  public String encode(String password) {
    byte[] salt = new byte[SALT_LENGTH];
    secureRandom.nextBytes(salt);
    byte[] hash = derive(password, salt, ITERATIONS);
    return PREFIX + "$" + ITERATIONS + "$" + Base64.getEncoder().withoutPadding().encodeToString(salt)
        + "$" + Base64.getEncoder().withoutPadding().encodeToString(hash);
  }

  public boolean matches(String password, String storedValue) {
    if (password == null || storedValue == null) {
      return false;
    }

    String[] parts = storedValue.split("\\$", -1);
    if (parts.length != 4 || !PREFIX.equals(parts[0])) {
      return MessageDigest.isEqual(password.getBytes(java.nio.charset.StandardCharsets.UTF_8),
          storedValue.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    try {
      int iterations = Integer.parseInt(parts[1]);
      byte[] salt = Base64.getDecoder().decode(parts[2]);
      byte[] expectedHash = Base64.getDecoder().decode(parts[3]);
      byte[] actualHash = derive(password, salt, iterations);
      return MessageDigest.isEqual(expectedHash, actualHash);
    } catch (IllegalArgumentException ex) {
      return false;
    }
  }

  public boolean needsUpgrade(String storedValue) {
    if (storedValue == null) {
      return true;
    }
    String[] parts = storedValue.split("\\$", -1);
    if (parts.length != 4 || !PREFIX.equals(parts[0])) {
      return true;
    }
    try {
      return Integer.parseInt(parts[1]) < ITERATIONS;
    } catch (NumberFormatException ex) {
      return true;
    }
  }

  private byte[] derive(String password, byte[] salt, int iterations) {
    PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH);
    try {
      return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    } catch (GeneralSecurityException ex) {
      throw new IllegalStateException("Password hashing is unavailable", ex);
    } finally {
      spec.clearPassword();
    }
  }
}
