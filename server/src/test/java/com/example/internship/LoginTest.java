package com.example.internship;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class LoginTest extends ApiTest {

    @Test
    void everyRoleCanSignIn() {
        Map.of(
            "24020001",
            "STUDENT",
            "supervisor1",
            "ACADEMIC_SUPERVISOR",
            "coordinator1",
            "INTERNSHIP_COORDINATOR"
        ).forEach((username, role) ->
            assertThat(signIn(username).get("/api/auth/me").expect(200).text("role")).isEqualTo(role)
        );
    }

    @Test
    void invalidLoginsAreRejected() {
        perform(login("24020001", "wrong")).expect(401);
        perform(login("nobody", "password123")).expect(401);
        perform(login("24020004", "password123")).expect(403);
        perform(login("24020001", "")).expect(400);
        perform(withCsrf(post("/api/auth/login")).contentType(MediaType.APPLICATION_JSON).content("{")).expect(400);
    }

    @Test
    void requestsWithoutACsrfTokenAreRejected() {
        perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"24020001\",\"password\":\"password123\"}")
        ).expect(403);
    }

    @Test
    void logoutEndsTheSession() {
        perform(get("/api/auth/me")).expect(401);
        Client student = signIn("24020001");
        student.post("/api/auth/logout", Map.of()).expect(200);
        student.get("/api/auth/me").expect(401);
    }
}
