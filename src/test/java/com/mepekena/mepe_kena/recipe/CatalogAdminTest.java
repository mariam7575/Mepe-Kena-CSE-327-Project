package com.mepekena.mepe_kena.recipe;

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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Admin recipe, ingredient, product and stock management (CatalogAdminController, ProductAdminController). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:catalog_admin_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class CatalogAdminTest {

    private static final String RECIPE = """
            {"slug":"aloo-bhorta","title":"Aloo Bhorta","cuisine":"Bangladeshi",
             "description":"Mashed potato with mustard oil, onion and green chilli.",
             "prepMinutes":10,"cookMinutes":20,"baseServings":1,"dietaryTags":["VEGAN","HALAL"],
             "ingredients":[{"ingredient":"potato","quantity":200,"unit":"g","preparation":"boiled","optional":false},
                            {"ingredient":"mustard oil","quantity":1,"unit":"tbsp","preparation":null,"optional":false}],
             "steps":["Boil the potatoes.","Mash with the oil, salt and onion."]}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate db;

    @Test
    void onlyAdminsCanManageTheCatalog() throws Exception {
        MockHttpSession customer = signIn("shopper@example.org");
        mvc.perform(get("/api/admin/ingredients").session(customer)).andExpect(status().isForbidden());
        mvc.perform(json(mutation(post("/api/admin/recipes"), customer), RECIPE)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminAddsEditsAndDeletesRecipesAndIngredients() throws Exception {
        MockHttpSession admin = signIn("admin@example.org");

        // The recipe needs potato, which doesn't exist yet.
        mvc.perform(json(mutation(post("/api/admin/recipes"), admin), RECIPE))
                .andExpect(status().isBadRequest());
        MvcResult potato = mvc.perform(json(mutation(post("/api/admin/ingredients"), admin), """
                        {"name":"Potato","category":"VEGETABLE","purchaseType":"LOOSE","retailUnit":"g",
                         "gramsPerTsp":null,"gramsPerPiece":150,"commonStaple":false}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("potato"))
                .andReturn();
        mvc.perform(json(mutation(post("/api/admin/ingredients"), admin), """
                        {"name":"potato","category":"VEGETABLE","purchaseType":"LOOSE","retailUnit":"g","commonStaple":false}"""))
                .andExpect(status().isConflict());
        long potatoId = ((Number) JsonPath.read(potato.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(json(mutation(put("/api/admin/ingredients/{id}", potatoId), admin), """
                        {"name":"potato","category":"VEGETABLE","purchaseType":"LOOSE","retailUnit":"g",
                         "gramsPerPiece":170,"commonStaple":true}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gramsPerPiece").value(170))
                .andExpect(jsonPath("$.commonStaple").value(true));

        mvc.perform(json(mutation(post("/api/admin/recipes"), admin), RECIPE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ingredients", hasSize(2)));
        mvc.perform(json(mutation(post("/api/admin/recipes"), admin), RECIPE)).andExpect(status().isConflict());
        // Customers see it straight away, under the cuisine filter too.
        mvc.perform(get("/api/recipes").param("cuisine", "Bangladeshi")).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/recipes/aloo-bhorta").param("servings", "2"))
                .andExpect(jsonPath("$.ingredients[0].quantity").value(400));

        // Edit: one ingredient line, three steps, new title.
        String edited = """
                {"slug":"aloo-bhorta","title":"Aloo Bhorta (spicy)","cuisine":"Bangladeshi",
                 "description":"Mashed potato with mustard oil, onion and green chilli.",
                 "prepMinutes":10,"cookMinutes":20,"baseServings":1,"dietaryTags":["VEGAN"],
                 "ingredients":[{"ingredient":"potato","quantity":250,"unit":"g","preparation":"boiled","optional":false}],
                 "steps":["Boil the potatoes.","Mash.","Serve."]}
                """;
        mvc.perform(json(mutation(put("/api/admin/recipes/aloo-bhorta"), admin), edited))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Aloo Bhorta (spicy)"))
                .andExpect(jsonPath("$.ingredients", hasSize(1)))
                .andExpect(jsonPath("$.steps", hasSize(3)));
        mvc.perform(get("/api/admin/recipes/aloo-bhorta").session(admin))
                .andExpect(jsonPath("$.steps[2]").value("Serve."));

        mvc.perform(mutation(delete("/api/admin/recipes/aloo-bhorta"), admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/recipes/aloo-bhorta")).andExpect(status().isNotFound());
    }

    @Test
    void adminManagesProductsAndStock() throws Exception {
        MockHttpSession admin = signIn("admin2@example.org");
        db.update("UPDATE users SET role='ADMIN' WHERE email='admin2@example.org'");
        admin = login("admin2@example.org");

        mvc.perform(get("/api/admin/stores").session(admin)).andExpect(jsonPath("$", hasSize(2)));
        // Units must match how the ingredient is sold (cream is sold in ml).
        mvc.perform(json(mutation(post("/api/admin/products"), admin), """
                        {"storeCode":"FRESHMART","ingredient":"heavy cream","name":"Heavy Cream 250g","packSize":250,
                         "packUnit":"g","price":300,"soldLoose":false,"active":true,"stockUnits":5}"""))
                .andExpect(status().isBadRequest());
        MvcResult cream = mvc.perform(json(mutation(post("/api/admin/products"), admin), """
                        {"storeCode":"FRESHMART","ingredient":"heavy cream","name":"Heavy Cream 250ml","packSize":250,
                         "packUnit":"ml","price":300,"soldLoose":false,"active":true,"stockUnits":5}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.storeName").value("FreshMart"))
                .andExpect(jsonPath("$.stockUnits").value(5))
                .andReturn();
        long creamId = ((Number) JsonPath.read(cream.getResponse().getContentAsString(), "$.id")).longValue();

        // Heavy cream is in stock now, so no substitute is offered for Marry Me Chicken.
        mvc.perform(get("/api/cart/recipes/marry-me-chicken/substitutes").session(admin))
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(json(mutation(patch("/api/admin/products/{id}/stock", creamId), admin), "{\"stockUnits\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockUnits").value(0));
        mvc.perform(json(mutation(patch("/api/admin/products/{id}/stock", creamId), admin), "{\"stockUnits\":-1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/cart/recipes/marry-me-chicken/substitutes").session(admin))
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(json(mutation(put("/api/admin/products/{id}", creamId), admin), """
                        {"storeCode":"FRESHMART","ingredient":"heavy cream","name":"Heavy Cream 250ml","packSize":250,
                         "packUnit":"ml","price":280,"soldLoose":false,"active":false,"stockUnits":3}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(280))
                .andExpect(jsonPath("$.active").value(false));

        mvc.perform(json(mutation(patch("/api/admin/stores/DAILYBAZAR"), admin), "{\"online\":false}"))
                .andExpect(jsonPath("$.online").value(false));
        mvc.perform(json(mutation(patch("/api/admin/stores/DAILYBAZAR"), admin), "{\"online\":true}"))
                .andExpect(jsonPath("$.online").value(true));
    }

    private MockHttpSession signIn(String email) throws Exception {
        MvcResult csrfResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        CsrfToken token = csrfFrom(csrfResponse);
        MockHttpSession session = (MockHttpSession) csrfResponse.getRequest().getSession(false);
        mvc.perform(json(post("/api/auth/register").session(session).header(token.getHeaderName(), token.getToken()),
                        """
                        {"email":"%s","displayName":"Test User","password":"%s"}
                        """.formatted(email, PASSWORD)))
                .andExpect(status().isCreated());
        if (email.startsWith("admin@")) {
            db.update("UPDATE users SET role='ADMIN' WHERE email=?", email);
        }
        return login(email);
    }

    private static final String PASSWORD = "catalog admin test password";

    private MockHttpSession login(String email) throws Exception {
        MvcResult csrfResponse = mvc.perform(get("/api/auth/csrf")).andReturn();
        CsrfToken token = csrfFrom(csrfResponse);
        MockHttpSession session = (MockHttpSession) csrfResponse.getRequest().getSession(false);
        return (MockHttpSession) mvc.perform(post("/api/auth/login").session(session)
                        .header(token.getHeaderName(), token.getToken()).param("email", email).param("password", PASSWORD))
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

    private static CsrfToken csrfFrom(MvcResult result) {
        return (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
    }
}
