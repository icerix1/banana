package com.bananalab.lite;

import java.io.IOException;
import java.net.URL;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.*;

/** Offline test of the council's orchestration. Use real org.json and Android classpath/stubs. */
public final class ModelCouncilCheck {
    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }
    private static List<ModelCouncil.Provider> providers() throws Exception {
        List<ModelCouncil.Provider> result = new ArrayList<>();
        for (int i = 0; i < 5; i++)
            result.add(new ModelCouncil.Provider(i, new URL("https://example.invalid/chat/completions"), "model-" + i, ""));
        return result;
    }
    private static boolean synthesis(JSONObject body) throws Exception {
        return body.getJSONArray("messages").getJSONObject(0).getString("content").contains("editor de respuestas");
    }
    public static void main(String[] args) throws Exception {
        List<ModelCouncil.Provider> p = providers();
        List<String[]> history = Collections.singletonList(new String[]{"historial reservado", "respuesta previa"});
        AtomicInteger calls = new AtomicInteger();
        String combined = ModelCouncil.deliberate(p, 4, "pregunta", history, false, (url,key,body) -> {
            calls.incrementAndGet();
            check(!body.toString().contains("historial reservado"), "private history leaked");
            if (synthesis(body)) {
                check(body.getString("model").equals("model-4"), "wrong judge");
                for (int i = 0; i < 5; i++) check(body.toString().contains("candidato-" + i), "missing candidate");
                return "respuesta combinada";
            }
            return "candidato-" + body.getString("model").substring(6);
        }, 5);
        check(calls.get() == 6, "expected five requests plus synthesis");
        check(combined.contains("5/5") && combined.contains("síntesis: Qwen") && combined.endsWith("respuesta combinada"), "wrong output");

        String partial = ModelCouncil.deliberate(p, 0, "pregunta", history, true, (url,key,body) -> {
            check(body.toString().contains("historial reservado"), "opted-in history missing");
            if (body.getString("model").equals("model-0")) throw new IOException("unavailable");
            if (synthesis(body)) {
                check(body.getString("model").equals("model-1"), "failed judge did not fall back");
                return "síntesis parcial";
            }
            return "candidato";
        }, 5);
        check(partial.contains("4/5") && partial.contains("síntesis: DeepSeek"), "partial failure not labeled");

        String separate = ModelCouncil.deliberate(p, 0, "pregunta", history, false, (url,key,body) -> {
            if (synthesis(body)) throw new IOException("judge failed");
            return "alternativa " + body.getString("model");
        }, 5);
        check(separate.contains("síntesis no disponible") && separate.contains("alternativa model-4"), "lost alternatives");

        String one = ModelCouncil.deliberate(p, 0, "pregunta", history, false, (url,key,body) -> {
            if (!body.getString("model").equals("model-3")) throw new IOException("unavailable");
            check(!synthesis(body), "one answer should not require synthesis");
            return "única respuesta";
        }, 5);
        check(one.contains("1/5") && one.contains("sin síntesis") && one.endsWith("única respuesta"), "single answer not labeled");

        boolean failed = false;
        try {
            ModelCouncil.deliberate(p, 0, "pregunta", history, false, (url,key,body) -> {
                throw new IOException("unavailable");
            }, 5);
        } catch (IOException expected) { failed = true; }
        check(failed, "total failure must reach existing fallback");
        System.out.println("ModelCouncilCheck OK");
    }
}
