package com.mepekena.mepe_kena.account;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account_flow_test")
@AutoConfigureMockMvc
class AccountFlowTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private PasswordEncoder passwords;

    @Test
    void registersAndSignsInWithCsrfProtectedSession() throws Exception {
        String email = "customer@example.com";
        String password = "practice password ".repeat(4);
        String form = """
                {"email":"Customer@example.com","displayName":"Test Customer","password":"%s","role":"ADMIN"}
                """.formatted(password);
        MvcResult csrfResponse = mvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        CsrfToken token = csrfFrom(csrfResponse);
        MockHttpSession session = (MockHttpSession) csrfResponse.getRequest().getSession(false);
        String anonymousSessionId = session.getId();

        mvc.perform(get("/api/auth/session").session(session))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/register").session(session).header(token.getHeaderName(), token.getToken())
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").session(session).header(token.getHeaderName(), token.getToken())
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isConflict());
        var account = accounts.findByEmail(email).orElseThrow();
        assertNotEquals(password, account.passwordHash());
        assertTrue(passwords.matches(password, account.passwordHash()));

        mvc.perform(post("/api/auth/login").session(session).param("email", email).param("password", password))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").session(session).header(token.getHeaderName(), token.getToken())
                        .param("email", email).param("password", "incorrect"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").session(session).header(token.getHeaderName(), token.getToken())
                        .param("email", email).param("password", password + "!"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").session(session).header(token.getHeaderName(), token.getToken())
                        .with(request -> {
                            request.setRequestedSessionId(anonymousSessionId);
                            request.setRequestedSessionIdValid(true);
                            return request;
                        })
                        .param("email", "  CUSTOMER@EXAMPLE.COM  ").param("password", password))
                .andExpect(status().isNoContent());

        assertNotEquals(anonymousSessionId, session.getId());
        mvc.perform(get("/api/auth/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(account.id().toString()))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.displayName").value("Test Customer"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(get("/api/admin/orders").session(session))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").session(session).header(token.getHeaderName(), token.getToken()))
                .andExpect(status().isForbidden());

        CsrfToken logoutToken = csrfFrom(mvc.perform(get("/api/auth/csrf").session(session))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/auth/logout").session(session).header(logoutToken.getHeaderName(), logoutToken.getToken()))
                .andExpect(status().isNoContent());
        assertTrue(session.isInvalid());
        mvc.perform(get("/api/auth/session")).andExpect(status().isUnauthorized());
    }

    private static CsrfToken csrfFrom(MvcResult result) {
        return (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
    }
}
