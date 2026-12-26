package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** «Verschieben» bei fälligen To-dos: Der Knopf klappt die nächsten Tage auf, ein Tipp darauf setzt das neue Datum. */
final class Shift {
    /** Zusatz im Intent einer Zeile: OPEN oder das gewählte Datum. */
    static final String EXTRA = "s", OPEN = "?";
    static final int DAYS = 5;
    private static final String STATE = "shift";
    private static final long OPEN_FOR = 5 * 60_000L;

    /** Die nächsten Tage ab morgen. */
    static List<LocalDate> days(String today) {
        List<LocalDate> l = new ArrayList<>();
        for (int i = 1; i <= DAYS; i++) l.add(LocalDate.parse(today).plusDays(i));
        return l;
    }

    /** Beschriftung wie in der App: Wochentag klein über «Morgen» oder der Zahl, Morgen und Wochenende fett. */
    static CharSequence label(LocalDate d, String today) {
        boolean tomorrow = d.equals(LocalDate.parse(today).plusDays(1));
        String day = d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.GERMAN).replace(".", "");
        SpannableString s = new SpannableString(day + "\n" + (tomorrow ? "Morgen" : d.getDayOfMonth()));
        s.setSpan(new RelativeSizeSpan(0.75f), 0, day.length(), 0);
        if (tomorrow || d.getDayOfWeek().getValue() >= 6) s.setSpan(new StyleSpan(Typeface.BOLD), 0, s.length(), 0);
        return s;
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
        if (choice == null || choice.compareTo(Toggle.today()) <= 0) return false; // Auswahl stammt noch von einem früheren Tag
        synchronized (Store.LOCK) {
            try {
                JSONArray rows = new JSONArray(p.getString(Store.ROWS, "[]")), ops = new JSONArray(p.getString(Store.OPS, "[]"));
                JSONObject r = Toggle.find(rows, Widget.TODOS, id);
                if (r == null) return false;
                show(r, choice);
                ops.put(new JSONObject().put("c", "todos").put("id", id).put("due", choice));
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
