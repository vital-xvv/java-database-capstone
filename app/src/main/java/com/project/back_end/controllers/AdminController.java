package com.project.back_end.controllers;

import com.project.back_end.models.Admin;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${api.path}admin")
public class AdminController {

  private final Service service;
  private final TokenService tokenService;
  private final JdbcTemplate jdbcTemplate;

  public AdminController(Service service, TokenService tokenService, JdbcTemplate jdbcTemplate) {
    this.service = service;
    this.tokenService = tokenService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @PostMapping
  public ResponseEntity<Map<String, Object>> adminLogin(@Valid @RequestBody Admin admin) {
    return service.validateAdmin(admin);
  }

  @PostMapping("/logout/{token}")
  public ResponseEntity<Map<String, String>> logout(@PathVariable String token) {
    tokenService.invalidateToken(token);
    return ResponseEntity.ok(Map.of("message", "Logged out"));
  }

  @GetMapping("/stats/monthly/{token}")
  public ResponseEntity<?> getMonthlyStatistics(@PathVariable String token) {
    if (!service.validateToken(token, "admin")) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("message", "Invalid or expired administrator token"));
    }
    List<Map<String, Object>> statistics =
        jdbcTemplate.queryForList("CALL monthly_appointment_statistics()");
    return ResponseEntity.ok(Map.of("monthlyAppointments", statistics));
  }
}
