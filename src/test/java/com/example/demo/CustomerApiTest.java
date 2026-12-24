package com.example.demo;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import javax.sql.DataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerApiTest {
    @TestConfiguration
    static class TestDatabase {
        @Bean(destroyMethod = "close")
        EmbeddedPostgres postgres() throws IOException {
            return EmbeddedPostgres.builder().setLocaleConfig("locale", "C")
                    .setLocaleConfig("encoding", "UTF8").start();
        }

        @Bean
        DataSource dataSource(EmbeddedPostgres postgres) {
            return postgres.getPostgresDatabase();
        }
    }

    @Autowired JdbcClient jdbc;
    @Autowired MockMvc mvc;

    @Test
    void customerLifecycle() throws Exception {
        String path = "/api/customers/C002";
        String body = """
                {"customerId":"C002","name":"李明","address":"东京"}
                """;
        mvc.perform(post("/api/customers").contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(header().string("Location", path));
        mvc.perform(post("/api/customers").contentType("application/json").content(body))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/customers")).andExpect(jsonPath("$[1].name").value("李明"));
        mvc.perform(put(path).contentType("application/json").content("""
                {"name":"田中","address":"大阪"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.address").value("大阪"));
        mvc.perform(patch(path).contentType("application/json").content("""
                {"name":"佐藤"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("佐藤"))
                .andExpect(jsonPath("$.address").value("大阪"));
        mvc.perform(head(path)).andExpect(status().isOk()).andExpect(content().string(""));
        mvc.perform(options(path)).andExpect(status().isOk())
                .andExpect(header().string("Allow", org.hamcrest.Matchers.containsString("PATCH")));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
        mvc.perform(delete(path)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidChangesAndProtectsContracts() throws Exception {
        String path = "/api/customers/C001";
        mvc.perform(delete(path)).andExpect(status().isConflict());
        mvc.perform(patch(path).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put(path).contentType("application/json").content("{\"name\":\"佐藤\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addressChangeIsVisibleOnNextRead() throws Exception {
        mvc.perform(get("/api/customers/C001"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json;charset=UTF-8"))
                .andExpect(jsonPath("$.name").value("山田太郎"));
        mvc.perform(post("/api/customers/C001/address").contentType("application/json")
                        .content("""
                                {"address":"大阪市北区梅田1-1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("大阪市北区梅田1-1"));
        org.junit.jupiter.api.Assertions.assertEquals("大阪市北区梅田1-1",
                jdbc.sql("SELECT address FROM customers WHERE customer_id = 'C001'")
                        .query(String.class).single());
        mvc.perform(get("/api/customers/C001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("大阪市北区梅田1-1"));
    }

    @Test
    void contractBelongsToCustomer() throws Exception {
        mvc.perform(get("/api/contracts/K001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("C001"));
    }

    @Test
    void rejectsBlankAddress() throws Exception {
        mvc.perform(post("/api/customers/C001/address").contentType("application/json")
                        .content("{\"address\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdsReturn404() throws Exception {
        mvc.perform(get("/api/customers/unknown")).andExpect(status().isNotFound());
        mvc.perform(get("/api/contracts/unknown")).andExpect(status().isNotFound());
        mvc.perform(post("/api/customers/unknown/address").contentType("application/json")
                        .content("{\"address\":\"Tokyo\"}"))
                .andExpect(status().isNotFound());
    }
}
