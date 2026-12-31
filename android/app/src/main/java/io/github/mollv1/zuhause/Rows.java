package io.github.mollv1.zuhause;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Baut aus den Einträgen die Zeilen des Widgets. Gleiche Regeln wie in der Web-App. */
final class Rows {
    /**
     * Zeile: {k: head|item, v: einkauf|todos, l: Liste, t: Text, s: Zusatz, w: überfällig, b: fällig, also mit «Verschieben», id, d: abgehakt, a: wann, n: ID der Wiederholung}.
     * Jede Liste hat eine Kopfzeile, auch wenn sie leer ist. Daraus entstehen die Tabs.
     */
    static JSONArray build(JSONArray shopping, JSONArray todos, JSONArray lists, String uid, String today) throws JSONException {
        List<JSONObject> items = new ArrayList<>(), mine = new ArrayList<>();
        for (JSONObject i : toList(shopping)) if (!i.optBoolean("archived")) items.add(i);
        // Von Hand geordnete Artikel zuerst, Neues ans Ende
        items.sort(Comparator.<JSONObject>comparingDouble(i -> i.optDouble("pos", 1e9)).thenComparingLong(i -> i.optLong("ts")));
        for (JSONObject t : toList(todos))
            if (!t.optBoolean("archived") && !later(t, today) && (uid.equals(t.optString("owner")) || t.optBoolean("shared"))) mine.add(t);
        // Überfällig und hoch, überfällig, hoch, mittel, niedrig. Innerhalb davon nach Datum.
        mine.sort(Comparator.<JSONObject>comparingInt(t -> group(t, today))
                .thenComparing(t -> t.optString("due").isEmpty() ? "9999" : t.optString("due"))
                .thenComparingInt(t -> t.optInt("prio", 2)).thenComparingLong(t -> t.optLong("ts")));

        JSONArray out = new JSONArray();
        section(out, Widget.SHOP, items, names(lists, "shopping", "einkauf", "Einkauf"), today);
        section(out, Widget.TODOS, mine, names(lists, "todos", "todos", "To-dos"), today);
        return out;
    }

    /**
     * Nach dem Abhaken neu angelegte To-dos (ohne «by») erscheinen erst kurz vor dem Termin: wöchentliche 2 Tage,
     * monatliche 7 Tage vorher, tägliche sofort. Von Hand erfasste sind immer sichtbar. Gleich wie later in der Web-App.
     */
    static boolean later(JSONObject t, String today) {
        String repeat = t.optString("repeat"), due = t.optString("due");
        int n = "w".equals(repeat) ? 2 : "m".equals(repeat) ? 7 : 0;
        if (n == 0 || due.isEmpty() || !t.optString("by").isEmpty()) return false;
        return LocalDate.parse(today).isBefore(LocalDate.parse(due).minusDays(n));
    }

    private static int group(JSONObject t, String today) {
        String due = t.optString("due");
        int prio = t.optInt("prio", 2);
        return !due.isEmpty() && due.compareTo(today) < 0 ? (prio == 1 ? 0 : 1) : prio + 1;
    }

    /** Listen einer Art, die Standardliste zuerst. */
    private static Map<String, String> names(JSONArray lists, String kind, String id, String name) throws JSONException {
        Map<String, String> names = new LinkedHashMap<>();
        names.put(id, name);
        List<JSONObject> ls = toList(lists);
        ls.sort(Comparator.comparingLong(l -> l.optLong("ts")));
        for (JSONObject l : ls) if (kind.equals(l.optString("kind"))) names.put(l.getString("id"), l.optString("name"));
        return names;
    }

    private static void section(JSONArray out, String view, List<JSONObject> items, Map<String, String> names, String today) throws JSONException {
        String first = names.keySet().iterator().next();
        for (Map.Entry<String, String> e : names.entrySet()) {
            out.put(new JSONObject().put("k", "head").put("v", view).put("l", e.getKey()).put("t", e.getValue()));
            for (JSONObject i : items) {
                String l = i.optString("list");
                if (!e.getKey().equals(names.containsKey(l) ? l : first)) continue; // unbekannte Liste zählt zur ersten
                String due = i.optString("due");
                boolean todo = Widget.TODOS.equals(view);
                out.put(new JSONObject().put("k", "item").put("v", view).put("l", e.getKey()).put("id", i.optString("id"))
                        .put("t", i.optString("text")).put("s", todo ? due(due, today) : qty(i))
                        .put("w", todo && !due.isEmpty() && due.compareTo(today) < 0)
                        .put("b", todo && !due.isEmpty() && due.compareTo(today) <= 0));
            }
        }
    }

    /** Die Kopfzeilen, also die Tabs eines Widgets. */
    static List<JSONObject> tabs(JSONArray rows, String view) {
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject r = rows.optJSONObject(i);
            if (r != null && view.equals(r.optString("v")) && "head".equals(r.optString("k"))
                    && r.has("l")) l.add(r); // Zeilen aus Version 1.3 kennen noch keine Listen
        }
        return l;
    }

    /** Der gewählte Tab, oder der erste, wenn es die Liste nicht mehr gibt. */
    static String selected(JSONArray rows, String view, String wanted) {
        List<JSONObject> tabs = tabs(rows, view);
        for (JSONObject t : tabs) if (t.optString("l").equals(wanted)) return wanted;
        return tabs.isEmpty() ? "" : tabs.get(0).optString("l");
    }

    /** Die offenen Einträge einer Liste. Abgehaktes verschwindet sofort. */
    static JSONArray items(JSONArray rows, String view, String list) {
        JSONArray out = new JSONArray();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject r = rows.optJSONObject(i);
            if (r != null && view.equals(r.optString("v")) && "item".equals(r.optString("k")) && !r.optBoolean("d") && list.equals(r.optString("l"))) out.put(r);
        }
        return out;
    }

    /** Der zuletzt abgehakte Eintrag, solange er noch zurückgeholt werden kann, sonst null. */
    static JSONObject lastDone(JSONArray rows, String view) {
        JSONObject last = null;
        for (int i = 0; i < rows.length(); i++) {
            JSONObject r = rows.optJSONObject(i);
            if (r != null && view.equals(r.optString("v")) && r.optBoolean("d") && (last == null || r.optLong("a") >= last.optLong("a"))) last = r;
        }
        return last;
    }

    private static String qty(JSONObject i) {
        if (!i.has("qty")) return "";
        double q = i.optDouble("qty");
        if (Double.isNaN(q)) return "";
        String n = q == Math.rint(q) ? String.valueOf((long) q) : String.valueOf(q).replace('.', ',');
        String u = i.optString("unit");
        return u.isEmpty() ? n : n + " " + u;
    }

    static String due(String d, String today) {
        if (d.isEmpty()) return "";
        if (d.equals(today)) return "heute";
        String[] p = d.split("-");
        return p.length == 3 ? Integer.parseInt(p[2]) + "." + Integer.parseInt(p[1]) + "." : d;
    }

    private static List<JSONObject> toList(JSONArray a) throws JSONException {
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) l.add(a.getJSONObject(i));
        return l;
    }

    private Rows() {}
}
