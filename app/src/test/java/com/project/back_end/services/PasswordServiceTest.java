package com.project.back_end.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordServiceTest {

  private final PasswordService passwordService = new PasswordService();

  @Test
  void storesAndVerifiesSaltedHash() {
    String firstHash = passwordService.encode("clinic-password");
    String secondHash = passwordService.encode("clinic-password");

    assertNotEquals("clinic-password", firstHash);
    assertNotEquals(firstHash, secondHash);
    assertTrue(passwordService.matches("clinic-password", firstHash));
    assertFalse(passwordService.matches("incorrect-password", firstHash));
    assertFalse(passwordService.needsUpgrade(firstHash));
  }

  @Test
  void recognizesLegacyPlaintextForLoginMigration() {
    assertTrue(passwordService.matches("legacy-password", "legacy-password"));
    assertTrue(passwordService.needsUpgrade("legacy-password"));
  }
}
