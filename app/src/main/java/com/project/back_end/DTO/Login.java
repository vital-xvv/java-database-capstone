package com.project.back_end.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;

public class Login {

  @NotBlank
  @JsonAlias({"email", "username"})
  private String identifier;

  @NotBlank
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String password;

  public Login() {
  }

  public Login(String identifier, String password) {
    this.identifier = identifier;
    this.password = password;
  }

  public String getIdentifier() {
    return identifier;
  }

  public void setIdentifier(String identifier) {
    this.identifier = identifier;
  }

  public String getEmail() {
    return identifier;
  }

  public void setEmail(String email) {
    this.identifier = email;
  }

  public String getUsername() {
    return identifier;
  }

  public void setUsername(String username) {
    this.identifier = username;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }
}
