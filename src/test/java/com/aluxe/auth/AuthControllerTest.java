package com.aluxe.auth;

import com.aluxe.support.TestAccounts;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static com.aluxe.support.TestAccounts.randomBase64;
import static com.aluxe.support.TestAccounts.registerJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void registerPreloginLoginAndRefresh() throws Exception {
        String authKey = randomBase64(32);
        String salt = randomBase64(16);

        mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Ana@Example.com", authKey, salt)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token.accessToken").isString())
                .andExpect(jsonPath("$.token.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("ana@example.com"))
                .andExpect(jsonPath("$.protectedVaultKey").isString())
                .andExpect(jsonPath("$.user.authHash").doesNotExist());

        // El prelogin devuelve los parámetros guardados al registrarse
        mvc.perform(post("/v1/auth/prelogin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ANA@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("argon2id"))
                .andExpect(jsonPath("$.salt").value(salt));

        String token = login("ana@example.com", authKey);

        mvc.perform(get("/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test"));

        mvc.perform(post("/v1/auth/refresh").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString());
    }

    @Test
    void preloginDoesNotRevealWhetherAnAccountExists() throws Exception {
        String first = prelogin("nadie@example.com");
        String again = prelogin("nadie@example.com");
        String other = prelogin("otro@example.com");

        assertThat(JsonPath.<String>read(first, "$.salt")).isEqualTo(JsonPath.read(again, "$.salt"));
        assertThat(JsonPath.<String>read(first, "$.salt")).isNotEqualTo(JsonPath.read(other, "$.salt"));
        assertThat(JsonPath.<String>read(first, "$.type")).isEqualTo("argon2id");
    }

    @Test
    void rejectsWrongAuthKey() throws Exception {
        mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("wrong@example.com", randomBase64(32), randomBase64(16))))
                .andExpect(status().isCreated());

        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"wrong@example.com\",\"authKey\":\"" + randomBase64(32) + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("No autenticado"));

        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"noexiste@example.com\",\"authKey\":\"" + randomBase64(32) + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        String body = registerJson("dup@example.com", randomBase64(32), randomBase64(16));
        mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsWeakKdfAndMalformedKeys() throws Exception {
        mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"weak@example.com","name":"W","authKey":"corta",
                                 "kdf":{"type":"pbkdf2","iterations":1,"memoryKib":1024,"parallelism":1,"salt":"x"},
                                 "protectedVaultKey":"en-claro"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.authKey").exists())
                .andExpect(jsonPath("$.errors['kdf.type']").exists())
                .andExpect(jsonPath("$.errors['kdf.iterations']").exists())
                .andExpect(jsonPath("$.errors['kdf.memoryKib']").exists())
                .andExpect(jsonPath("$.errors['kdf.salt']").exists())
                .andExpect(jsonPath("$.errors.protectedVaultKey").exists());
    }

    @Test
    void rejectsInvalidOrTamperedToken() throws Exception {
        String token = TestAccounts.registerAndGetToken(mvc, "tamper@example.com");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        mvc.perform(get("/v1/auth/me").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/auth/me").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    private String prelogin(String email) throws Exception {
        return mvc.perform(post("/v1/auth/prelogin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private String login(String email, String authKey) throws Exception {
        String json = mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"authKey\":\"" + authKey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protectedVaultKey").isString())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token.accessToken");
    }
}
