package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.SharedPreferences;

/** Anmeldung und letzter Stand, nur im privaten Speicher dieser App. */
final class Store {
    static final String TOKEN = "token", UID = "uid", ROWS = "rows", TIME = "time", ERROR = "error", OPS = "ops";

    /** Schützt ROWS und OPS, die Tippen und Hintergrundjob gleichzeitig ändern können. */
    static final Object LOCK = new Object();

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("widget", Context.MODE_PRIVATE);
    }

    private Store() {}
}
