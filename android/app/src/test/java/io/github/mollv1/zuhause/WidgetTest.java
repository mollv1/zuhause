package io.github.mollv1.zuhause;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h700dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetTest {
    private static String doc(String coll, String id, String fields) {
        return "{\"document\":{\"name\":\"projects/x/databases/(default)/documents/" + coll + "/" + id + "\",\"fields\":{" + fields + "}}}";
    }
    private static String s(String k, String v) { return "\"" + k + "\":{\"stringValue\":\"" + v + "\"}"; }
    private static String n(String k, long v) { return "\"" + k + "\":{\"integerValue\":\"" + v + "\"}"; }
    private static String b(String k, boolean v) { return "\"" + k + "\":{\"booleanValue\":" + v + "}"; }

    private static JSONArray sample() throws Exception {
        JSONArray shop = Api.parse("[" + String.join(",",
                doc("shopping", "1", s("text", "Hafermilch") + "," + n("qty", 2) + "," + s("unit", "l") + "," + n("ts", 1) + "," + s("list", "einkauf")),
                doc("shopping", "2", s("text", "Tofu") + ",\"qty\":{\"nullValue\":null}," + n("ts", 2) + "," + s("list", "gibtsnicht")),
                doc("shopping", "3", s("text", "Mehl") + ",\"qty\":{\"doubleValue\":1.5}," + s("unit", "kg") + "," + n("ts", 3)),
                doc("shopping", "4", s("text", "Archiviert") + "," + b("archived", true)),
                doc("shopping", "5", s("text", "Schrauben") + "," + s("list", "l1"))) + "]");
        JSONArray todos = Api.parse("[" + String.join(",",
                doc("todos", "1", s("text", "Ohne Datum") + "," + s("owner", "ich") + "," + n("prio", 1)),
                doc("todos", "2", s("text", "Altglas wegbringen") + "," + s("owner", "sie") + "," + b("shared", true) + "," + s("due", "2026-12-24")),
                doc("todos", "3", s("text", "Nur für sie") + "," + s("owner", "sie") + "," + b("shared", false)),
                doc("todos", "4", s("text", "Rechnung bezahlen") + "," + s("owner", "ich") + "," + s("due", "2026-12-25"))) + "]");
        JSONArray lists = Api.parse("[" + doc("lists", "l1", s("kind", "shopping") + "," + s("name", "Baumarkt") + "," + n("ts", 5)) + ","
                + doc("lists", "l2", s("kind", "shopping") + "," + s("name", "Drogerie") + "," + n("ts", 6)) + "]");
        return Rows.build(shop, todos, lists, "ich", "2026-12-25");
    }

    @Test
    public void rowsFollowTheRulesOfTheWebApp() throws Exception {
        StringBuilder got = new StringBuilder();
        JSONArray r = sample();
        for (int i = 0; i < r.length(); i++) {
            JSONObject o = r.getJSONObject(i);
            got.append(o.getString("t")).append('|').append(o.optString("s")).append(o.optBoolean("w") ? "!" : "").append('\n');
        }
        assertEquals("Einkauf|\nHafermilch|2 l\nTofu|\nMehl|1,5 kg\nBaumarkt|\nSchrauben|\nDrogerie|\n"
                + "To-dos|\nAltglas wegbringen|24.12.!\nOhne Datum|\nRechnung bezahlen|heute\n", got.toString());
    }

    @Test
    public void shiftOffersTheNextFiveDays() {
        StringBuilder got = new StringBuilder();
        for (java.time.LocalDate d : Shift.days("2026-12-29")) got.append(d).append(' ').append(Shift.label(d, "2026-12-29").toString().replace("\n", " ")).append("; ");
        assertEquals("2026-12-30 Mi Morgen; 2026-12-31 Do 31; 2027-01-01 Fr 1; 2027-01-02 Sa 2; 2027-01-03 So 3; ", got.toString());
    }

    @Test
    public void shiftChangesOnlyTheDate() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Store.prefs(c).edit().putString(Store.ROWS, sample().toString()).commit();
        // Nur Fälliges hat den Knopf: «Ohne Datum» nicht
        assertFalse(Rows.items(Store.rows(c), Widget.TODOS, "todos").getJSONObject(1).getBoolean("b"));
        assertTrue(Rows.items(Store.rows(c), Widget.TODOS, "todos").getJSONObject(2).getBoolean("b"));
        assertFalse(Shift.tap(c, "2", Shift.OPEN));
        assertTrue(Shift.isOpen(c, "2"));
        assertFalse(Shift.tap(c, "2", Shift.OPEN));
        assertFalse(Shift.isOpen(c, "2"));
        Shift.tap(c, "2", Shift.OPEN);
        assertFalse(Shift.tap(c, "2", Toggle.today()));
        assertTrue(Shift.tap(c, "2", Shift.days(Toggle.today()).get(0).toString()));
        assertFalse(Shift.isOpen(c, "2"));
        assertEquals(3, Rows.items(Store.rows(c), Widget.TODOS, "todos").length());
        assertFalse(Rows.items(Store.rows(c), Widget.TODOS, "todos").getJSONObject(0).getBoolean("b"));
        JSONObject op = new JSONArray(Store.prefs(c).getString(Store.OPS, "")).getJSONObject(0);
        String due = op.getString("due");
        // Ein frisch geladener, noch alter Stand zeigt das neue Datum trotzdem
        JSONArray fresh = sample();
        Toggle.reapply(fresh, new JSONArray().put(op));
        assertFalse(Rows.items(fresh, Widget.TODOS, "todos").getJSONObject(0).getBoolean("b"));
        JSONArray w = Toggle.writes(todo(false, false), false, op, "ich", "2026-12-25");
        assertEquals(1, w.length());
        assertEquals("[\"due\"]", w.getJSONObject(0).getJSONObject("updateMask").getJSONArray("fieldPaths").toString());
        assertEquals(due, w.getJSONObject(0).getJSONObject("update").getJSONObject("fields").getJSONObject("due").getString("stringValue"));
        assertEquals(0, Toggle.writes(todo(true, false), false, op, "ich", "2026-12-25").length());
    }

    @Test
    public void overviewStartsOncePerSlot() throws Exception {
        java.time.ZonedDateTime d = java.time.ZonedDateTime.of(2026, 12, 25, 7, 59, 0, 0, Overview.ZONE);
        assertEquals(0, Overview.slot(d));
        assertEquals(8, Overview.next(d).getHour());
        assertEquals(8, Overview.slot(d.plusMinutes(2)));
        assertEquals(12, Overview.next(d.plusMinutes(2)).getHour());
        assertEquals(12, Overview.slot(d.withHour(23)));
        assertEquals("2026-12-26T08:01", Overview.next(d.withHour(23)).toLocalDateTime().toString());
        JSONObject meta = new JSONObject("{'fields':{'dueDay':{'stringValue':'2026-12-25'},'dueDone':{'arrayValue':{'values':[{'integerValue':'8'}]}}}}");
        assertTrue(Overview.sent(meta, "2026-12-25", 8));
        assertFalse(Overview.sent(meta, "2026-12-25", 12));
        assertFalse(Overview.sent(meta, "2026-12-26", 8));
        assertFalse(Overview.sent(new JSONObject("{'fields':{'dueDay':{'nullValue':null},'dueDone':{'arrayValue':{}}}}"), "2026-12-25", 8));
        assertFalse(Overview.sent(null, "2026-12-25", 8));
    }

    @Test
    public void emptyAnswerOfFirestoreGivesNoRows() throws Exception {
        JSONArray none = Api.parse("[{\"readTime\":\"2026-12-25T08:00:00Z\"}]");
        JSONArray r = Rows.build(none, none, none, "ich", "2026-12-25");
        assertEquals(1, Rows.tabs(r, Widget.SHOP).size());
        assertEquals(0, Rows.items(r, Widget.SHOP, "einkauf").length());
    }

    @Test
    public void eachWidgetRemembersItsOwnTab() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Store.prefs(c).edit().putString(Store.ROWS, sample().toString()).commit();
        new Widget().onReceive(c, new android.content.Intent(Widget.SELECT).putExtra("w", 7).putExtra("l", "l1"));
        RowsService.Factory a = new RowsService.Factory(c, Widget.SHOP, 7), b = new RowsService.Factory(c, Widget.SHOP, 8);
        a.onDataSetChanged();
        b.onDataSetChanged();
        assertEquals(1, a.getCount());
        assertEquals(3, b.getCount());
        assertEquals("einkauf", Rows.selected(sample(), Widget.SHOP, "gelöscht"));
    }

    @Test
    public void rowsOfAnOlderVersionShowNoDeadTabs() throws Exception {
        JSONArray old = new JSONArray("[{'k':'head','v':'einkauf','t':'Einkauf'},{'k':'item','v':'einkauf','t':'Tofu'},"
                + "{'k':'head','v':'einkauf','t':'Baumarkt'},{'k':'item','v':'einkauf','t':'Schrauben'}]");
        assertEquals(0, Rows.tabs(old, Widget.SHOP).size());
        assertEquals(2, Rows.items(old, Widget.SHOP, Rows.selected(old, Widget.SHOP, "l1")).length());
    }

    @Test
    public void lateAndHighTodosComeFirst() throws Exception {
        String me = s("owner", "ich");
        JSONArray todos = Api.parse("[" + String.join(",",
                doc("todos", "0", s("text", "G") + "," + me + "," + n("prio", 3) + "," + s("due", "2026-12-25")),
                doc("todos", "1", s("text", "F") + "," + me + "," + n("prio", 2) + "," + n("pos", 1)),
                doc("todos", "2", s("text", "E") + "," + me + "," + n("prio", 2) + "," + n("pos", 2) + "," + s("due", "2026-12-30")),
                doc("todos", "3", s("text", "D") + "," + me + "," + n("prio", 1)),
                doc("todos", "4", s("text", "C") + "," + me + "," + n("prio", 3) + "," + s("due", "2026-12-20") + "," + n("pos", 1)),
                doc("todos", "5", s("text", "B") + "," + me + "," + n("prio", 2) + "," + s("due", "2026-12-10")),
                doc("todos", "6", s("text", "A") + "," + me + "," + n("prio", 1) + "," + s("due", "2026-12-24"))) + "]");
        JSONArray r = Rows.items(Rows.build(new JSONArray(), todos, new JSONArray(), "ich", "2026-12-25"), Widget.TODOS, "todos");
        StringBuilder got = new StringBuilder();
        for (int i = 0; i < r.length(); i++) got.append(r.getJSONObject(i).getString("t"));
        assertEquals("ABCDEFG", got.toString());
    }

    @Test
    public void handSortedItemsComeFirst() throws Exception {
        JSONArray shop = Api.parse("[" + String.join(",",
                doc("shopping", "1", s("text", "C") + "," + n("ts", 1)),
                doc("shopping", "2", s("text", "B") + "," + n("ts", 2) + "," + n("pos", 2)),
                doc("shopping", "3", s("text", "A") + "," + n("ts", 3) + "," + n("pos", 1))) + "]");
        JSONArray r = Rows.items(Rows.build(shop, new JSONArray(), new JSONArray(), "ich", "2026-12-25"), Widget.SHOP, "einkauf");
        assertEquals("ABC", r.getJSONObject(0).getString("t") + r.getJSONObject(1).getString("t") + r.getJSONObject(2).getString("t"));
    }

    @Test
    public void repeatedTodosAppearShortlyBeforeTheyAreDue() throws Exception {
        String me = s("owner", "ich") + "," + n("prio", 2) + ",";
        JSONArray todos = Api.parse("[" + String.join(",",
                doc("todos", "1", s("text", "A") + "," + me + s("repeat", "w") + "," + s("due", "2026-12-27")),
                doc("todos", "2", s("text", "B") + "," + me + s("repeat", "w") + "," + s("due", "2026-12-28")),
                doc("todos", "3", s("text", "C") + "," + me + s("repeat", "m") + "," + s("due", "2027-01-01")),
                doc("todos", "4", s("text", "D") + "," + me + s("repeat", "m") + "," + s("due", "2027-01-02")),
                doc("todos", "5", s("text", "E") + "," + me + s("repeat", "d") + "," + s("due", "2027-01-03")),
                doc("todos", "6", s("text", "F") + "," + me + s("repeat", "m") + "," + s("due", "2027-01-04") + "," + s("by", "ich")),
                doc("todos", "7", s("text", "G") + "," + me + s("due", "2027-01-05"))) + "]");
        JSONArray r = Rows.items(Rows.build(new JSONArray(), todos, new JSONArray(), "ich", "2026-12-25"), Widget.TODOS, "todos");
        StringBuilder got = new StringBuilder();
        for (int i = 0; i < r.length(); i++) got.append(r.getJSONObject(i).getString("t"));
        assertEquals("ACEFG", got.toString());
    }

    /** Wiederkehrendes To-do im Firestore-Format. */
    private static JSONObject todo(boolean done, boolean spawned) throws Exception {
        return new JSONObject("{\"updateTime\":\"T\",\"fields\":{" + String.join(",", s("text", "Abfall"), s("owner", "ich"), b("shared", true),
                n("prio", 1), s("list", "todos"), s("due", "2026-12-11"), s("repeat", "w"), b("done", done), b("spawned", spawned)) + "}}");
    }
    private static JSONObject op(boolean done) throws Exception {
        return new JSONObject().put("c", "todos").put("id", "a").put("done", done).put("at", 5).put("n", "b");
    }

    @Test
    public void tickingARepeatingTodoCreatesTheNextOne() throws Exception {
        JSONArray w = Toggle.writes(todo(false, false), false, op(true), "ich", "2026-12-25");
        assertEquals(2, w.length());
        JSONObject f = w.getJSONObject(0).getJSONObject("update").getJSONObject("fields");
        assertTrue(f.getJSONObject("done").getBoolean("booleanValue"));
        assertTrue(f.getJSONObject("spawned").getBoolean("booleanValue"));
        assertEquals("ich", f.getJSONObject("doneBy").getString("stringValue"));
        assertEquals("T", w.getJSONObject(0).getJSONObject("currentDocument").getString("updateTime"));
        JSONObject next = w.getJSONObject(1).getJSONObject("update").getJSONObject("fields");
        assertEquals("2026-12-25", next.getJSONObject("due").getString("stringValue"));
        assertEquals("b", next.getJSONObject("id").getString("stringValue"));
        assertFalse(next.getJSONObject("done").getBoolean("booleanValue"));
    }

    @Test
    public void tickingDoesNotRepeatTwiceAndUndoRemovesTheNextOne() throws Exception {
        assertEquals(0, Toggle.writes(todo(true, true), false, op(true), "ich", "2026-12-25").length());
        assertEquals(1, Toggle.writes(todo(false, true), false, op(true), "ich", "2026-12-25").length());
        JSONArray w = Toggle.writes(todo(true, true), true, op(false), "ich", "2026-12-25");
        assertEquals(2, w.length());
        assertTrue(w.getJSONObject(1).getString("delete").endsWith("/todos/b"));
    }

    private static String store(String trips, long at, long... ticks) throws Exception {
        JSONArray t = new JSONArray();
        for (long d : ticks) t.put(new JSONObject().put("doneAt", d));
        return Trip.store(new JSONArray(trips), "ich", at, id -> t);
    }

    @Test
    public void ticksBelongToTheRunningTrip() throws Exception {
        long h = 3600_000L;
        String own = "[{'id':'ich','sid':'migros','at':1000}]";
        assertEquals("migros", store(own, 1000 + h));
        assertEquals("vor dem Start", "", store(own, 999));
        assertEquals("nach zwei Stunden", "", store(own, 1000 + 3 * h));
        assertEquals("verlängert", "migros", store(own, 1000 + 3 * h, 1000 + h + h / 2));
        assertEquals("Lücke", "", store(own, 1000 + 6 * h, 1000 + h, 1000 + 5 * h));
        assertEquals("kein Einkauf", "", store("[]", 5));
        assertEquals("nur die andere Person", "", store("[{'id':'sie','sid':'coop','at':1000}]", 2000));

        // Ohne Empfang getippt, übertragen erst nach dem Beenden oder Wechseln
        String ended = "[{'id':'ich','sid':'','was':'migros','from':1000,'to':5000}]";
        assertEquals("migros", store(ended, 4000));
        assertEquals("", store(ended, 6000));
        String moved = "[{'id':'ich','sid':'coop','at':5000,'was':'migros','from':1000,'to':5000}]";
        assertEquals("migros", store(moved, 4000));
        assertEquals("coop", store(moved, 6000));

        // Beigetreten
        String me = "{'id':'ich','sid':'','host':'sie','shop':'coop','at':2000}";
        assertEquals("coop", store("[" + me + ",{'id':'sie','sid':'coop','at':1000}]", 3000));
        assertEquals("vor dem Beitreten", "", store("[" + me + ",{'id':'sie','sid':'coop','at':1000}]", 1500));
        assertEquals("beendet", "", store("[" + me + ",{'id':'sie','sid':'','was':'coop','from':1000,'to':4000}]", 5000));
        assertEquals("späterer Einkauf", "", store("[" + me + ",{'id':'sie','sid':'migros','at':" + 24 * h + "}]", 25 * h));
    }

    @Test
    public void tickingAnItemSavesStoreAndPerson() throws Exception {
        JSONObject open = new JSONObject("{'updateTime':'T','fields':{'done':{'booleanValue':false}}}"), closed = new JSONObject("{'updateTime':'T','fields':{'done':{'booleanValue':true}}}");
        JSONObject op = op(true).put("c", "shopping").put("store", "migros");
        JSONObject u = Toggle.writes(open, false, op, "ich", "2026-12-25").getJSONObject(0);
        assertEquals("[\"done\",\"doneAt\",\"doneBy\",\"store\"]", u.getJSONObject("updateMask").getJSONArray("fieldPaths").toString());
        JSONObject f = u.getJSONObject("update").getJSONObject("fields");
        assertEquals("migros", f.getJSONObject("store").getString("stringValue"));
        assertEquals("ich", f.getJSONObject("doneBy").getString("stringValue"));
        f = Toggle.writes(open, false, op.put("store", ""), "ich", "2026-12-25").getJSONObject(0).getJSONObject("update").getJSONObject("fields");
        assertTrue(f.getJSONObject("store").has("nullValue"));
        f = Toggle.writes(closed, false, op(false).put("c", "shopping"), "ich", "2026-12-25").getJSONObject(0).getJSONObject("update").getJSONObject("fields");
        assertTrue(f.getJSONObject("store").has("nullValue"));
        assertTrue(f.getJSONObject("doneBy").has("nullValue"));
    }

    @Test
    public void nearestShopIsChosen() throws Exception {
        String map = "{'elements':[{'lat':46.7580,'lon':7.6280,'tags':{'name':'Migros','shop':'supermarket'}},"
                + "{'lat':46.7580,'lon':7.6285,'tags':{'name':'Coop City','shop':'department_store'}},"
                + "{'lat':46.7580,'lon':7.6281,'tags':{'name':'Schmuck','shop':'jewelry'}},"
                + "{'members':[{'role':'outer','geometry':[{'lat':46.75,'lon':7.62},{'lat':46.75,'lon':7.63},{'lat':46.751,'lon':7.63},{'lat':46.75,'lon':7.62}]}],'tags':{'name':'Weit'}}]}";
        java.util.List<Shops.Shop> shops = Shops.parse(new JSONObject(map), 46.7580, 7.6280);
        JSONArray saved = new JSONArray("[{'id':'m','name':'Migros Bälliz'},{'id':'c','name':'Coop City','lat':46.7580,'lng':7.6285}]");
        assertEquals("m", Shops.choose(46.7580, 7.6280, saved, shops, "", 10).getString("id"));
        assertEquals("eben beendet", "c", Shops.choose(46.7580, 7.6280, saved, shops, "m", 10).getString("id"));
        JSONObject fresh = Shops.choose(46.7580, 7.6280, new JSONArray(), shops, "", 10);
        assertEquals("Migros", fresh.getString("name"));
        assertFalse(fresh.has("id"));
        assertEquals(null, Shops.choose(46.9, 7.4, saved, new java.util.ArrayList<>(), "", 10));
        // Eigenes Verzeichnis: Umriss und Tankstelle, unbekannte Läden nur in der Nähe
        JSONArray tile = new JSONArray("[['Coop City',1,[4675790,762840,4675790,762900,4675830,762900,4675830,762840,4675790,762840]],['Shell',2,[4676540,762580]],['Fressnapf',0,[4676540,762700]]]");
        assertEquals("Coop City", Shops.choose(46.7581, 7.6287, new JSONArray(), Shops.tile(tile, 46.7581, 7.6287), "", 10).getString("name"));
        assertEquals("Shell", Shops.choose(46.7654, 7.6260, new JSONArray(), Shops.tile(tile, 46.7654, 7.6260), "", 10).getString("name"));
        assertEquals(null, Shops.choose(46.7654, 7.6276, new JSONArray(), Shops.tile(tile, 46.7654, 7.6276), "", 10));
        // Name mit Ort, ausser er steht schon darin
        JSONArray towns = new JSONArray("[['Coop',1,[4678300,760800],'Heimberg'],['Coop Spiez',1,[4668954,767564],'Spiez']]");
        assertEquals("Coop Heimberg", Shops.choose(46.7830, 7.6080, new JSONArray(), Shops.tile(towns, 46.7830, 7.6080), "", 10).getString("name"));
        assertEquals("Coop Spiez", Shops.choose(46.68954, 7.67564, new JSONArray(), Shops.tile(towns, 46.68954, 7.67564), "", 10).getString("name"));
        // Gleicher Name, andere Filiale: neuer Laden statt des weit entfernten
        JSONArray far = new JSONArray("[{'id':'a','name':'Coop Thun','lat':46.9,'lng':7.4},{'id':'b','name':'Volg'}]");
        assertEquals("Coop Thun 2", Shops.named("Coop Thun", far, 46.7580, 7.6280).getString("name"));
        assertFalse(Shops.named("Coop Thun", far, 46.7580, 7.6280).has("id"));
        assertEquals("a", Shops.named("coop thun", far, 46.9001, 7.4).getString("id"));
        assertEquals("b", Shops.named("Volg", far, 46.7580, 7.6280).getString("id"));
        // Ungenauer Standort 130 m daneben: erst mit passender Genauigkeit
        java.util.List<Shops.Shop> none = new java.util.ArrayList<>();
        assertEquals(null, Shops.choose(46.7580, 7.6302, saved, none, "", 10));
        assertEquals("c", Shops.choose(46.7580, 7.6302, saved, none, "", 100).getString("id"));
        // Gelernte Punkte entscheiden zwischen zwei Läden nebeneinander, auch wenn die Karte den anderen meint
        JSONArray learned = new JSONArray("[{'id':'m','name':'Migros Bälliz','lat':46.7580,'lng':7.6280},"
                + "{'id':'c','name':'Coop City','lat':46.7580,'lng':7.6285,'pts':'46.75800,7.62805,20;46.75801,7.62803,25;46.75799,7.62804,20'}]");
        assertEquals("c", Shops.choose(46.7580, 7.6280, learned, shops, "", 20).getString("id"));
    }

    @Test
    public void startAndEndKeepThePartBefore() throws Exception {
        JSONObject f = Shopping.startFields(null, "ich", "m", "Migros", "einkauf", 100, 100, true);
        assertEquals("m", f.getJSONObject("sid").getString("stringValue"));
        assertEquals("100", f.getJSONObject("w").getString("integerValue"));
        assertTrue(f.getJSONObject("fresh").getBoolean("booleanValue"));
        f = Shopping.startFields(new JSONObject("{'id':'ich','host':'sie','shop':'c','at':50}"), "ich", "m", "Laden 1", "l1", 100, 7, false);
        assertEquals("c", f.getJSONObject("was").getString("stringValue"));
        assertEquals("50", f.getJSONObject("from").getString("integerValue"));
        assertEquals("", f.getJSONObject("store").getString("stringValue"));
        assertFalse(f.has("host") || f.has("fresh"));
        f = Shopping.base(new JSONObject("{'id':'ich','sid':'m','at':50}"), "ich", 200, 7);
        assertEquals("", f.getJSONObject("sid").getString("stringValue"));
        assertEquals("m", f.getJSONObject("was").getString("stringValue"));
        assertEquals("200", f.getJSONObject("to").getString("integerValue"));
    }

    @Test
    public void endIsQueuedOnce() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        assertFalse(Shopping.end(c));
        Store.prefs(c).edit().putString(Store.TRIP, "{'sid':'m','name':'Migros'}").commit();
        assertTrue(Shopping.end(c));
        assertFalse(Shopping.end(c));
        JSONArray ops = new JSONArray(Store.prefs(c).getString(Store.OPS, ""));
        assertEquals(1, ops.length());
        JSONArray rows = sample();
        Toggle.reapply(rows, ops);
        assertEquals(sample().toString(), rows.toString());
    }

    @Test
    public void rendersTrip() throws Exception {
        Store.prefs(RuntimeEnvironment.getApplication()).edit().putString(Store.TRIP, "{'sid':'m','name':'Migros Bälliz'}").commit();
        render("einkauf-unterwegs", Widget.SHOP);
    }

    @Test
    public void nextDueIsNeverInThePast() {
        assertEquals("2026-12-26", Toggle.nextDue("", "d", "2026-12-25"));
        assertEquals("2026-12-26", Toggle.nextDue("2026-12-25", "d", "2026-12-25"));
        assertEquals("2027-01-10", Toggle.nextDue("2026-10-10", "m", "2026-12-25"));
    }

    @Test
    public void tapTicksAndSecondTapUndoes() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Store.prefs(c).edit().putString(Store.ROWS, sample().toString()).commit();
        assertTrue(Toggle.tap(c, Widget.TODOS, "1"));
        JSONArray rows = new JSONArray(Store.prefs(c).getString(Store.ROWS, ""));
        assertEquals(2, Rows.items(rows, Widget.TODOS, "todos").length());
        assertEquals(3, Rows.items(rows, Widget.SHOP, "einkauf").length());
        assertEquals("1", Rows.lastDone(rows, Widget.TODOS).getString("id"));
        assertTrue(Toggle.tap(c, Widget.TODOS, "1"));
        assertEquals(null, Rows.lastDone(Store.rows(c), Widget.TODOS));
        assertEquals(3, Rows.items(Store.rows(c), Widget.TODOS, "todos").length());
        JSONArray ops = new JSONArray(Store.prefs(c).getString(Store.OPS, ""));
        assertTrue(ops.getJSONObject(0).getBoolean("done"));
        assertFalse(ops.getJSONObject(1).getBoolean("done"));
        assertEquals(ops.getJSONObject(0).getString("n"), ops.getJSONObject(1).getString("n"));
        assertFalse(Toggle.tap(c, Widget.TODOS, "gibtsnicht"));
    }

    @Test
    public void rendersLight() throws Exception { render("einkauf-hell", Widget.SHOP); }

    @Test
    @Config(sdk = 34, qualifiers = "w360dp-h700dp-night-xhdpi")
    public void rendersDark() throws Exception { render("todos-dunkel", Widget.TODOS); }

    private void render(String name, String view) throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Store.prefs(c).edit().putString(Store.TOKEN, "x").putString(Store.ROWS, sample().toString())
                .putLong(Store.TIME, System.currentTimeMillis()).commit();
        assertTrue(Toggle.tap(c, view, view.equals(Widget.SHOP) ? "1" : "4"));
        Shift.tap(c, "2", Shift.OPEN);
        View w = Widget.views(c, view, 7).apply(c, new FrameLayout(c));
        // Die Zeilen liefert auf dem Handy der RowsService, hier werden sie direkt eingesetzt.
        RowsService.Factory f = new RowsService.Factory(c, view, 7);
        f.onDataSetChanged();
        assertTrue(f.getCount() > 0);
        w.findViewById(R.id.empty).setVisibility(View.GONE);
        FrameLayout area = (FrameLayout) w.findViewById(R.id.list).getParent();
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < f.getCount(); i++) col.addView(f.getViewAt(i).apply(c, col));
        area.addView(col);
        int W = 640, H = 860;
        w.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        w.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        // Buntes Hintergrundbild, um die Durchsicht und die Lesbarkeit zu beurteilen
        Canvas canvas = new Canvas(bmp);
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setShader(new android.graphics.LinearGradient(0, 0, W, H, new int[]{0xff2e8b57, 0xfff4a460, 0xff20344f}, null, android.graphics.Shader.TileMode.CLAMP));
        canvas.drawPaint(paint);
        paint.setShader(null);
        paint.setColor(0xffffffff);
        canvas.drawCircle(420, 420, 130, paint);
        paint.setColor(0xff101010);
        canvas.drawCircle(150, 640, 110, paint);
        w.draw(canvas);
        File dir = new File("build/shots");
        assertFalse(!dir.exists() && !dir.mkdirs());
        try (FileOutputStream o = new FileOutputStream(new File(dir, name + ".png"))) { bmp.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }

    /** Chrome fragt die App nach dem Standort der Web-App: Erlaubnis, dann erst ein genauer Standort. */
    @Test
    public void webAppGetsLocation() throws Exception {
        android.app.Application c = (android.app.Application) RuntimeEnvironment.getApplication();
        java.util.List<String> got = new java.util.ArrayList<>();
        android.support.customtabs.trusted.ITrustedWebActivityCallback.Stub stub = new android.support.customtabs.trusted.ITrustedWebActivityCallback.Stub() {
            @Override public void onExtraCallback(String name, android.os.Bundle b) {
                got.add(name + " " + (b.containsKey("latitude") ? b.getDouble("latitude") : b.get("locationPermissionResult")));
            }
        };
        java.lang.reflect.Constructor<androidx.browser.trusted.TrustedWebActivityCallbackRemote> make =
                androidx.browser.trusted.TrustedWebActivityCallbackRemote.class.getDeclaredConstructor(android.support.customtabs.trusted.ITrustedWebActivityCallback.class);
        make.setAccessible(true);
        androidx.browser.trusted.TrustedWebActivityCallbackRemote to = make.newInstance(stub);
        org.robolectric.shadows.ShadowApplication app = org.robolectric.Shadows.shadowOf(c);
        WebService.Locations l = new WebService.Locations();
        android.os.Bundle exact = new android.os.Bundle();
        exact.putBoolean("enableHighAccuracy", true);

        l.handleExtraCommand(c, WebService.Locations.CHECK, new android.os.Bundle(), to);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals(AskLocationActivity.class.getName(), app.getNextStartedActivity().getComponent().getClassName());
        app.grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION);
        l.handleExtraCommand(c, WebService.Locations.CHECK, new android.os.Bundle(), to);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals(java.util.Arrays.asList(WebService.Locations.CHECK + " true"), got);

        org.robolectric.shadows.ShadowLocationManager places = org.robolectric.Shadows.shadowOf(c.getSystemService(android.location.LocationManager.class));
        for (String p : new String[]{"gps", "network", "fused"}) places.setProviderEnabled(p, false);
        l.handleExtraCommand(c, WebService.Locations.START, exact, to);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals("onNewLocationError null", got.remove(1));
        places.setProviderEnabled("gps", true);
        assertTrue(l.handleExtraCommand(c, WebService.Locations.START, exact, to).getBoolean("success"));
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        l.onLocationChanged(at(46.2, 90)); // sofort weitergeben, die Web-App wartet selbst auf den besten
        assertEquals("onNewLocationAvailable 46.2", got.get(1));

        l.handleExtraCommand(c, WebService.Locations.START, exact, to);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        android.location.Location old = at(46.3, 20);
        old.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
        places.setLastKnownLocation("gps", old);
        org.robolectric.shadows.ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("onNewLocationAvailable 46.3", got.get(2)); // nach fünf Sekunden der letzte bekannte
        places.setLastKnownLocation("gps", null);
        l.handleExtraCommand(c, WebService.Locations.START, exact, to);
        org.robolectric.shadows.ShadowLooper.idleMainLooper(13, java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("onNewLocationError null", got.remove(3));
        // Gilt die App als Hintergrund, meldet sie das sofort und nimmt den Standort aus dem kurz geöffneten Fenster
        org.robolectric.shadows.ShadowAppOpsManager ops = org.robolectric.Shadows.shadowOf(c.getSystemService(android.app.AppOpsManager.class));
        int uid = android.os.Process.myUid(), no = android.app.AppOpsManager.MODE_IGNORED;
        ops.setMode(android.app.AppOpsManager.OPSTR_FINE_LOCATION, uid, c.getPackageName(), no);
        ops.setMode(android.app.AppOpsManager.OPSTR_COARSE_LOCATION, uid, c.getPackageName(), no);
        l.handleExtraCommand(c, WebService.Locations.START, exact, to);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals("onNewLocationError null", got.remove(3));
        HereActivity here = org.robolectric.Robolectric.buildActivity(HereActivity.class).setup().get();
        places.simulateLocation(at(46.5, 10));
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertTrue(here.isFinishing());
        assertTrue(got.toString(), got.contains("onNewLocationAvailable 46.5"));
        while (got.size() > 3) got.remove(3);
        // Direkter Weg: Der Standort kommt mit dem Link in die Web-App zurück
        while (app.getNextStartedActivity() != null) { }
        android.content.Intent ask = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("zuhausewidget://here?back=1"));
        here = org.robolectric.Robolectric.buildActivity(HereActivity.class, ask).setup().get();
        places.simulateLocation(at(46.25, 10));
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertTrue(here.isFinishing());
        android.content.Intent answer = app.getNextStartedActivity();
        assertEquals(MainActivity.class.getName(), answer.getComponent().getClassName());
        assertEquals(Widget.BASE + "ort=46.250000,7.600000,10", answer.getDataString());
        assertTrue(MainActivity.withVersion(c, answer.getData()).toString().matches(".*/\\?app=android&v=\\d+#ort=46.*"));
        assertTrue(MainActivity.withVersion(c, android.net.Uri.parse("https://mollv1.github.io/zuhause/#rezept=A%20B|2")).toString().matches("https://mollv1.github.io/zuhause/\\?app=android&v=\\d+#rezept=A%20B\\|2"));
        while (got.size() > 3) got.remove(3); // auch der wartende Dienst hat ihn bekommen
        l.handleExtraCommand(c, WebService.Locations.STOP, new android.os.Bundle(), null);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        l.onLocationChanged(at(46.4, 5));
        assertEquals(3, got.size());
        assertFalse(l.handleExtraCommand(c, "anderes", new android.os.Bundle(), to).getBoolean("success"));
    }
    @Test
    public void updateTakesOnlyANumber() {
        assertEquals(37, UpdateActivity.number(android.net.Uri.parse("zuhausewidget://update?v=37")));
        assertEquals(0, UpdateActivity.number(android.net.Uri.parse("zuhausewidget://update?v=../x")));
        assertEquals(0, UpdateActivity.number(null));
    }
    private static android.location.Location at(double lat, float accuracy) {
        android.location.Location l = new android.location.Location("gps");
        l.setLatitude(lat);
        l.setLongitude(7.6);
        l.setAccuracy(accuracy);
        l.setTime(System.currentTimeMillis());
        return l;
    }
}
