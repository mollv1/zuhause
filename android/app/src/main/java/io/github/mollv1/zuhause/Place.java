package io.github.mollv1.zuhause;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.function.Consumer;

/** Der aktuelle Standort: sobald er genau genug ist, sonst der beste nach zwölf Sekunden. */
final class Place implements LocationListener {
    private static final float GOOD = 30, USABLE = 150; // Meter
    private static final long LIMIT = 12_000L;

    private final LocationManager m;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Consumer<Location> done;
    private Location best;
    private boolean over;

    private Place(Context c, Consumer<Location> done) {
        m = c.getSystemService(LocationManager.class);
        this.done = done;
    }

    /** Im Haupt-Thread aufrufen, mit Berechtigung. Antwortet genau einmal, mit null ohne brauchbaren Standort. */
    @SuppressLint("MissingPermission")
    static Place find(Context c, Consumer<Location> done) {
        Place p = new Place(c, done);
        int n = 0;
        for (String provider : p.m.getProviders(true)) {
            if (LocationManager.PASSIVE_PROVIDER.equals(provider)) continue;
            try {
                p.m.requestLocationUpdates(provider, 0, 0, p, Looper.getMainLooper());
                n++;
            } catch (SecurityException | IllegalArgumentException e) {
                // nur ungefährer Standort erlaubt oder Quelle nicht vorhanden
            }
        }
        p.h.postDelayed(p::finish, n == 0 ? 0 : LIMIT);
        return p;
    }

    void cancel() {
        over = true;
        h.removeCallbacksAndMessages(null);
        m.removeUpdates(this);
    }

    private void finish() {
        if (over) return;
        cancel();
        if (best == null) best = last(m);
        done.accept(best != null && best.getAccuracy() <= USABLE ? best : null);
    }

    /** Der neuste bekannte Standort, höchstens zwei Minuten alt. Pro Sekunde Alter gilt er einen Meter ungenauer. */
    @SuppressLint("MissingPermission")
    static Location last(LocationManager m) {
        Location best = null;
        for (String provider : m.getProviders(true)) {
            try {
                Location l = m.getLastKnownLocation(provider);
                if (l == null || !l.hasAccuracy() || age(l) > 120) continue;
                l = new Location(l);
                l.setAccuracy(l.getAccuracy() + age(l));
                if (best == null || l.getAccuracy() < best.getAccuracy()) best = l;
            } catch (SecurityException | IllegalArgumentException e) {
                // nur ungefährer Standort erlaubt oder Quelle nicht vorhanden
            }
        }
        return best;
    }

    static long age(Location l) {
        return Math.max(0, (SystemClock.elapsedRealtimeNanos() - l.getElapsedRealtimeNanos()) / 1_000_000_000L);
    }

    @Override
    public void onLocationChanged(Location l) {
        if (over || Math.abs(System.currentTimeMillis() - l.getTime()) > 60_000L) return;
        if (best == null || l.getAccuracy() <= best.getAccuracy()) best = l;
        if (best.getAccuracy() <= GOOD) finish();
    }

    // Vor Android 11 ohne Standardverhalten
    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}
}
