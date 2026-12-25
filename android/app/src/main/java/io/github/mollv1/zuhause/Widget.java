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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Widget extends AppWidgetProvider {
    static final String REFRESH = "io.github.mollv1.zuhause.REFRESH";
    static final String BASE = "https://mollv1.github.io/zuhause/?app=android#";

    static boolean exists(Context c) {
        return ids(c).length > 0;
    }

    private static int[] ids(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, Widget.class));
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        redraw(c);
        RefreshJob.schedulePeriodic(c);
        RefreshJob.now(c);
    }

    @Override
    public void onDisabled(Context c) {
        RefreshJob.cancelAll(c);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        if (REFRESH.equals(i.getAction())) {
            RefreshJob.schedulePeriodic(c);
            RefreshJob.now(c);
        } else super.onReceive(c, i);
    }

    static void redraw(Context c) {
        int[] ids = ids(c);
        if (ids.length == 0) return;
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        m.updateAppWidget(ids, views(c));
        m.notifyAppWidgetViewDataChanged(ids, R.id.list);
    }

    static RemoteViews views(Context c) {
        SharedPreferences p = Store.prefs(c);
        boolean connected = !p.getString(Store.TOKEN, "").isEmpty();
        long time = p.getLong(Store.TIME, 0);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);

        String empty;
        if (!connected) empty = "auth".equals(p.getString(Store.ERROR, ""))
                ? "Anmeldung abgelaufen. Öffne die App: Einstellungen > Widget verbinden."
                : "Öffne die App: Einstellungen > Widget verbinden.";
        else if (time == 0) empty = "net".equals(p.getString(Store.ERROR, "")) ? "Keine Verbindung." : "Wird geladen …";
        else empty = "Nichts offen. Gut gemacht!";
        v.setTextViewText(R.id.empty, empty);
        v.setEmptyView(R.id.list, R.id.empty);
        v.setTextViewText(R.id.time, connected && time > 0 ? stamp(time) : "");

        v.setRemoteAdapter(R.id.list, new Intent(c, RowsService.class));
        // Muss veränderbar sein, damit jede Zeile ihr Ziel ergänzen kann. Das Ziel-Programm steht fest.
        v.setPendingIntentTemplate(R.id.list, PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class).setAction(Intent.ACTION_VIEW),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));
        PendingIntent app = PendingIntent.getActivity(c, 2,
                new Intent(Intent.ACTION_VIEW, Uri.parse(BASE + (connected ? "einkauf" : "einstellungen")), c, MainActivity.class),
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
