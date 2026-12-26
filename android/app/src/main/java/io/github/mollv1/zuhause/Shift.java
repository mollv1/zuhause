package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** «Schieben» bei fälligen To-dos: Der Knopf klappt eine Auswahl auf, ein Tipp darauf setzt das neue Datum. */
final class Shift {
    /** Zusatz im Intent einer Zeile: OPEN oder die gewählte Beschriftung. */
    static final String EXTRA = "s", OPEN = "?";
    private static final String STATE = "shift";
    private static final long OPEN_FOR = 5 * 60_000L;

    /** Auswahl ohne doppelte Tage. Gleich wie laterDays in der Web-App. */
    static Map<String, String> options(String today) {
        LocalDate d = LocalDate.parse(today);
        int w = d.getDayOfWeek().getValue(); // Montag 1 bis Sonntag 7
        Map<String, String> o = new LinkedHashMap<>();
        o.put("Morgen", d.plusDays(1).toString());
        if (w < 5) o.put("Wochenende", d.plusDays(6 - w).toString());
        if (w < 7) o.put("Nächste Woche", d.plusDays(8 - w).toString());
        if (w >= 6) o.put("Nächsten Samstag", d.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.SATURDAY)).toString());
        return o;
    }

    static boolean isOpen(Context c, String id) {
        String[] s = Store.prefs(c).getString(STATE, "").split(" ");
        return s.length == 2 && s[1].equals(id) && Math.abs(System.currentTimeMillis() - Long.parseLong(s[0])) < OPEN_FOR;
    }

    /** Wahr, wenn ein Datum geändert wurde und übertragen werden muss. */
    static boolean tap(Context c, String id, String choice) {
        if (id == null || id.isEmpty()) return false;
        SharedPreferences p = Store.prefs(c);
        if (OPEN.equals(choice)) {
            p.edit().putString(STATE, isOpen(c, id) ? "" : System.currentTimeMillis() + " " + id).commit();
            return false;
        }
        String due = options(Toggle.today()).get(choice);
        if (due == null) return false; // Auswahl stammt noch von einem anderen Tag
        synchronized (Store.LOCK) {
            try {
                JSONArray rows = new JSONArray(p.getString(Store.ROWS, "[]")), ops = new JSONArray(p.getString(Store.OPS, "[]"));
                JSONObject r = Toggle.find(rows, Widget.TODOS, id);
                if (r == null) return false;
                show(r, due);
                ops.put(new JSONObject().put("c", "todos").put("id", id).put("due", due));
                return p.edit().putString(Store.ROWS, rows.toString()).putString(Store.OPS, ops.toString()).remove(STATE).commit();
            } catch (JSONException e) {
                return false;
            }
        }
    }

    /** Neues Datum in der Zeile zeigen. Es liegt immer in der Zukunft, darum fällt der Knopf weg. */
    static void show(JSONObject row, String due) throws JSONException {
        row.put("s", Rows.due(due, Toggle.today())).put("w", false).put("b", false);
    }

    private Shift() {}
}
