package com.mepekena.mepe_kena.account;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @Test
    void updatesProfileAndKeepsSavedAddressesPrivate() throws Exception {
        MockHttpSession owner = signIn("address-owner@example.com");
        MockHttpSession other = signIn("address-other@example.com");
        mvc.perform(get("/api/profile/addresses")).andExpect(status().isUnauthorized());
        mvc.perform(json(patch("/api/profile").session(owner), """
                        {"displayName":"New Name"}
                        """))
                .andExpect(status().isForbidden());
        mvc.perform(json(mutation(patch("/api/profile"), owner), """
                        {"displayName":"New Name","role":"ADMIN"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("New Name"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
        mvc.perform(get("/api/auth/session").session(owner))
                .andExpect(jsonPath("$.displayName").value("New Name"));

        String address = """
                {"recipientName":"New Name","phoneNumber":"+8801700000000","streetAddress":"21 Lake Road",
                 "city":"Dhaka","postalCode":"1205"}
                """;
        String id = stringId(mvc.perform(json(mutation(post("/api/profile/addresses"), owner), address))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.city").value("Dhaka")).andReturn(), "$.id");
        mvc.perform(get("/api/profile/addresses").session(other)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(json(mutation(put("/api/profile/addresses/{id}", id), other), address))
                .andExpect(status().isNotFound());
        mvc.perform(mutation(delete("/api/profile/addresses/{id}", id), other)).andExpect(status().isNotFound());
        mvc.perform(json(mutation(put("/api/profile/addresses/{id}", id), owner), address.replace("1205", "1207")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postalCode").value("1207"));
        mvc.perform(get("/api/profile/addresses").session(owner))
                .andExpect(jsonPath("$[0].postalCode").value("1207"));
        mvc.perform(mutation(delete("/api/profile/addresses/{id}", id), owner)).andExpect(status().isNoContent());
        mvc.perform(get("/api/profile/addresses").session(owner)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void scalesRecipeAndPersistsOwnerOnlyCartEdits() throws Exception {
        MockHttpSession owner = signIn("cart-owner@example.com");
        MockHttpSession other = signIn("cart-other@example.com");
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cart").session(owner)).andExpect(jsonPath("$.items.length()").value(0));

        String oilId = stringId(mvc.perform(json(mutation(post("/api/pantry/items"), owner), """
                        {"ingredient":"  Mustard   Oil  "}
                        """)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.ingredient").value("mustard oil")).andReturn(), "$.id");
        mvc.perform(json(mutation(post("/api/pantry/items"), owner), """
                        {"ingredient":"mustard oil"}
                        """)).andExpect(status().isConflict());
        mvc.perform(json(mutation(post("/api/pantry/items"), owner), """
                        {"ingredient":"salt"}
                        """)).andExpect(status().isCreated());
        mvc.perform(get("/api/pantry/items").session(other)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(mutation(delete("/api/pantry/items/{id}", oilId), other)).andExpect(status().isNotFound());

        String recipe = """
                {"recipeName":"Chicken Curry","baseServings":2,"servings":4,"ingredients":[
                 {"name":"mustard oil","quantity":15,"unit":"ml"},
                 {"name":"salt","quantity":2,"unit":"g"},
                 {"name":"chicken","quantity":200,"unit":"g"},
                 {"name":"red onion","quantity":150,"unit":"g","approvedSubstitute":"onion"}]}
                """;
        MvcResult built = mvc.perform(json(mutation(put("/api/cart/recipe"), owner), recipe))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servings").value(4))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].quantity").value(400))
                .andExpect(jsonPath("$.items[1].ingredient").value("onion"))
                .andExpect(jsonPath("$.pantryExclusions[0]").value("mustard oil"))
                .andExpect(jsonPath("$.pantryExclusions[1]").value("salt"))
                .andExpect(jsonPath("$.subtotal").value(146.0))
                .andReturn();
        String chickenId = stringId(built, "$.items[0].id");
        String onionId = stringId(built, "$.items[1].id");
        mvc.perform(get("/api/cart").session(other)).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(mutation(delete("/api/cart/items/{id}", chickenId), other)).andExpect(status().isNotFound());
        mvc.perform(json(mutation(patch("/api/cart/items/{id}", chickenId), owner), """
                        {"quantity":250}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(98.0));
        mvc.perform(json(mutation(put("/api/cart/recipe"), owner), recipe.replace("red onion", "shallot")
                        .replace("\"approvedSubstitute\":\"onion\"", "\"approvedSubstitute\":\"shallot\"")))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("No matching product is available for shallot."));
        mvc.perform(get("/api/cart").session(owner))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].quantity").value(250))
                .andExpect(jsonPath("$.subtotal").value(98.0));
        mvc.perform(mutation(delete("/api/cart/items/{id}", onionId), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(80.0));

        mvc.perform(mutation(delete("/api/pantry/items/{id}", oilId), owner)).andExpect(status().isNoContent());
        MvcResult dal = mvc.perform(mutation(put("/api/cart/recipes/red-masoor-dal").param("servings", "2"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cart.recipeName").value("Red Masoor Dal"))
                .andExpect(jsonPath("$.cart.servings").value(2))
                .andExpect(jsonPath("$.cart.pantryExclusions[0]").value("salt"))
                .andExpect(jsonPath("$.unavailable.length()").value(0))
                .andReturn();
        java.util.List<String> packLines = JsonPath.read(dal.getResponse().getContentAsString(),
                "$.cart.items[?(@.unit == 'pack')].id");
        String packLineId = packLines.get(0);
        mvc.perform(json(mutation(patch("/api/cart/items/{id}", packLineId), owner), """
                        {"quantity":1.5}
                        """)).andExpect(status().isBadRequest());
        mvc.perform(json(mutation(patch("/api/cart/items/{id}", packLineId), owner), """
                        {"quantity":2}
                        """))
                .andExpect(status().isOk());
        mvc.perform(mutation(put("/api/cart/recipes/red-masoor-dal").param("servings", "0"), owner))
                .andExpect(status().isBadRequest());
        mvc.perform(mutation(put("/api/cart/recipes/pizza"), owner)).andExpect(status().isNotFound());
        mvc.perform(get("/api/cart/recipes/marry-me-chicken/substitutes").param("servings", "1").session(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ingredient").value("heavy cream"))
                .andExpect(jsonPath("$[0].substitute").value("cooking cream"))
                .andExpect(jsonPath("$[0].usualPrice").value(260.0))
                .andExpect(jsonPath("$[0].substitutePrice").value(180.0))
                .andExpect(jsonPath("$[0].difference").value(-80.0));
        mvc.perform(mutation(put("/api/cart/recipes/marry-me-chicken").param("servings", "1"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.substituted.length()").value(0))
                .andExpect(jsonPath("$.declined[0]").value("heavy cream"));
        mvc.perform(mutation(put("/api/cart/recipes/marry-me-chicken").param("servings", "1")
                        .param("accept", "heavy cream"), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.substituted[0]").value("heavy cream → cooking cream"));
    }

    private MockHttpSession signIn(String email) throws Exception {
        String password = "test1234";
        MvcResult csrfResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        CsrfToken token = csrfFrom(csrfResponse);
        MockHttpSession session = (MockHttpSession) csrfResponse.getRequest().getSession(false);
        mvc.perform(json(post("/api/auth/register").session(session).header(token.getHeaderName(), token.getToken()),
                        """
                        {"email":"%s","displayName":"Test User","password":"test123"}
                        """.formatted(email)))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/auth/register").session(session).header(token.getHeaderName(), token.getToken()),
                        """
                        {"email":"%s","displayName":"Test User","password":"%s"}
                        """.formatted(email, password)))
                .andExpect(status().isCreated());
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
