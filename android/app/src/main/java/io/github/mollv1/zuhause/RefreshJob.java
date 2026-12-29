package io.github.mollv1.zuhause;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

/** Holt die Daten im Hintergrund: regelmässig, auf Wunsch und nach dem Benutzen der App. */
public class RefreshJob extends JobService {
    private static final int PERIODIC = 1, NOW = 2, SOON = 3, LATER = 4, FLUSH = 5, LEFT = 6, TICK = 7;
    private static final long MIN = 60_000L, EVERY = 3 * MIN;

    /**
     * Zwei Wege: Der Wecker lädt alle paar Minuten, solange das Handy benutzt wird. Er weckt es nicht auf,
     * sondern holt Verpasstes beim Einschalten sofort nach. Der Job ist die Reserve.
     */
    static void schedulePeriodic(Context c) {
        c.getSystemService(AlarmManager.class).setInexactRepeating(AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + EVERY, EVERY, alarm(c));
        JobScheduler js = c.getSystemService(JobScheduler.class);
        Overview.arm(c);
        if (js.getPendingJob(PERIODIC) == null) js.schedule(job(c, PERIODIC).setPeriodic(15 * MIN).build());
    }

    private static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c, 7, new Intent(c, Widget.class).setAction(Widget.TICK), PendingIntent.FLAG_IMMUTABLE);
    }

    static void tick(Context c) {
        // Kurz nach dem Abhaken nicht laden, sonst verschwindet «Rückgängig» zu früh. Der Job SOON holt es nach.
        JSONArray rows = Store.rows(c);
        long young = System.currentTimeMillis() - 50_000L;
        for (String v : new String[]{Widget.SHOP, Widget.TODOS}) {
            JSONObject last = Rows.lastDone(rows, v);
            if (last != null && last.optLong("a") > young) return;
        }
        c.getSystemService(JobScheduler.class).schedule(job(c, TICK).build());
    }

    static void afterLeaving(Context c) {
        if (Widget.exists(c)) c.getSystemService(JobScheduler.class).schedule(job(c, LEFT).setMinimumLatency(2_000L).build());
    }

    static void now(Context c) {
        JobInfo.Builder b = job(c, NOW);
        if (Build.VERSION.SDK_INT >= 31) b.setExpedited(true);
        c.getSystemService(JobScheduler.class).schedule(b.build());
    }

    /** Nach dem Abhaken: sofort speichern (ohne Internet, sobald es wieder da ist), etwas später neu laden. */
    static void afterToggle(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        JobInfo.Builder b = job(c, FLUSH);
        if (Build.VERSION.SDK_INT >= 31) b.setExpedited(true);
        js.schedule(b.build());
        js.schedule(job(c, SOON).setMinimumLatency(MIN).build());
    }

    static void afterAppUse(Context c) {
        if (!Widget.exists(c)) return;
        JobScheduler js = c.getSystemService(JobScheduler.class);
        js.schedule(job(c, SOON).setMinimumLatency(MIN).setOverrideDeadline(2 * MIN).build());
        js.schedule(job(c, LATER).setMinimumLatency(5 * MIN).setOverrideDeadline(8 * MIN).build());
    }

    static void cancelAll(Context c) {
        c.getSystemService(AlarmManager.class).cancel(alarm(c));
        Overview.disarm(c);
        c.getSystemService(JobScheduler.class).cancelAll();
    }

    private static JobInfo.Builder job(Context c, int id) {
        return new JobInfo.Builder(id, new ComponentName(c, RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            Context c = getApplicationContext();
            boolean ok = params.getJobId() == FLUSH ? flush(c) : refresh(c);
            // Nicht gespeicherte Haken erneut versuchen, das regelmässige Laden kommt von selbst wieder.
            jobFinished(params, !ok && params.getJobId() == FLUSH);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return params.getJobId() == FLUSH; // etwa bei Verbindungsabbruch später erneut
    }

    /** Netzwerkzugriff, nicht im Haupt-Thread aufrufen. Bei Fehlern bleibt der letzte Stand sichtbar. */
    static synchronized boolean refresh(Context c) {
        boolean ok = flush(c);
        SharedPreferences p = Store.prefs(c);
        String token = p.getString(Store.TOKEN, "");
        if (ok && !token.isEmpty()) {
            SharedPreferences.Editor e = p.edit();
            try {
                Api.Session s = Api.login(token);
                JSONArray rows = Rows.build(Api.open(s, "shopping"), Api.open(s, "todos"), Api.all(s, "lists"),
                        s.uid, Toggle.today());
                JSONObject trip = Shopping.current(s);
                if (changed(p, token)) return ok;
                synchronized (Store.LOCK) {
                    // Was während des Ladens getippt wurde, bleibt sichtbar abgehakt
                    JSONArray ops = new JSONArray(p.getString(Store.OPS, "[]"));
                    Toggle.reapply(rows, ops);
                    for (int i = 0; i < ops.length(); i++) if (ops.getJSONObject(i).has("end")) trip = null;
                    p.edit().putString(Store.TRIP, trip == null ? "" : trip.toString()).putString(Store.ROWS, rows.toString()).commit();
                }
                e.putString(Store.TOKEN, s.refreshToken).putString(Store.UID, s.uid)
                       .putLong(Store.TIME, System.currentTimeMillis()).remove(Store.ERROR);
                try {
                    Overview.check(c, s);
                } catch (Exception x) {
                    // beim nächsten Laden erneut, das Widget selbst ist aktuell
                }
            } catch (Api.AuthException x) {
                e.remove(Store.TOKEN).remove(Store.ROWS).remove(Store.TRIP).putString(Store.ERROR, "auth");
            } catch (Exception x) {
                ok = false;
                e.putString(Store.ERROR, "net");
            }
            if (changed(p, token)) return ok;
            e.commit();
        }
        Widget.redraw(c);
        return ok;
    }

    /** Wurde das Widget während des Ladens neu verbunden oder getrennt? Dann gilt das Ergebnis der alten Anmeldung nicht mehr. */
    private static boolean changed(SharedPreferences p, String token) {
        return !token.equals(p.getString(Store.TOKEN, ""));
    }

    /** Überträgt die Haken der Reihe nach. Falsch, wenn noch welche warten. */
    static synchronized boolean flush(Context c) {
        SharedPreferences p = Store.prefs(c);
        String token = p.getString(Store.TOKEN, "");
        if (token.isEmpty()) return true;
        try {
            while (true) {
                JSONObject op;
                synchronized (Store.LOCK) {
                    op = new JSONArray(p.getString(Store.OPS, "[]")).optJSONObject(0);
                }
                if (op == null) return true;
                Toggle.send(Api.login(token), op);
                synchronized (Store.LOCK) {
                    JSONArray ops = new JSONArray(p.getString(Store.OPS, "[]"));
                    ops.remove(0);
                    p.edit().putString(Store.OPS, ops.toString()).commit();
                }
            }
        } catch (Api.AuthException x) {
            return true; // refresh() meldet die abgelaufene Anmeldung
        } catch (Exception x) {
            return false;
        }
    }
}
