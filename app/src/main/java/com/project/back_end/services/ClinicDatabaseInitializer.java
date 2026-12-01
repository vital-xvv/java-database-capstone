package com.project.back_end.services;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ClinicDatabaseInitializer implements ApplicationRunner {

  private final JdbcTemplate jdbcTemplate;

  public ClinicDatabaseInitializer(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public void run(ApplicationArguments args) {
    jdbcTemplate.execute("""
        CREATE PROCEDURE IF NOT EXISTS monthly_appointment_statistics()
        SELECT DATE_FORMAT(appointment_time, '%Y-%m') AS month,
               COUNT(*) AS appointment_count
        FROM appointment
        GROUP BY DATE_FORMAT(appointment_time, '%Y-%m')
        ORDER BY month
        """);
  }
}
