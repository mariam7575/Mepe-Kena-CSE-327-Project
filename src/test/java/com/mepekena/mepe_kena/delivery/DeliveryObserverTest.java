package com.mepekena.mepe_kena.delivery;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:delivery_test")
@AutoConfigureMockMvc
class DeliveryObserverTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate transactions;
    @Autowired DeliveryService delivery;

    @Test
    void onlyCommittedUpdatesReachTheOwnerOnce() throws Exception {
        var owner = signIn("owner@example.org");
        var other = signIn("other@example.org");
        var admin = signIn("admin@example.org");
        db.update("""
                INSERT INTO orders(id,user_id,delivery_address,subtotal,total)
                SELECT 888,id,'Dhaka',250,250 FROM users WHERE email='owner@example.org'
                """);
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/orders").session(other)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/admin/orders").session(other)).andExpect(status().isForbidden());
        var first = mvc.perform(get("/api/orders/events").session(owner)).andExpect(request().asyncStarted()).andReturn();
        var second = mvc.perform(get("/api/orders/events").session(other)).andExpect(request().asyncStarted()).andReturn();
        transactions.executeWithoutResult(tx -> {
            delivery.change(888, new DeliveryService.Change("Confirmed", "placed-888", null, null));
            tx.setRollbackOnly();
        });
        assertFalse(first.getResponse().getContentAsString().contains("data:"));
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM notifications", Integer.class));
        String url = "/api/admin/orders/888/status";
        String confirm = "{\"status\":\"Confirmed\",\"previousEventId\":\"placed-888\"}";
        mvc.perform(json(mutation(patch(url), owner), confirm)).andExpect(status().isForbidden());
        mvc.perform(json(mutation(patch(url), admin), confirm)).andExpect(status().isOk());
        mvc.perform(json(mutation(patch(url), admin), confirm)).andExpect(status().isConflict());
        var current = delivery.list(null).getFirst().latest();
        delivery.change(888, new DeliveryService.Change("Preparing", current.eventId(), null, null));
        current = delivery.list(null).getFirst().latest();
        var result = delivery.change(888, new DeliveryService.Change("Dispatched", current.eventId(), 23.7, 90.4));
        String received = first.getResponse().getContentAsString();
        assertTrue(received.contains("id:" + result.latest().eventId()));
        assertTrue(received.contains("23.7"));
        assertEquals(3, received.split("data:", -1).length - 1);
        assertFalse(second.getResponse().getContentAsString().contains("data:"));
        assertEquals(3, db.queryForObject("SELECT COUNT(*) FROM notifications", Integer.class));
        mvc.perform(get("/api/orders").session(owner)).andExpect(jsonPath("$[0].history[3].status").value("Dispatched"));
    }

    private MockHttpSession signIn(String email) throws Exception {
        String password = "cart and profile test password";
        MvcResult csrfResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        CsrfToken token = csrfFrom(csrfResponse);
        MockHttpSession session = (MockHttpSession) csrfResponse.getRequest().getSession(false);
        mvc.perform(json(post("/api/auth/register").session(session).header(token.getHeaderName(), token.getToken()),
                        """
                        {"email":"%s","displayName":"Test User","password":"%s"}
                        """.formatted(email, password)))
                .andExpect(status().isCreated());
        if (email.startsWith("admin@")) db.update("UPDATE users SET role='ADMIN' WHERE email=?", email);
        return (MockHttpSession) mvc.perform(post("/api/auth/login").session(session)
                        .header(token.getHeaderName(), token.getToken()).param("email", email).param("password", password))
                .andExpect(status().isNoContent()).andReturn().getRequest().getSession(false);
    }

    private MockHttpServletRequestBuilder mutation(MockHttpServletRequestBuilder request, MockHttpSession session)
            throws Exception {
        CsrfToken token = csrfFrom(mvc.perform(get("/api/auth/csrf").session(session)).andReturn());
        return request.session(session).header(token.getHeaderName(), token.getToken());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String data) {
        return request.contentType(MediaType.APPLICATION_JSON).content(data);
    }

    private static String stringId(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private static CsrfToken csrfFrom(MvcResult result) {
        return (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
    }
}

