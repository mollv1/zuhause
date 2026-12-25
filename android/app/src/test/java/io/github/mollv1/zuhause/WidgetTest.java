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
        JSONArray lists = Api.parse("[" + doc("lists", "l1", s("kind", "shopping") + "," + s("name", "Baumarkt") + "," + n("ts", 5)) + "]");
        return Rows.build(shop, todos, lists, "ich", "2026-12-25");
    }

    @Test
    public void rowsFollowTheRulesOfTheWebApp() throws Exception {
        StringBuilder got = new StringBuilder();
        JSONArray r = sample();
        for (int i = 0; i < r.length(); i++) {
            JSONObject o = r.getJSONObject(i);
            got.append(o.getString("t")).append('|').append(o.getString("s")).append(o.getBoolean("w") ? "!" : "").append('\n');
        }
        assertEquals("Einkauf (3)|\nHafermilch|2 l\nTofu|\nMehl|1,5 kg\nBaumarkt (1)|\nSchrauben|\n"
                + "To-dos (3)|\nAltglas wegbringen|24.12.!\nRechnung bezahlen|heute\nOhne Datum|\n", got.toString());
    }

    @Test
    public void emptyAnswerOfFirestoreGivesNoRows() throws Exception {
        JSONArray none = Api.parse("[{\"readTime\":\"2026-12-25T08:00:00Z\"}]");
        assertEquals(0, Rows.build(none, none, none, "ich", "2026-12-25").length());
    }

    @Test
    public void rendersLight() throws Exception { render("widget-hell"); }

    @Test
    @Config(sdk = 34, qualifiers = "w360dp-h700dp-night-xhdpi")
    public void rendersDark() throws Exception { render("widget-dunkel"); }

    private void render(String name) throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Store.prefs(c).edit().putString(Store.TOKEN, "x").putString(Store.ROWS, sample().toString())
                .putLong(Store.TIME, System.currentTimeMillis()).commit();
        View w = Widget.views(c).apply(c, new FrameLayout(c));
        // Die Zeilen liefert auf dem Handy der RowsService, hier werden sie direkt eingesetzt.
        RowsService.Factory f = new RowsService.Factory(c);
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
        w.draw(new Canvas(bmp));
        File dir = new File("build/shots");
        assertFalse(!dir.exists() && !dir.mkdirs());
        try (FileOutputStream o = new FileOutputStream(new File(dir, name + ".png"))) { bmp.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
}
