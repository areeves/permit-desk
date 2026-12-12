package io.github.areeves.permitdesk.identity;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.areeves.permitdesk.TestDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "app.demo-users.password=test-password")
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class SignInTest {

    @Autowired private MockMvc mvc;

    @ParameterizedTest
    @CsvSource({
        "applicant, APPLICANT",
        "coordinator, COORDINATOR",
        "fire, REVIEWER",
        "admin, ADMIN"
    })
    void eachRoleCanSignIn(String mailbox, String role) throws Exception {
        MockHttpSession session = signIn(mailbox + "@example.com");

        mvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(role));
    }

    @Test
    void reviewersHaveADepartment() throws Exception {
        MockHttpSession session = signIn("fire@example.com");

        mvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(jsonPath("$.department").value("Fire"));
    }

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void aWrongPasswordIsRejected() throws Exception {
        mvc.perform(login("applicant@example.com", "wrong").with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void signingInNeedsACsrfToken() throws Exception {
        mvc.perform(login("applicant@example.com", "test-password"))
                .andExpect(status().isForbidden());
    }

    @Test
    void signingOutEndsTheSession() throws Exception {
        MockHttpSession session = signIn("applicant@example.com");

        mvc.perform(post("/api/v1/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    private MockHttpSession signIn(String email) throws Exception {
        return (MockHttpSession)
                mvc.perform(login(email, "test-password").with(csrf()))
                        .andExpect(status().isNoContent())
                        .andReturn()
                        .getRequest()
                        .getSession(false);
    }

    private static MockHttpServletRequestBuilder login(String email, String password) {
        return post("/api/v1/auth/login").param("username", email).param("password", password);
    }
}
