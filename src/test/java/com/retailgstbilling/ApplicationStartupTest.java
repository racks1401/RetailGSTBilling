package com.retailgstbilling;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:startup;MODE=PostgreSQL")
class ApplicationStartupTest {
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void startsAndConnectsToTheDatabase() {
        assertThat(jdbc.queryForObject("select 1", Integer.class)).isEqualTo(1);
    }
}
