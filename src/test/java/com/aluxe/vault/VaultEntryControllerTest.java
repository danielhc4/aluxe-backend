package com.aluxe.vault;

import com.aluxe.support.TestAccounts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static com.aluxe.support.TestAccounts.fakeCiphertext;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class VaultEntryControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void crudOnOwnEntries() throws Exception {
        String token = TestAccounts.registerAndGetToken(mvc, "crud@example.com");
        String data = fakeCiphertext();

        String location = create(token, data);

        mvc.perform(get("/v1/vault/entries").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].data").value(data));

        String updated = fakeCiphertext();
        mvc.perform(put(location).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(body(updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(updated));

        mvc.perform(delete(location).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/v1/vault/entries").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void usersCannotSeeOrTouchOtherUsersEntries() throws Exception {
        String alice = TestAccounts.registerAndGetToken(mvc, "alice@example.com");
        String bob = TestAccounts.registerAndGetToken(mvc, "bob@example.com");
        String aliceEntry = create(alice, fakeCiphertext());

        mvc.perform(get("/v1/vault/entries").header("Authorization", bearer(bob)))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(put(aliceEntry).header("Authorization", bearer(bob))
                        .contentType(MediaType.APPLICATION_JSON).content(body(fakeCiphertext())))
                .andExpect(status().isNotFound());
        mvc.perform(delete(aliceEntry).header("Authorization", bearer(bob)))
                .andExpect(status().isNotFound());

        mvc.perform(get("/v1/vault/entries").header("Authorization", bearer(alice)))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void rejectsPlaintextData() throws Exception {
        String token = TestAccounts.registerAndGetToken(mvc, "plain@example.com");

        mvc.perform(post("/v1/vault/entries").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":\"{\\\"password\\\":\\\"1234\\\"}\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.data").exists());
    }

    @Test
    void requiresAuthentication() throws Exception {
        mvc.perform(get("/v1/vault/entries"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    private String create(String token, String data) throws Exception {
        return mvc.perform(post("/v1/vault/entries").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(body(data)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andReturn().getResponse().getHeader("Location");
    }

    private static String body(String data) {
        return "{\"data\":\"" + data + "\"}";
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
