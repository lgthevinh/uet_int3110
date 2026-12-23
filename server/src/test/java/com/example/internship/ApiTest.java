package com.example.internship;

import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/// Shared setup for tests that call the REST API against a real PostgreSQL server.
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTest {

    static final String PDF = "application/pdf";

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static final Path STORAGE;
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    static {
        POSTGRES.start();
        try {
            STORAGE = Files.createTempDirectory("internship-files");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.file-storage.root", STORAGE::toString);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PasswordEncoder passwordEncoder;

    record Response(int status, String text, JsonNode body) {
        Response expect(int expected) {
            assertThat(status).as(text).isEqualTo(expected);
            return this;
        }

        long id(String field) {
            return body.get(field).asLong();
        }

        String text(String field) {
            return body.get(field).asString();
        }
    }

    /// A signed-in user.
    class Client {

        private final MockHttpSession session;

        Client(MockHttpSession session) {
            this.session = session;
        }

        Response get(String path) {
            return perform(request(HttpMethod.GET, path).session(session));
        }

        Response post(String path, Object body) {
            return perform(
                withCsrf(request(HttpMethod.POST, path))
                    .session(session)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsBytes(body))
            );
        }

        Response upload(String path, String partName, Object part, MockMultipartFile... files) {
            var builder = multipart(path);
            builder.file(
                new MockMultipartFile(partName, null, MediaType.APPLICATION_JSON_VALUE, json.writeValueAsBytes(part))
            );
            for (MockMultipartFile file : files) {
                builder.file(file);
            }
            withCsrf(builder).session(session);
            return perform(builder);
        }
    }

    Client signIn(String username) {
        var session = new MockHttpSession();
        perform(login(username, "password123").session(session)).expect(200);
        return new Client(session);
    }

    MockHttpServletRequestBuilder login(String username, String password) {
        return withCsrf(post("/api/auth/login"))
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("username", username, "password", password)));
    }

    /// Sends the token the way the web client does.
    static <B extends AbstractMockHttpServletRequestBuilder<B>> B withCsrf(B request) {
        return request.cookie(new Cookie("XSRF-TOKEN", "token")).header("X-XSRF-TOKEN", "token");
    }

    Response perform(RequestBuilder request) {
        try {
            MockHttpServletResponse response = mvc.perform(request).andReturn().getResponse();
            String text = response.getContentAsString(StandardCharsets.UTF_8);
            boolean isJson = response.getContentType() != null && response.getContentType().contains("json");
            return new Response(response.getStatus(), text, isJson ? json.readTree(text) : null);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static MockMultipartFile pdf(String partName, String fileName) {
        return new MockMultipartFile(partName, fileName, PDF, ("%PDF " + fileName).getBytes());
    }

    /// Creates an active student of cohort K69 and signs them in.
    Client newStudent() {
        String code = "S" + SEQUENCE.incrementAndGet();
        Long accountId = jdbc.queryForObject(
            """
            insert into account (username, password_hash, email, role, status)
            values (?, ?, ?, 'STUDENT', 'ACTIVE') returning id""",
            Long.class,
            code,
            passwordEncoder.encode("password123"),
            code + "@test.example"
        );
        jdbc.update(
            "insert into student (account_id, student_code, full_name, cohort) values (?, ?, ?, 'K69')",
            accountId,
            code,
            "Student " + code
        );
        return signIn(code);
    }

    long roundId(String code) {
        return jdbc.queryForObject("select id from internship_round where round_code = ?", Long.class, code);
    }

    long positionId(String code) {
        return jdbc.queryForObject("select id from internship_position where position_code = ?", Long.class, code);
    }

    static long countFiles() throws IOException {
        try (var files = Files.list(STORAGE)) {
            return files.count();
        }
    }
}
