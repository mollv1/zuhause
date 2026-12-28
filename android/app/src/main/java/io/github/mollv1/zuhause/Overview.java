package io.github.mollv1.zuhause;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;

/**
 * Startet um 8 und 12 Uhr den Versand der Übersicht auf GitHub, falls er noch nicht gelaufen ist.
 * GitHub hält seinen eigenen Zeitplan nicht zuverlässig ein. Doppelt kommt nichts: Der Versand
 * merkt sich in meta/notify, was heute schon verschickt wurde.
 */
final class Overview {
    static final int[] SLOTS = {8, 12}; // wie in notify/logic.mjs
    static final ZoneId ZONE = ZoneId.of("Europe/Zurich");
    private static final String DONE = "overview";
    private static final String START = "https://api.github.com/repos/mollv1/zuhause/actions/workflows/notify.yml/dispatches";

    /** Letzter fälliger Zeitpunkt von heute oder 0. */
    static int slot(ZonedDateTime now) {
        int s = 0;
        for (int h : SLOTS) if (now.getHour() >= h) s = h;
        return s;
    }

    static ZonedDateTime next(ZonedDateTime now) {
        for (int h : SLOTS) {
            ZonedDateTime t = now.toLocalDate().atTime(h, 1).atZone(ZONE);
            if (t.isAfter(now)) return t;
        }
        return now.toLocalDate().plusDays(1).atTime(SLOTS[0], 1).atZone(ZONE);
    }

    /** Hat der Versand diesen Zeitpunkt heute schon erledigt? meta im Format von Firestore. */
    static boolean sent(JSONObject meta, String day, int slot) {
        JSONObject f = meta == null ? null : meta.optJSONObject("fields");
        if (f == null || !f.has("dueDay") || !day.equals(f.optJSONObject("dueDay").optString("stringValue"))) return false;
        JSONObject a = f.optJSONObject("dueDone");
        JSONObject v = a == null ? null : a.optJSONObject("arrayValue");
        JSONArray l = v == null ? null : v.optJSONArray("values");
        for (int i = 0; l != null && i < l.length(); i++) {
            JSONObject x = l.optJSONObject(i);
            if (x != null && x.optInt("integerValue", x.optInt("doubleValue")) == slot) return true;
        }
        return false;
    }

    /** Weckt das Handy zum nächsten Zeitpunkt, auch im Ruhezustand. */
    static void arm(Context c) {
        c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                next(ZonedDateTime.now(ZONE)).toInstant().toEpochMilli(), alarm(c));
    }

    static void disarm(Context c) {
        c.getSystemService(AlarmManager.class).cancel(alarm(c));
    }

    private static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c, 8, new Intent(c, Widget.class).setAction(Widget.OVERVIEW), PendingIntent.FLAG_IMMUTABLE);
    }

    static String token(JSONObject conf) {
        JSONObject f = conf == null ? null : conf.optJSONObject("fields");
        return f == null ? "" : Toggle.text(f, "token");
    }

    /** Startet den Versand der Benachrichtigungen. */
    static void send(String token) throws IOException {
        Api.post(START, "application/json", "{\"ref\":\"main\"}", token);
    }

    /** Netzwerkzugriff. Ohne Verbindung klappt es beim nächsten Laden des Widgets. */
    static void check(Context c, Api.Session s) throws IOException, JSONException {
        ZonedDateTime now = ZonedDateTime.now(ZONE);
        int slot = slot(now);
        String day = now.toLocalDate().toString(), key = day + "/" + slot;
        SharedPreferences p = Store.prefs(c);
        if (slot == 0 || key.equals(p.getString(DONE, ""))) return;
        String meta = Api.name("meta", "notify"), conf = Api.name("config", "github");
        Map<String, JSONObject> d = Api.get(s, meta, conf);
        if (!sent(d.get(meta), day, slot)) {
            String token = token(d.get(conf));
            if (token.isEmpty()) return; // Sofort-Benachrichtigung ist nicht eingerichtet
            try {
                send(token);
            } catch (Api.HttpException e) {
                if (e.code >= 500) throw e; // sonst ist der Token abgelaufen, nicht ständig versuchen
            }
        }
        p.edit().putString(DONE, key).commit();
    }

    private Overview() {}
}
