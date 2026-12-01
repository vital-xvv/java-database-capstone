package com.project.back_end.services;

import com.project.back_end.models.Admin;
import com.project.back_end.repo.AdminRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {

  private final AdminRepository adminRepository;
  private final PasswordService passwordService;
  private final String username;
  private final String password;

  public AdminBootstrap(
      AdminRepository adminRepository,
      PasswordService passwordService,
      @Value("${clinic.bootstrap-admin.username:}") String username,
      @Value("${clinic.bootstrap-admin.password:}") String password) {
    this.adminRepository = adminRepository;
    this.passwordService = passwordService;
    this.username = username;
    this.password = password;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (username.isBlank() && password.isBlank()) {
      return;
    }
    if (username.isBlank() || password.isBlank()) {
      throw new IllegalStateException(
          "Both clinic bootstrap administrator username and password must be configured");
    }
    if (adminRepository.count() == 0) {
      adminRepository.save(new Admin(username, passwordService.encode(password)));
    }
  }
}
