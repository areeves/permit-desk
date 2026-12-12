package io.github.areeves.permitdesk;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

/** Signs in a demo user for integration tests. */
public final class TestSessions {

    private TestSessions() {}

    public static MockHttpSession signIn(MockMvc mvc, String mailbox, String password)
            throws Exception {
        return (MockHttpSession)
                mvc.perform(
                                post("/api/v1/auth/login")
                                        .param("username", mailbox + "@example.com")
                                        .param("password", password)
                                        .with(csrf()))
                        .andExpect(status().isNoContent())
                        .andReturn()
                        .getRequest()
                        .getSession(false);
    }
}
