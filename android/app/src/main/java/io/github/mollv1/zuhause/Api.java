package io.github.mollv1.zuhause;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Liest die offenen Einträge über die REST-Schnittstelle von Firebase. */
final class Api {
    // Öffentliche Kennung der Web-App, steht auch in firebase-config.js. Den Zugriff regeln die Firestore-Regeln.
    private static final String KEY = "AIzaSyDPDxSlSycUm-yE0tQI-KQb7XiEHXReHUE";
    private static final String DB = "https://firestore.googleapis.com/v1/projects/zuhause-e400f/databases/(default)/documents";

    /** Die Anmeldung gilt nicht mehr, das Widget muss neu verbunden werden. */
    static final class AuthException extends IOException {
        AuthException(String m) { super(m); }
    }

    static final class Session { String uid, email, idToken, refreshToken; }

    private static Session cached;
    private static long cachedAt;

    static synchronized Session login(String refreshToken) throws IOException, JSONException {
        if (cached != null && cached.refreshToken.equals(refreshToken) && System.currentTimeMillis() - cachedAt < 50 * 60_000L) return cached;
        String body = "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(refreshToken, "UTF-8");
        JSONObject r;
        try {
            r = new JSONObject(post("https://securetoken.googleapis.com/v1/token?key=" + KEY, "application/x-www-form-urlencoded", body, null));
        } catch (HttpException e) {
            if (e.code == 400 || e.code == 401 || e.code == 403) throw new AuthException(e.getMessage());
            throw e;
        }
        Session s = new Session();
        s.uid = r.getString("user_id");
        s.idToken = r.getString("id_token");
        s.refreshToken = r.optString("refresh_token", refreshToken);
        String[] p = s.idToken.split("\\.");
        if (p.length > 1) {
            byte[] claims = android.util.Base64.decode(p[1], android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP | android.util.Base64.NO_PADDING);
            s.email = new JSONObject(new String(claims, StandardCharsets.UTF_8)).optString("email", "");
        }
        cached = s;
        cachedAt = System.currentTimeMillis();
        return s;
    }

    static JSONArray open(Session s, String coll) throws IOException, JSONException {
        String q = "{\"structuredQuery\":{\"from\":[{\"collectionId\":\"" + coll + "\"}],"
                + "\"where\":{\"fieldFilter\":{\"field\":{\"fieldPath\":\"done\"},\"op\":\"EQUAL\",\"value\":{\"booleanValue\":false}}}}}";
        return query(s, q);
    }

    static JSONArray all(Session s, String coll) throws IOException, JSONException {
        return query(s, "{\"structuredQuery\":{\"from\":[{\"collectionId\":\"" + coll + "\"}]}}");
    }

    /** Alle Artikel, die in diesem Laden abgehakt wurden. */
    static JSONArray inStore(Session s, String store) throws IOException, JSONException {
        return query(s, new JSONObject().put("structuredQuery", new JSONObject()
                .put("from", new JSONArray().put(new JSONObject().put("collectionId", "shopping")))
                .put("where", new JSONObject().put("fieldFilter", new JSONObject()
                        .put("field", new JSONObject().put("fieldPath", "store")).put("op", "EQUAL")
                        .put("value", new JSONObject().put("stringValue", store))))).toString());
    }

    private static JSONArray query(Session s, String q) throws IOException, JSONException {
        return parse(post(DB + ":runQuery", "application/json", q, s.idToken));
    }

    /** Name eines Dokuments, wie ihn die Schreibzugriffe brauchen. */
    static String name(String coll, String id) {
        return DB.substring(DB.indexOf("projects/")) + "/" + coll + "/" + id;
    }

    /** Liest Dokumente im Firestore-Format. Fehlende sind im Ergebnis nicht enthalten. */
    static Map<String, JSONObject> get(Session s, String... names) throws IOException, JSONException {
        JSONArray r = new JSONArray(post(DB + ":batchGet", "application/json",
                new JSONObject().put("documents", new JSONArray(Arrays.asList(names))).toString(), s.idToken));
        Map<String, JSONObject> m = new HashMap<>();
        for (int i = 0; i < r.length(); i++) {
            JSONObject f = r.getJSONObject(i).optJSONObject("found");
            if (f != null) m.put(f.getString("name"), f);
        }
        return m;
    }

    /** Schreibt alles zusammen oder nichts. */
    static void commit(Session s, JSONArray writes) throws IOException, JSONException {
        post(DB + ":commit", "application/json", new JSONObject().put("writes", writes).toString(), s.idToken);
    }

    /** Wandelt die Antwort von Firestore in einfache Objekte um. */
    static JSONArray parse(String json) throws JSONException {
        JSONArray in = new JSONArray(json), out = new JSONArray();
        for (int i = 0; i < in.length(); i++) {
            JSONObject doc = in.getJSONObject(i).optJSONObject("document");
            if (doc == null) continue;
            JSONObject f = doc.optJSONObject("fields"), o = new JSONObject();
            if (f != null) for (java.util.Iterator<String> k = f.keys(); k.hasNext(); ) {
                String key = k.next();
                JSONObject v = f.getJSONObject(key);
                if (v.has("stringValue")) o.put(key, v.getString("stringValue"));
                else if (v.has("booleanValue")) o.put(key, v.getBoolean("booleanValue"));
                else if (v.has("integerValue")) o.put(key, Long.parseLong(v.getString("integerValue")));
                else if (v.has("doubleValue")) o.put(key, v.getDouble("doubleValue"));
            }
            String name = doc.optString("name");
            o.put("id", name.substring(name.lastIndexOf('/') + 1));
            out.put(o);
        }
        return out;
    }

    static final class HttpException extends IOException {
        final int code;
        HttpException(int code) { super("HTTP " + code); this.code = code; }
    }

    /** Öffentliche Datei lesen. */
    static String text(String url, int timeout) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(timeout);
            c.setReadTimeout(timeout);
            int code = c.getResponseCode();
            if (code != 200) throw new HttpException(code);
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            try (InputStream in = c.getInputStream()) {
                for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            }
            return b.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    static String post(String url, String type, String body, String idToken) throws IOException {
        return post(url, type, body, idToken, 15000);
    }

    static String post(String url, String type, String body, String idToken, int timeout) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(timeout);
            c.setReadTimeout(timeout);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", type);
            c.setRequestProperty("User-Agent", "shopping-list-app/1.0"); // die Karte lehnt den Standardnamen ab
            if (idToken != null) c.setRequestProperty("Authorization", "Bearer " + idToken);
            c.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
            int code = c.getResponseCode();
            if (code / 100 != 2) throw new HttpException(code);
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            try (InputStream in = c.getInputStream()) {
                for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            }
            return b.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    private Api() {}
}
