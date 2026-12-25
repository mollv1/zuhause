package io.github.mollv1.zuhause;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Baut aus den Einträgen die Zeilen des Widgets. Gleiche Regeln wie in der Web-App. */
final class Rows {
    /** Zeile: {k: head|item, t: Text, s: Zusatz, w: überfällig, v: einkauf|todos} */
    static JSONArray build(JSONArray shopping, JSONArray todos, JSONArray lists, String uid, String today) throws JSONException {
        JSONArray out = new JSONArray();

        // Einkauf: je Liste ein Abschnitt, unbekannte Listen zählen zur ersten
        Map<String, String> names = new LinkedHashMap<>();
        names.put("einkauf", "Einkauf");
        List<JSONObject> ls = toList(lists);
        ls.sort(Comparator.comparingLong(l -> l.optLong("ts")));
        for (JSONObject l : ls) if ("shopping".equals(l.optString("kind"))) names.put(l.getString("id"), l.optString("name"));
        Map<String, List<JSONObject>> by = new LinkedHashMap<>();
        for (String id : names.keySet()) by.put(id, new ArrayList<>());
        List<JSONObject> items = toList(shopping);
        items.sort(Comparator.comparingLong(i -> i.optLong("ts")));
        for (JSONObject i : items) {
            if (i.optBoolean("archived")) continue;
            String l = i.optString("list");
            by.get(by.containsKey(l) ? l : "einkauf").add(i);
        }
        for (Map.Entry<String, List<JSONObject>> e : by.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            out.put(row("head", names.get(e.getKey()) + " (" + e.getValue().size() + ")", "", false, "einkauf"));
            for (JSONObject i : e.getValue()) out.put(row("item", i.optString("text"), qty(i), false, "einkauf"));
        }

        // To-dos: meine und die für alle
        List<JSONObject> mine = new ArrayList<>();
        for (JSONObject t : toList(todos))
            if (!t.optBoolean("archived") && (uid.equals(t.optString("owner")) || t.optBoolean("shared"))) mine.add(t);
        mine.sort(Comparator.<JSONObject, String>comparing(t -> t.optString("due").isEmpty() ? "9999" : t.optString("due"))
                .thenComparingInt(t -> t.optInt("prio", 2)).thenComparingLong(t -> t.optLong("ts")));
        if (!mine.isEmpty()) out.put(row("head", "To-dos (" + mine.size() + ")", "", false, "todos"));
        for (JSONObject t : mine) {
            String due = t.optString("due");
            out.put(row("item", t.optString("text"), due(due, today), !due.isEmpty() && due.compareTo(today) < 0, "todos"));
        }
        return out;
    }

    private static String qty(JSONObject i) {
        if (!i.has("qty")) return "";
        double q = i.optDouble("qty");
        if (Double.isNaN(q)) return "";
        String n = q == Math.rint(q) ? String.valueOf((long) q) : String.valueOf(q).replace('.', ',');
        String u = i.optString("unit");
        return u.isEmpty() ? n : n + " " + u;
    }

    private static String due(String d, String today) {
        if (d.isEmpty()) return "";
        if (d.equals(today)) return "heute";
        String[] p = d.split("-");
        return p.length == 3 ? Integer.parseInt(p[2]) + "." + Integer.parseInt(p[1]) + "." : d;
    }

    private static JSONObject row(String kind, String text, String side, boolean warn, String view) throws JSONException {
        return new JSONObject().put("k", kind).put("t", text).put("s", side).put("w", warn).put("v", view);
    }

    private static List<JSONObject> toList(JSONArray a) throws JSONException {
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) l.add(a.getJSONObject(i));
        return l;
    }

    private Rows() {}
}
