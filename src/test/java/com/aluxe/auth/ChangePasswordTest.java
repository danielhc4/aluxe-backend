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

import static com.aluxe.support.TestAccounts.fakeCiphertext;
import static com.aluxe.support.TestAccounts.randomBase64;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ChangePasswordTest {

    @Autowired
    MockMvc mvc;

    @Test
    void changesCredentialsAndRevokesOtherSessions() throws Exception {
        String oldKey = randomBase64(32);
        String token = TestAccounts.registerAndGetToken(mvc, "cambio@example.com", oldKey);
        String otherDevice = login("cambio@example.com", oldKey);
        createEntry(token);

        String newKey = randomBase64(32);
        String newSalt = randomBase64(16);
        String newVaultKey = fakeCiphertext();

        String json = mvc.perform(post("/v1/auth/change-password").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeJson(oldKey, newKey, newSalt, newVaultKey)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andReturn().getResponse().getContentAsString();
        String newToken = JsonPath.read(json, "$.accessToken");

        // Los tokens anteriores, de este y de otros dispositivos, dejan de valer al instante
        mvc.perform(get("/v1/vault/entries").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/vault/entries").header("Authorization", "Bearer " + otherDevice))
                .andExpect(status().isUnauthorized());

        // El token nuevo sí, y las entradas siguen ahí (no hace falta recifrarlas)
        mvc.perform(get("/v1/vault/entries").header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // La clave antigua ya no sirve; la nueva devuelve la clave de bóveda recifrada
        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("cambio@example.com", oldKey)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("cambio@example.com", newKey)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.protectedVaultKey").value(newVaultKey));

        mvc.perform(post("/v1/auth/prelogin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cambio@example.com\"}"))
                .andExpect(jsonPath("$.salt").value(newSalt));
    }

    @Test
    void wrongCurrentKeyIsRejectedWithoutChangingAnything() throws Exception {
        String key = randomBase64(32);
        String token = TestAccounts.registerAndGetToken(mvc, "erronea@example.com", key);

        mvc.perform(post("/v1/auth/change-password").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeJson(randomBase64(32), randomBase64(32), randomBase64(16), fakeCiphertext())))
                // 403 y no 401: no debe confundirse con una sesión caducada
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("La contraseña maestra actual no es correcta"));

        // Nada cambió: la sesión y la clave siguen valiendo
        mvc.perform(get("/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("erronea@example.com", key)))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsWeakParametersAndRequiresSession() throws Exception {
        String key = randomBase64(32);
        String token = TestAccounts.registerAndGetToken(mvc, "debil@example.com", key);

        mvc.perform(post("/v1/auth/change-password").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentAuthKey":"%s","newAuthKey":"%s",
                                 "newKdf":{"type":"argon2id","iterations":1,"memoryKib":1024,"parallelism":1,"salt":"%s"},
                                 "newProtectedVaultKey":"en-claro"}""".formatted(key, randomBase64(32), randomBase64(16))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['newKdf.iterations']").exists())
                .andExpect(jsonPath("$.errors['newKdf.memoryKib']").exists())
                .andExpect(jsonPath("$.errors.newProtectedVaultKey").exists());

        mvc.perform(post("/v1/auth/change-password").contentType(MediaType.APPLICATION_JSON)
                        .content(changeJson(key, randomBase64(32), randomBase64(16), fakeCiphertext())))
                .andExpect(status().isUnauthorized());
    }

    private String login(String email, String authKey) throws Exception {
        String json = mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, authKey)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token.accessToken");
    }

    private void createEntry(String token) throws Exception {
        mvc.perform(post("/v1/vault/entries").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":\"" + fakeCiphertext() + "\"}"))
                .andExpect(status().isCreated());
    }

    private static String loginJson(String email, String authKey) {
        return "{\"email\":\"" + email + "\",\"authKey\":\"" + authKey + "\"}";
    }

    private static String changeJson(String currentKey, String newKey, String salt, String vaultKey) {
        return """
                {"currentAuthKey":"%s","newAuthKey":"%s",
                 "newKdf":{"type":"argon2id","iterations":3,"memoryKib":65536,"parallelism":4,"salt":"%s"},
                 "newProtectedVaultKey":"%s"}""".formatted(currentKey, newKey, salt, vaultKey);
    }
}
