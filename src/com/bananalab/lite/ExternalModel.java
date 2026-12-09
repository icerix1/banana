package com.bananalab.lite;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.InputType;
import android.util.Base64;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.List;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Optional remote chat; never grants the model access to local tools or execution. */
final class ExternalModel {
    private static final String KEY = "banana.external.model.v1";
    private static final int LIMIT = 512 * 1024;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("banana-external-model", 0); }
    static boolean enabled(Context c) { return ModelCouncil.enabled(c) || prefs(c).getBoolean("enabled", false); }

    static URL endpoint(String value) throws Exception {
        URL url = new URL(value.trim());
        if (!"https".equalsIgnoreCase(url.getProtocol()) || url.getHost().isEmpty()
                || url.getUserInfo() != null || url.getRef() != null || url.getQuery() != null
                || !url.getPath().endsWith("/chat/completions"))
            throw new IOException("Usá una URL HTTPS completa que termine en /chat/completions.");
        return url;
    }
    private static synchronized javax.crypto.SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        java.security.Key existing = ks.getKey(KEY, null);
        if (existing instanceof javax.crypto.SecretKey) return (javax.crypto.SecretKey) existing;
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder(KEY, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return kg.generateKey();
    }
    static String seal(String value) throws Exception {
        if (value.isEmpty()) return "";
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        return Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":" +
                Base64.encodeToString(cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
    }
    static String unseal(String value) throws Exception {
        if (value.isEmpty()) return "";
        String[] parts = value.split(":", -1);
        if (parts.length != 2) throw new IOException("Clave local inválida.");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
    static String clip(String text, int max) {
        return text == null ? "" : text.substring(0, Math.min(max, text.length()));
    }
    static JSONObject payload(String model, String message, List<String[]> history, boolean shareHistory) throws JSONException {
        JSONArray messages = new JSONArray();
        messages.put(new JSONObject().put("role", "system").put("content",
                "Sos Banana, un asistente conversacional. Respondé en el idioma del usuario. No afirmes haber ejecutado acciones locales ni haber consultado internet si no lo hiciste."));
        if (shareHistory && history != null) {
            for (int i = Math.max(0, history.size() - 6); i < history.size(); i++) {
                String[] turn = history.get(i);
                if (turn == null || turn.length < 2) continue;
                messages.put(new JSONObject().put("role", "user").put("content", clip(turn[0], 3000)));
                messages.put(new JSONObject().put("role", "assistant").put("content", clip(turn[1], 3000)));
            }
        }
        messages.put(new JSONObject().put("role", "user").put("content", clip(message, 8000)));
        return new JSONObject().put("model", model).put("messages", messages).put("stream", false);
    }
    static String parse(String body) throws Exception {
        JSONObject choice = new JSONObject(body).getJSONArray("choices").getJSONObject(0);
        String result = choice.getJSONObject("message").optString("content", "").trim();
        if (result.isEmpty() || "null".equals(result)) throw new IOException("Respuesta vacía del modelo.");
        return result;
    }
    private static String read(InputStream in) throws IOException {
        try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192]; int n;
            while ((n = input.read(buf)) != -1) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
                if (out.size() + n > LIMIT) throw new IOException("Respuesta demasiado grande.");
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
    static String answer(Context c, String message, List<String[]> history) throws Exception {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
        if (ModelCouncil.enabled(c)) return ModelCouncil.answer(c, message, history);
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("enabled", false)) return null;
        URL url = endpoint(p.getString("endpoint", ""));
        String model = p.getString("model", "").trim();
        if (model.isEmpty()) throw new IOException("Falta elegir un modelo.");
        String token = unseal(p.getString("secret", ""));
        return request(url, token, payload(model, message, history, p.getBoolean("history", false)));
    }
    static String request(URL url, String token, JSONObject body) throws Exception {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
        byte[] data = body.toString().getBytes(StandardCharsets.UTF_8);
        HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
        try {
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(45000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            if (!token.isEmpty()) conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setFixedLengthStreamingMode(data.length);
            try (OutputStream out = conn.getOutputStream()) { out.write(data); }
            int status = conn.getResponseCode();
            if (status < 200 || status >= 300) throw new IOException("El proveedor devolvió HTTP " + status + ".");
            return parse(read(conn.getInputStream()));
        } finally { conn.disconnect(); }
    }
    static void settings(BananaActivity activity) {
        SharedPreferences p = prefs(activity);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 12, 24, 12);
        CheckBox enabled = new CheckBox(activity);
        enabled.setText("Usar modelo externo para conversar");
        enabled.setChecked(p.getBoolean("enabled", false));
        box.addView(enabled);
        EditText url = new EditText(activity);
        url.setSingleLine(true);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint("https://servidor/v1/chat/completions");
        url.setText(p.getString("endpoint", ""));
        box.addView(url);
        EditText model = new EditText(activity);
        model.setSingleLine(true);
        model.setHint("Identificador del modelo");
        model.setText(p.getString("model", ""));
        box.addView(model);
        EditText secret = new EditText(activity);
        secret.setSingleLine(true);
        secret.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        secret.setHint("API key (opcional; vacía conserva la existente)");
        box.addView(secret);
        CheckBox erase = new CheckBox(activity);
        erase.setText("Eliminar la clave guardada");
        box.addView(erase);
        CheckBox history = new CheckBox(activity);
        history.setText("Compartir hasta 6 turnos anteriores con el proveedor");
        history.setChecked(p.getBoolean("history", false));
        box.addView(history);
        TextView notice = new TextView(activity);
        notice.setText("Al activarlo, se envía tu mensaje al servidor elegido. El historial es opcional. No se adjuntan archivos, recuerdos ni proyectos automáticamente. El proveedor puede cobrar o guardar los mensajes. Las claves se cifran con Android Keystore. Si falla la conexión, Banana conserva su motor local.");
        box.addView(notice);
        ScrollView scroll = new ScrollView(activity); scroll.addView(box);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Modelo externo").setView(scroll)
                .setPositiveButton("Guardar", null).setNeutralButton("Consejo de IA", (d,w) -> ModelCouncil.settings(activity)).setNegativeButton("Cancelar", null).create();
        UiTypeface.show(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                String u = url.getText().toString().trim(), m = model.getText().toString().trim();
                String k = secret.getText().toString().trim();
                if (enabled.isChecked() || !u.isEmpty()) endpoint(u);
                if (enabled.isChecked() && m.isEmpty()) throw new IOException("Escribí el identificador del modelo.");
                if (m.length() > 200 || k.length() > 4096 || k.contains("\n") || k.contains("\r"))
                    throw new IOException("Modelo o clave inválidos.");
                SharedPreferences.Editor edit = p.edit().putBoolean("enabled", enabled.isChecked())
                        .putString("endpoint", u).putString("model", m).putBoolean("history", history.isChecked());
                if (erase.isChecked()) edit.remove("secret");
                else if (!k.isEmpty()) edit.putString("secret", seal(k));
                else if (!u.equals(p.getString("endpoint", ""))) edit.remove("secret");
                if (!edit.commit()) throw new IOException("No pude guardar la configuración.");
                dialog.dismiss();
            } catch (Exception ex) {
                Toast.makeText(activity, ex instanceof IOException ? ex.getMessage() : "No pude guardar la configuración cifrada.", Toast.LENGTH_LONG).show();
            }
        });
    }
}
