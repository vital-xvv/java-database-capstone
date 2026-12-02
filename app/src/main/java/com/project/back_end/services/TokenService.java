package com.project.back_end.services;

import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TokenService {

  private static final Duration TOKEN_LIFETIME = Duration.ofDays(7);
  private final SecretKey signingKey;
  private final AdminRepository adminRepository;
  private final DoctorRepository doctorRepository;
  private final PatientRepository patientRepository;
  private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

  public TokenService(
      @Value("${jwt.secret}") String secret,
      AdminRepository adminRepository,
      DoctorRepository doctorRepository,
      PatientRepository patientRepository) {
    if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
      throw new IllegalArgumentException("jwt.secret must contain at least 32 bytes");
    }
    this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.adminRepository = adminRepository;
    this.doctorRepository = doctorRepository;
    this.patientRepository = patientRepository;
  }

  public String generateToken(String role, Long userId, String subject) {
    Instant now = Instant.now();
    return Jwts.builder()
        .id(UUID.randomUUID().toString())
        .subject(subject)
        .claim("role", role.toLowerCase())
        .claim("userId", userId)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(TOKEN_LIFETIME)))
        .signWith(signingKey)
        .compact();
  }

  public String generateToken(String identifier) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(identifier)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(TOKEN_LIFETIME)))
        .signWith(signingKey)
        .compact();
  }

  public String extractIdentifier(String token) {
    return parseClaims(token).map(Claims::getSubject).orElse(null);
  }

  public SecretKey getSigningKey() {
    return signingKey;
  }

  public boolean validateToken(String token, String expectedRole) {
    Optional<Claims> claimsOptional = parseClaims(token);
    if (claimsOptional.isEmpty()) {
      return false;
    }
    Claims claims = claimsOptional.get();
    String role = claims.get("role", String.class);
    Long userId = getUserId(claims);
    if (role == null || userId == null || !role.equalsIgnoreCase(expectedRole)) {
      return false;
    }

    return switch (role.toLowerCase()) {
      case "admin" -> adminRepository.existsById(userId);
      case "doctor" -> doctorRepository.existsById(userId);
      case "patient" -> patientRepository.existsById(userId);
      default -> false;
    };
  }

  public Optional<Long> extractUserId(String token) {
    return parseClaims(token).map(TokenService::getUserId);
  }

  public Optional<String> extractEmail(String token) {
    return parseClaims(token).map(Claims::getSubject);
  }

  public Optional<String> extractRole(String token) {
    return parseClaims(token).map(claims -> claims.get("role", String.class));
  }

  public boolean invalidateToken(String token) {
    Optional<Claims> claimsOptional = parseClaims(token);
    if (claimsOptional.isEmpty()) {
      return false;
    }
    Claims claims = claimsOptional.get();
    String tokenId = claims.getId();
    Date expiration = claims.getExpiration();
    if (tokenId == null || expiration == null) {
      return false;
    }
    cleanupRevokedTokens();
    revokedTokens.put(tokenId, expiration.toInstant());
    return true;
  }

  private Optional<Claims> parseClaims(String token) {
    if (token == null || token.isBlank()) {
      return Optional.empty();
    }
    try {
      Claims claims = Jwts.parser()
          .verifyWith(signingKey)
          .build()
          .parseSignedClaims(token)
          .getPayload();
      cleanupRevokedTokens();
      if (claims.getId() != null && revokedTokens.containsKey(claims.getId())) {
        return Optional.empty();
      }
      return Optional.of(claims);
    } catch (JwtException | IllegalArgumentException ex) {
      return Optional.empty();
    }
  }

  private void cleanupRevokedTokens() {
    Instant now = Instant.now();
    revokedTokens.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
  }

  private static Long getUserId(Claims claims) {
    Object userId = claims.get("userId");
    return userId instanceof Number number ? number.longValue() : null;
  }
}
