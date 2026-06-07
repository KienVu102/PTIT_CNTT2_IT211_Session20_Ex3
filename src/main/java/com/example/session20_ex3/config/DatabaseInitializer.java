package com.example.session20_ex3.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class DatabaseInitializer {

    @Bean
    public CommandLineRunner initializeDatabase(JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                String sqlScript = StreamUtils.copyToString(
                        DatabaseInitializer.class.getResourceAsStream("/data.sql"),
                        StandardCharsets.UTF_8
                );

                String[] statements = sqlScript.split(";");
                for (String statement : statements) {
                    String trimmedStatement = statement.trim();
                    if (!trimmedStatement.isEmpty() && !trimmedStatement.startsWith("--")) {
                        try {
                            jdbcTemplate.execute(trimmedStatement);
                        } catch (Exception e) {
                            // Ignore duplicate key or table exists errors
                            if (!e.getMessage().contains("already exists") &&
                                !e.getMessage().contains("Duplicate entry")) {
                                System.out.println("Warning: " + e.getMessage());
                            }
                        }
                    }
                }
            } catch (IOException e) {
                System.out.println("Could not load data.sql: " + e.getMessage());
            }
        };
    }
}

