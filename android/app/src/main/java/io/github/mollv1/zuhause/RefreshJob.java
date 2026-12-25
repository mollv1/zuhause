package io.github.mollv1.zuhause;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/** Holt die Daten im Hintergrund: regelmässig, auf Wunsch und nach dem Benutzen der App. */
public class RefreshJob extends JobService {
    private static final int PERIODIC = 1, NOW = 2, SOON = 3, LATER = 4, FLUSH = 5;
    private static final long MIN = 60_000L;

    static void schedulePeriodic(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js.getPendingJob(PERIODIC) == null) js.schedule(job(c, PERIODIC).setPeriodic(15 * MIN).build());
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
                synchronized (Store.LOCK) {
                    // Was während des Ladens getippt wurde, bleibt sichtbar abgehakt
                    Toggle.reapply(rows, new JSONArray(p.getString(Store.OPS, "[]")));
                    p.edit().putString(Store.ROWS, rows.toString()).commit();
                }
                e.putString(Store.TOKEN, s.refreshToken).putString(Store.UID, s.uid)
                       .putLong(Store.TIME, System.currentTimeMillis()).remove(Store.ERROR);
            } catch (Api.AuthException x) {
                e.remove(Store.TOKEN).remove(Store.ROWS).putString(Store.ERROR, "auth");
            } catch (Exception x) {
                ok = false;
                e.putString(Store.ERROR, "net");
            }
            e.commit();
        }
        Widget.redraw(c);
        return ok;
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
