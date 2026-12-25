package io.github.mollv1.zuhause;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Widget für die Einkaufslisten. TodoWidget zeigt dasselbe für die To-dos. */
public class Widget extends AppWidgetProvider {
    static final String REFRESH = "io.github.mollv1.zuhause.REFRESH";
    static final String TOGGLE = "io.github.mollv1.zuhause.TOGGLE";
    static final String TICK = "io.github.mollv1.zuhause.TICK";
    static final String SELECT = "io.github.mollv1.zuhause.SELECT";
    private static final int TABS_PER_ROW = 3;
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
        start(c);
    }

    static void start(Context c) {
        redraw(c);
        RefreshJob.schedulePeriodic(c);
        RefreshJob.now(c);
    }

    @Override
    public void onDeleted(Context c, int[] ids) {
        SharedPreferences.Editor e = Store.prefs(c).edit();
        for (int id : ids) e.remove(Store.tab(id));
        e.apply();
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
        } else if (TICK.equals(i.getAction())) {
            RefreshJob.tick(c);
        } else if (SELECT.equals(i.getAction())) {
            Store.prefs(c).edit().putString(Store.tab(i.getIntExtra("w", 0)), i.getStringExtra("l")).commit();
            redraw(c);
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
            for (int id : ids) m.updateAppWidget(id, views(c, view, id));
            m.notifyAppWidgetViewDataChanged(ids, R.id.list);
        }
    }

    static RemoteViews views(Context c, String view, int widgetId) {
        SharedPreferences p = Store.prefs(c);
        boolean connected = !p.getString(Store.TOKEN, "").isEmpty();
        long time = p.getLong(Store.TIME, 0);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);

        JSONArray rows = Store.rows(c);
        String list = Rows.selected(rows, view, p.getString(Store.tab(widgetId), ""));
        List<JSONObject> tabs = Rows.tabs(rows, view);
        int open = Rows.items(rows, view, list).length();
        String title = TODOS.equals(view) ? "To-dos" : "Einkauf";
        // Mit Tabs steht die Anzahl bei jeder Liste, sonst im Titel
        v.setTextViewText(R.id.title, open > 0 && tabs.size() < 2 ? title + " (" + open + ")" : title);
        v.removeAllViews(R.id.tabs);
        v.setViewVisibility(R.id.tabs, tabs.size() < 2 ? View.GONE : View.VISIBLE);
        for (int i = 0; tabs.size() > 1 && i < tabs.size(); i += TABS_PER_ROW) {
            RemoteViews line = new RemoteViews(c.getPackageName(), R.layout.tab_row);
            for (JSONObject t : tabs.subList(i, Math.min(i + TABS_PER_ROW, tabs.size())))
                line.addView(R.id.tab_row, tab(c, rows, view, widgetId, t, t.optString("l").equals(list)));
            v.addView(R.id.tabs, line);
        }

        String empty;
        if (!connected) empty = "auth".equals(p.getString(Store.ERROR, ""))
                ? "Anmeldung abgelaufen. Öffne die App: Einstellungen > Widget verbinden."
                : "Öffne die App: Einstellungen > Widget verbinden.";
        else if (time == 0) empty = "net".equals(p.getString(Store.ERROR, "")) ? "Keine Verbindung." : "Wird geladen …";
        else empty = TODOS.equals(view) ? "Nichts offen. Gut gemacht!" : "Die Liste ist leer.";
        v.setTextViewText(R.id.empty, empty);
        v.setEmptyView(R.id.list, R.id.empty);
        v.setTextViewText(R.id.time, connected && time > 0
                ? ("net".equals(p.getString(Store.ERROR, "")) ? "offline, " : "") + stamp(time) : "");
        // Nach dem Abhaken steht hier bis zum nächsten Laden «Rückgängig» statt der Uhrzeit
        JSONObject last = Rows.lastDone(rows, view);
        v.setViewVisibility(R.id.undo, last == null ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.time, last == null ? View.VISIBLE : View.GONE);
        if (last != null) v.setOnClickPendingIntent(R.id.undo, PendingIntent.getBroadcast(c, 6,
                new Intent(TOGGLE, Uri.fromParts("undo", view, null), c, Widget.class).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                        .putExtra("v", view).putExtra("id", last.optString("id")),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        v.setRemoteAdapter(R.id.list, new Intent(c, RowsService.class).setData(Uri.parse("widget:" + view + "/" + widgetId)));
        // Muss veränderbar sein, damit jede Zeile ihren Eintrag ergänzen kann. Der Empfänger steht fest.
        v.setPendingIntentTemplate(R.id.list, PendingIntent.getBroadcast(c, 1, new Intent(c, Widget.class).setAction(TOGGLE).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));
        PendingIntent app = PendingIntent.getActivity(c, TODOS.equals(view) ? 4 : 2,
                new Intent(Intent.ACTION_VIEW, Uri.parse(BASE + (connected ? view : "einstellungen")), c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.header, app);
        v.setOnClickPendingIntent(R.id.empty, app);
        v.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(c, 3,
                new Intent(c, Widget.class).setAction(REFRESH).addFlags(Intent.FLAG_RECEIVER_FOREGROUND), PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    private static RemoteViews tab(Context c, JSONArray rows, String view, int widgetId, JSONObject t, boolean on) {
        String list = t.optString("l");
        int n = Rows.items(rows, view, list).length();
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tab);
        v.setTextViewText(R.id.tab_text, n > 0 ? t.optString("t") + " (" + n + ")" : t.optString("t"));
        v.setInt(R.id.tab_text, "setBackgroundResource", on ? R.drawable.tab_on : R.drawable.tab_off);
        v.setTextColor(R.id.tab_text, on ? Color.WHITE : c.getColor(R.color.ink));
        // Die Adresse macht jeden Tab eindeutig, sonst teilen sich alle denselben PendingIntent
        v.setOnClickPendingIntent(R.id.tab, PendingIntent.getBroadcast(c, 5,
                new Intent(SELECT, Uri.fromParts("tab", widgetId + "/" + list, null), c, Widget.class).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                        .putExtra("w", widgetId).putExtra("l", list),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    private static String stamp(long t) {
        return new SimpleDateFormat(DateUtils.isToday(t) ? "HH:mm" : "d.M. HH:mm", Locale.GERMAN).format(new Date(t));
    }
}
