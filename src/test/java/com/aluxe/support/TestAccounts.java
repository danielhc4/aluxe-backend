package com.aluxe.support;

import java.security.SecureRandom;
import java.util.Base64;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Crea cuentas como lo haría el cliente. El servidor no puede comprobar la criptografía del
 * cliente, así que basta con valores con el formato correcto.
 */
public final class TestAccounts {

    private static final SecureRandom RANDOM = new SecureRandom();

    private TestAccounts() {
    }

    public static String randomBase64(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return Base64.getEncoder().encodeToString(b);
    }

    /** Un texto cifrado con la forma v1.&lt;iv 12 bytes&gt;.&lt;ciphertext&gt;. */
    public static String fakeCiphertext() {
        return "v1." + randomBase64(12) + "." + randomBase64(48);
    }

    public static String registerJson(String email, String authKey, String salt) {
        return """
                {"email":"%s","name":"Test","authKey":"%s",
                 "kdf":{"type":"argon2id","iterations":3,"memoryKib":65536,"parallelism":4,"salt":"%s"},
                 "protectedVaultKey":"%s"}""".formatted(email, authKey, salt, fakeCiphertext());
    }

    /** Registra una cuenta y devuelve su access token. */
    public static String registerAndGetToken(MockMvc mvc, String email) throws Exception {
        return registerAndGetToken(mvc, email, randomBase64(32));
    }

    /** Registra una cuenta con una clave de autenticación concreta y devuelve su access token. */
    public static String registerAndGetToken(MockMvc mvc, String email, String authKey) throws Exception {
        String json = mvc.perform(post("/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, authKey, randomBase64(16))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token.accessToken");
    }
}
