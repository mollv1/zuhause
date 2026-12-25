package io.github.mollv1.zuhause;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.format.DateUtils;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Widget für die Einkaufslisten. TodoWidget zeigt dasselbe für die To-dos. */
public class Widget extends AppWidgetProvider {
    static final String REFRESH = "io.github.mollv1.zuhause.REFRESH";
    static final String TOGGLE = "io.github.mollv1.zuhause.TOGGLE";
    static final String SHOP = "einkauf", TODOS = "todos";
    static final String BASE = "https://mollv1.github.io/zuhause/?app=android#";

    static boolean exists(Context c) {
        return ids(c, SHOP).length + ids(c, TODOS).length > 0;
    }

    private static int[] ids(Context c, String view) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, TODOS.equals(view) ? TodoWidget.class : Widget.class));
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        redraw(c);
        RefreshJob.schedulePeriodic(c);
        RefreshJob.now(c);
    }

    @Override
    public void onDisabled(Context c) {
        if (!exists(c)) RefreshJob.cancelAll(c);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        if (REFRESH.equals(i.getAction())) {
            RefreshJob.schedulePeriodic(c);
            RefreshJob.now(c);
        } else if (TOGGLE.equals(i.getAction())) {
            if (Toggle.tap(c, i.getStringExtra("v"), i.getStringExtra("id"))) {
                redraw(c);
                RefreshJob.afterToggle(c);
            }
        } else super.onReceive(c, i);
    }

    static void redraw(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (String view : new String[]{SHOP, TODOS}) {
            int[] ids = ids(c, view);
            if (ids.length == 0) continue;
            m.updateAppWidget(ids, views(c, view));
            m.notifyAppWidgetViewDataChanged(ids, R.id.list);
        }
    }

    static RemoteViews views(Context c, String view) {
        SharedPreferences p = Store.prefs(c);
        boolean connected = !p.getString(Store.TOKEN, "").isEmpty();
        long time = p.getLong(Store.TIME, 0);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);

        int open = 0;
        try {
            open = Rows.openCount(new JSONArray(p.getString(Store.ROWS, "[]")), view);
        } catch (JSONException ignored) {}
        String title = TODOS.equals(view) ? "To-dos" : "Einkauf";
        v.setTextViewText(R.id.title, open > 0 ? title + " (" + open + ")" : title);

        String empty;
        if (!connected) empty = "auth".equals(p.getString(Store.ERROR, ""))
                ? "Anmeldung abgelaufen. Öffne die App: Einstellungen > Widget verbinden."
                : "Öffne die App: Einstellungen > Widget verbinden.";
        else if (time == 0) empty = "net".equals(p.getString(Store.ERROR, "")) ? "Keine Verbindung." : "Wird geladen …";
        else empty = TODOS.equals(view) ? "Nichts offen. Gut gemacht!" : "Die Liste ist leer.";
        v.setTextViewText(R.id.empty, empty);
        v.setEmptyView(R.id.list, R.id.empty);
        v.setTextViewText(R.id.time, connected && time > 0 ? stamp(time) : "");

        v.setRemoteAdapter(R.id.list, new Intent(c, RowsService.class).setData(Uri.parse("widget:" + view)));
        // Muss veränderbar sein, damit jede Zeile ihren Eintrag ergänzen kann. Der Empfänger steht fest.
        v.setPendingIntentTemplate(R.id.list, PendingIntent.getBroadcast(c, 1, new Intent(c, Widget.class).setAction(TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));
        PendingIntent app = PendingIntent.getActivity(c, TODOS.equals(view) ? 4 : 2,
                new Intent(Intent.ACTION_VIEW, Uri.parse(BASE + (connected ? view : "einstellungen")), c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.header, app);
        v.setOnClickPendingIntent(R.id.empty, app);
        v.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(c, 3,
                new Intent(c, Widget.class).setAction(REFRESH), PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    private static String stamp(long t) {
        return new SimpleDateFormat(DateUtils.isToday(t) ? "HH:mm" : "d.M. HH:mm", Locale.GERMAN).format(new Date(t));
    }
}
