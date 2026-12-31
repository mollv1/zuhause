package io.github.mollv1.zuhause;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Messenger;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Legt das Widget wie ein Startbildschirm ab und tippt mit echten Berührungen darauf. */
@RunWith(AndroidJUnit4.class)
public class WidgetOnDeviceTest {
    private final Instrumentation ins = InstrumentationRegistry.getInstrumentation();
    private final Context c = ins.getTargetContext();
    private AppWidgetHostView widget;
    private AppWidgetHost host;

    /** Android gibt den Standort nur mit sichtbarem Fenster. HereActivity muss dafür genügen. */
    @Test
    public void windowUnlocksLocation() throws Exception {
        ins.getUiAutomation().grantRuntimePermission(c.getPackageName(), "android.permission.ACCESS_COARSE_LOCATION");
        ins.getUiAutomation().grantRuntimePermission(c.getPackageName(), "android.permission.ACCESS_FINE_LOCATION");
        Activity a = ins.startActivitySync(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("zuhausewidget://here")).setPackage(c.getPackageName()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        SystemClock.sleep(1000);
        boolean blocked = WebService.Locations.blocked(c);
        ins.runOnMainSync(a::finish);
        org.junit.Assert.assertFalse(blocked);
    }

    /** Lädt das echte Release 1.36 und geht bis zum Installer. Installieren geht hier nicht: Es hat einen anderen Schlüssel. */
    @Test
    public void updateReachesInstaller() throws Exception {
        Activity a = ins.startActivitySync(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("zuhausewidget://update?v=36")).setPackage(c.getPackageName()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        String top = "";
        for (int i = 0; i < 60 && !top.matches(".*(packageinstaller|settings).*"); i++) {
            SystemClock.sleep(1000);
            android.view.accessibility.AccessibilityNodeInfo n = ins.getUiAutomation().getRootInActiveWindow();
            if (n != null && n.getPackageName() != null) top = n.getPackageName().toString();
        }
        ins.getUiAutomation().performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME);
        ins.runOnMainSync(a::finish);
        assertTrue(top, top.matches(".*(packageinstaller|settings).*"));
    }

    /** «Einschalten» in der Web-App: Chrome startet diese Abfrage und wartet auf ihre Antwort. */
    @Test
    public void notificationRequestAnswers() throws Exception {
        if (Build.VERSION.SDK_INT < 33) return;
        ins.getUiAutomation().grantRuntimePermission(c.getPackageName(), "android.permission.POST_NOTIFICATIONS");
        CountDownLatch done = new CountDownLatch(1);
        int[] status = {-1};
        Messenger answer = new Messenger(new Handler(Looper.getMainLooper(), msg -> {
            status[0] = msg.getData().getInt("permissionStatus", -1);
            done.countDown();
            return true;
        }));
        Activity a = ins.startActivitySync(new Intent(c, ConnectActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        a.startActivity(new Intent().setClassName(c, "com.google.androidbrowserhelper.trusted.NotificationPermissionRequestActivity")
                .putExtra("notificationChannelName", "Allgemein").putExtra("messenger", answer));
        assertTrue("Antwort", done.await(20, TimeUnit.SECONDS));
        assertEquals("erlaubt", 0, status[0]);
        ins.runOnMainSync(a::finish);
    }

    @Test
    public void tabsAndTicksWorkByTouch() throws Exception {
        String rows = "[{'k':'head','v':'einkauf','l':'einkauf','t':'Einkauf'},"
                + "{'k':'item','v':'einkauf','l':'einkauf','id':'1','t':'Tofu','s':''},"
                + "{'k':'item','v':'einkauf','l':'einkauf','id':'2','t':'Mehl','s':'1 kg'},"
                + "{'k':'head','v':'einkauf','l':'l1','t':'Baumarkt'},"
                + "{'k':'item','v':'einkauf','l':'l1','id':'3','t':'Schrauben','s':''},"
                + "{'k':'head','v':'einkauf','l':'l2','t':'Leer'}]";
        place(Widget.class, rows);
        waitFor("[Tofu, Mehl]");
        marked("Einkauf (2)");
        tap("Baumarkt (1)");
        waitFor("[Schrauben]");
        marked("Baumarkt (1)");
        // Auch nach dem automatischen Aktualisieren bleibt die Markierung
        Widget.redraw(c);
        marked("Baumarkt (1)");
        tap("Leer");
        waitFor("[]");
        marked("Leer");
        tap("Einkauf (2)");
        waitFor("[Tofu, Mehl]");
        marked("Einkauf (2)");
        tap("Tofu");
        waitFor("[Mehl]");
        tap("Rückgängig");
        waitFor("[Tofu, Mehl]");
        // Android ruft das neue Widget auf langsamen Emulatoren erst nach einer Weile zum ersten Mal auf
        boolean alarm = false;
        for (int i = 0; i < 60 && !(alarm = shell("dumpsys alarm").contains(Widget.TICK)); i++) SystemClock.sleep(1000);
        assertTrue("Wecker gestellt", alarm);
        host.deleteHost();
    }

    @Test
    public void shiftWorksByTouch() throws Exception {
        place(TodoWidget.class, "[{'k':'head','v':'todos','l':'todos','t':'To-dos'},"
                + "{'k':'item','v':'todos','l':'todos','id':'1','t':'Altglas','s':'24.12.','w':true,'b':true},"
                + "{'k':'item','v':'todos','l':'todos','id':'2','t':'Lampe','s':''}]");
        waitFor("[Altglas, Verschieben, Lampe]");
        List<String> days = new ArrayList<>();
        for (java.time.LocalDate d : Shift.days(Toggle.today())) days.add(Shift.label(d, Toggle.today()).toString());
        String all = "[Altglas, Verschieben, " + String.join(", ", days) + ", Lampe]";
        tap("Verschieben");
        waitFor(all);
        tap("Verschieben");
        waitFor("[Altglas, Verschieben, Lampe]");
        tap("Verschieben");
        waitFor(all);
        tap(days.get(4));
        waitFor("[Altglas, Lampe]");
        host.deleteHost();
    }

    /** «Jetzt einkaufen»: Die Suche öffnet sich und die Standortabfrage antwortet immer, auch ohne Empfang. */
    @Test
    public void shoppingButtonAsksForTheLocation() throws Exception {
        for (String p : new String[]{"ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION"})
            ins.getUiAutomation().grantRuntimePermission(c.getPackageName(), "android.permission." + p);
        CountDownLatch done = new CountDownLatch(1);
        ins.runOnMainSync(() -> Place.find(c, l -> done.countDown()));
        assertTrue("Antwort", done.await(25, TimeUnit.SECONDS));

        place(Widget.class, "[{'k':'head','v':'einkauf','l':'einkauf','t':'Einkauf'}]");
        // Das Netz wird nicht gebraucht: Der Test schliesst die Suche sofort wieder
        Store.prefs(c).edit().putString(Store.TOKEN, "x").putLong(Store.TIME, 1).commit();
        Widget.redraw(c);
        for (int i = 0; i < 40 && !visible("Jetzt einkaufen"); i++) SystemClock.sleep(250);
        Instrumentation.ActivityMonitor m = ins.addMonitor(StartActivity.class.getName(), null, false);
        tap("Jetzt einkaufen");
        Activity a = ins.waitForMonitorWithTimeout(m, 20_000);
        assertNotNull("Suche geöffnet", a);
        ins.runOnMainSync(a::finish);
        // Läuft ein Einkauf, steht dort der Laden und er lässt sich beenden
        Store.prefs(c).edit().putString(Store.TOKEN, "x").putString(Store.TRIP, "{'sid':'m','name':'Migros'}").commit();
        Widget.redraw(c);
        for (int i = 0; i < 40 && !visible("Einkauf bei Migros"); i++) SystemClock.sleep(250);
        tap("Beenden");
        for (int i = 0; i < 40 && !visible("Jetzt einkaufen"); i++) SystemClock.sleep(250);
        assertTrue("beendet", visible("Jetzt einkaufen"));
        host.deleteHost();
        Store.prefs(c).edit().clear().commit();
    }

    private boolean visible(String text) {
        boolean[] ok = {false};
        ins.runOnMainSync(() -> ok[0] = find(widget, text) != null);
        return ok[0];
    }

    private String shell(String command) throws Exception {
        try (ParcelFileDescriptor p = ins.getUiAutomation().executeShellCommand(command);
             FileInputStream in = new FileInputStream(p.getFileDescriptor())) {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return b.toString("UTF-8");
        }
    }

    private void place(Class<?> provider, String rows) throws Exception {
        // Ohne Anmeldung greift der Test nie auf das Netz zu
        Store.prefs(c).edit().clear().putString(Store.ROWS, new JSONArray(rows).toString()).commit();
        shell("appwidget grantbind --package " + c.getPackageName() + " --user 0");
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        host = new AppWidgetHost(c, 77);
        host.deleteHost();
        int id = host.allocateAppWidgetId();
        assertTrue("binden", m.bindAppWidgetIdIfAllowed(id, new ComponentName(c, provider)));
        Activity a = ins.startActivitySync(new Intent(c, ConnectActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        ins.runOnMainSync(() -> {
            host.startListening();
            widget = host.createView(a, id, m.getAppWidgetInfo(id));
            FrameLayout f = new FrameLayout(a);
            f.setPadding(0, 250, 0, 0);
            f.addView(widget, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1100));
            a.setContentView(f);
        });
        // Auf langsamen Emulatoren kommt der erste Aufruf von Android manchmal erst nach dem Zeitlimit
        Widget.redraw(c);
    }

    /** Genau dieser Tab ist markiert, und das bleibt so. */
    private void marked(String tab) {
        SystemClock.sleep(300);
        for (int i = 0; i < 8; i++) {
            List<String> on = new ArrayList<>();
            ins.runOnMainSync(() -> white(widget.findViewById(R.id.tabs), on));
            assertEquals("Markierung nach " + i * 300 + " ms", "[" + tab + "]", on.toString());
            SystemClock.sleep(300);
        }
    }

    private void white(View v, List<String> out) {
        if (v instanceof TextView && ((TextView) v).getCurrentTextColor() == 0xffffffff) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) white(((ViewGroup) v).getChildAt(i), out);
    }

    private void waitFor(String want) {
        String got = "";
        for (int i = 0; i < 60; i++) {
            SystemClock.sleep(250);
            List<String> l = new ArrayList<>();
            ins.runOnMainSync(() -> {
                View list = widget.findViewById(R.id.list);
                if (list != null && list.getVisibility() == View.VISIBLE) texts(list, l);
            });
            got = l.toString();
            if (got.equals(want)) return;
        }
        List<String> all = new ArrayList<>();
        ins.runOnMainSync(() -> texts(widget, all));
        assertEquals("Alles im Widget: " + all, want, got);
    }

    /** Sichtbare Texte, in der Liste nur die Namen der Einträge. */
    private void texts(View v, List<String> out) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof TextView && v.getId() != R.id.side) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    private View find(View v, String text) {
        if (v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof TextView && text.equals(((TextView) v).getText().toString())) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View f = find(((ViewGroup) v).getChildAt(i), text);
            if (f != null) return f;
        }
        return null;
    }

    private void tap(String text) {
        int[] xy = new int[2];
        boolean[] ok = {false};
        ins.runOnMainSync(() -> {
            View v = find(widget, text);
            if (v == null) return;
            v.getLocationOnScreen(xy);
            xy[0] += v.getWidth() / 2;
            xy[1] += v.getHeight() / 2;
            ok[0] = true;
        });
        if (!ok[0]) {
            List<String> all = new ArrayList<>();
            ins.runOnMainSync(() -> texts(widget, all));
            assertNotNull("Nicht gefunden: " + text + " in " + all, null);
        }
        long t = SystemClock.uptimeMillis();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            MotionEvent e = MotionEvent.obtain(t, SystemClock.uptimeMillis(), action, xy[0], xy[1], 0);
            e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            ins.getUiAutomation().injectInputEvent(e, true);
            e.recycle();
            SystemClock.sleep(60);
        }
    }
}
