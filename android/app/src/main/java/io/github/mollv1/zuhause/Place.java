package io.github.mollv1.zuhause;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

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
        done.accept(best != null && best.getAccuracy() <= USABLE ? best : null);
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
