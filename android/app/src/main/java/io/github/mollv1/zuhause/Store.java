package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

/** Anmeldung und letzter Stand, nur im privaten Speicher dieser App. */
final class Store {
    static final String TOKEN = "token", UID = "uid", ROWS = "rows", TIME = "time", ERROR = "error", OPS = "ops", TRIP = "trip";

    /** Schützt ROWS und OPS, die Tippen und Hintergrundjob gleichzeitig ändern können. */
    static final Object LOCK = new Object();

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("widget", Context.MODE_PRIVATE);
    }

    /** Gewählte Liste, je Widget einzeln. */
    static String tab(int widgetId) { return "tab_" + widgetId; }

    static JSONArray rows(Context c) {
        try {
            return new JSONArray(prefs(c).getString(ROWS, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private Store() {}
}
