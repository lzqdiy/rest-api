package com.example.demo;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import static org.junit.jupiter.api.Assertions.*;

class RenderSchemaTest {
    @Test
    void initializesOnlyTheRenderSchema() throws Exception {
        try (var pg = EmbeddedPostgres.builder().setLocaleConfig("locale", "C")
                .setLocaleConfig("encoding", "UTF8").start();
             var connection = DriverManager.getConnection(pg.getJdbcUrl("postgres", "postgres")
                     + "&currentSchema=lzqdiy_customer_api");
             var statement = connection.createStatement()) {
            for (String file : new String[]{"render-schema.sql", "schema.sql", "data.sql"}) {
                ScriptUtils.executeSqlScript(connection, new ClassPathResource(file));
            }
            assertEquals("lzqdiy_customer_api", connection.getSchema());
            try (var rows = statement.executeQuery("SELECT to_regclass('public.customers'), name FROM customers WHERE customer_id='C001'")) {
                assertTrue(rows.next());
                assertNull(rows.getString(1));
                assertEquals("山田太郎", rows.getString(2));
            }
        }
    }
}
