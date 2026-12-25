package io.github.mollv1.zuhause;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.time.LocalDate;
import java.time.ZoneId;

/** Holt die Daten im Hintergrund: regelmässig, auf Wunsch und nach dem Benutzen der App. */
public class RefreshJob extends JobService {
    private static final int PERIODIC = 1, NOW = 2, SOON = 3, LATER = 4;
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
            refresh(getApplicationContext());
            jobFinished(params, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }

    /** Netzwerkzugriff, nicht im Haupt-Thread aufrufen. Bei Fehlern bleibt der letzte Stand sichtbar. */
    static void refresh(Context c) {
        SharedPreferences p = Store.prefs(c);
        String token = p.getString(Store.TOKEN, "");
        if (!token.isEmpty()) {
            SharedPreferences.Editor e = p.edit();
            try {
                Api.Session s = Api.login(token);
                String rows = Rows.build(Api.open(s, "shopping"), Api.open(s, "todos"), Api.all(s, "lists"),
                        s.uid, LocalDate.now(ZoneId.of("Europe/Zurich")).toString()).toString();
                e.putString(Store.TOKEN, s.refreshToken).putString(Store.UID, s.uid)
                        .putString(Store.ROWS, rows).putLong(Store.TIME, System.currentTimeMillis()).remove(Store.ERROR);
            } catch (Api.AuthException x) {
                e.remove(Store.TOKEN).remove(Store.ROWS).putString(Store.ERROR, "auth");
            } catch (Exception x) {
                e.putString(Store.ERROR, "net");
            }
            e.commit();
        }
        Widget.redraw(c);
    }
}
