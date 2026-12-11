package io.github.areeves.permitdesk;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestDatabase.class)
class SeedDataTest {

    @Autowired private JdbcClient jdbc;

    @Test
    void migrationSeedsDepartmentsAndVenues() {
        assertThat(count("department")).isEqualTo(5);
        assertThat(count("venue")).isEqualTo(4);
    }

    private int count(String table) {
        return jdbc.sql("select count(*) from " + table).query(Integer.class).single();
    }
}
