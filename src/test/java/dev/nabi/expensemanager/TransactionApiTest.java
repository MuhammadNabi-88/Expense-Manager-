package dev.nabi.expensemanager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.seed-demo-data=false")
@AutoConfigureMockMvc
@Transactional
class TransactionApiTest {

    private static final String GROCERIES = """
            {"title":"Groceries","amount":42.50,"type":"EXPENSE","category":"FOOD","date":"2026-03-10","note":"Weekly shop"}""";

    private static final String SALARY = """
            {"title":"Salary","amount":1000,"type":"INCOME","category":"SALARY","date":"2026-03-01"}""";

    @Autowired
    private MockMvc mvc;

    @Test
    void createsATransaction() throws Exception {
        mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(GROCERIES))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.categoryLabel").value("Food & groceries"));
    }

    @Test
    void rejectsAZeroAmountWithAFieldMessage() throws Exception {
        String body = GROCERIES.replace("42.50", "0");
        mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @Test
    void rejectsACategoryThatDoesNotMatchTheType() throws Exception {
        String body = GROCERIES.replace("\"EXPENSE\"", "\"INCOME\"");
        mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns404ForAnUnknownId() throws Exception {
        mvc.perform(get("/api/transactions/999999")).andExpect(status().isNotFound());
    }

    @Test
    void filtersByType() throws Exception {
        mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(GROCERIES));
        mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(SALARY));

        mvc.perform(get("/api/transactions").param("type", "INCOME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Salary"));
    }

    @Test
    void computesMonthlyStats() throws Exception {
        mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(GROCERIES));
        mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(SALARY));

        mvc.perform(get("/api/stats").param("month", "2026-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(1000.0))
                .andExpect(jsonPath("$.expense").value(42.5))
                .andExpect(jsonPath("$.balance").value(957.5))
                .andExpect(jsonPath("$.trend.length()").value(6));
    }

    @Test
    void deletesATransaction() throws Exception {
        String response = mvc.perform(post("/api/transactions").contentType(APPLICATION_JSON).content(GROCERIES))
                .andReturn().getResponse().getContentAsString();
        String id = response.replaceAll(".*\"id\":(\\d+).*", "$1");

        mvc.perform(delete("/api/transactions/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/transactions/" + id)).andExpect(status().isNotFound());
    }
}
