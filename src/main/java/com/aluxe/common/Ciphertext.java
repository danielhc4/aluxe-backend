package com.aluxe.common;

/**
 * Formato de los datos cifrados en el cliente: "v1.&lt;iv base64&gt;.&lt;ciphertext base64&gt;" (AES-256-GCM).
 * El servidor solo comprueba la forma; no puede (ni debe) descifrarlos.
 */
public final class Ciphertext {

    public static final String PATTERN = "^v1\\.[A-Za-z0-9+/]{16}\\.[A-Za-z0-9+/]+={0,2}$";

    private Ciphertext() {
    }
}
