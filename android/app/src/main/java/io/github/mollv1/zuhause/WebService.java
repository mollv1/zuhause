package io.github.mollv1.zuhause;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.RemoteException;

import androidx.browser.trusted.TrustedWebActivityCallbackRemote;

import com.google.androidbrowserhelper.trusted.DelegationService;
import com.google.androidbrowserhelper.trusted.ExtraCommandHandler;

/**
 * Verbindung von Chrome zur App: Nachrichten und Standort. Weil die App für das Widget selbst den Standort nutzen darf,
 * fragt Chrome für die Web-App nicht mehr selbst danach, sondern hier. Namen wie in locationdelegation von android-browser-helper.
 */
public class WebService extends DelegationService {
    public WebService() {
        registerExtraCommandHandler(new Locations());
    }

    static final class Locations implements ExtraCommandHandler, LocationListener {
        static final String CHECK = "checkAndroidLocationPermission", START = "startLocation", STOP = "stopLocation";
        private static final long PATIENCE = 5_000L, LIMIT = 12_000L; // die Web-App wartet insgesamt 24 Sekunden

        private final Handler h = new Handler(Looper.getMainLooper());
        private final Handler timer = new Handler(Looper.getMainLooper()); // eigener, damit stop() keinen wartenden Befehl löscht
        private LocationManager m;
        private TrustedWebActivityCallbackRemote to;
        private boolean found;
        private static Locations current; // wartet gerade auf einen Standort
        private static Location kept; // zuletzt in HereActivity gefunden

        /** Von HereActivity, null ohne brauchbaren Standort. */
        static void keep(Location l) {
            kept = l;
            if (l != null && current != null && current.to != null) current.giveKept();
        }

        private void giveKept() {
            Location l = new Location(kept);
            l.setTime(System.currentTimeMillis());
            found = true;
            give(l);
        }

        /** Android gibt den Standort nur einer App, die als sichtbar gilt. */
        static boolean blocked(Context c) {
            if (Build.VERSION.SDK_INT < 29) return false;
            AppOpsManager a = c.getSystemService(AppOpsManager.class);
            return a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_FINE_LOCATION, Process.myUid(), c.getPackageName()) != AppOpsManager.MODE_ALLOWED
                    && a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_COARSE_LOCATION, Process.myUid(), c.getPackageName()) != AppOpsManager.MODE_ALLOWED;
        }

        @Override
        public Bundle handleExtraCommand(Context c, String command, Bundle args, TrustedWebActivityCallbackRemote callback) {
            Bundle r = new Bundle();
            boolean known = STOP.equals(command) || callback != null && (CHECK.equals(command) || START.equals(command));
            r.putBoolean(EXTRA_COMMAND_SUCCESS, known);
            if (!known) return r;
            Context app = c.getApplicationContext();
            h.post(() -> {
                if (CHECK.equals(command)) check(app, callback);
                else if (START.equals(command)) start(app, callback);
                else stop();
            });
            return r;
        }

        static boolean allowed(Context c) {
            return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    || c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }

        private void check(Context c, TrustedWebActivityCallbackRemote callback) {
            if (allowed(c)) {
                answer(callback, true);
                return;
            }
            AskLocationActivity.done = ok -> answer(callback, ok);
            c.startActivity(new Intent(c, AskLocationActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }

        private void answer(TrustedWebActivityCallbackRemote callback, boolean ok) {
            Bundle b = new Bundle();
            b.putBoolean("locationPermissionResult", ok);
            send(callback, CHECK, b);
        }

        @SuppressLint("MissingPermission")
        private void start(Context c, TrustedWebActivityCallbackRemote callback) {
            stop();
            to = callback;
            current = this;
            m = c.getSystemService(LocationManager.class);
            int n = 0;
            for (String provider : m.getProviders(true)) {
                if (LocationManager.PASSIVE_PROVIDER.equals(provider)) continue;
                try {
                    m.requestLocationUpdates(provider, 1000, 0, this, Looper.getMainLooper());
                    n++;
                } catch (SecurityException | IllegalArgumentException e) {
                    // nur ungefährer Standort erlaubt oder Quelle nicht vorhanden
                }
            }
            if (n == 0) {
                error("Standort ist ausgeschaltet");
                return;
            }
            if (kept != null && Place.age(kept) < 30) giveKept();
            else if (blocked(c)) error("Kein Signal: Hintergrund"); // die Web-App öffnet darauf HereActivity
            timer.postDelayed(() -> {
                Location l = found ? null : Place.last(m);
                if (l == null) return;
                l.setTime(System.currentTimeMillis()); // das Alter steckt schon in der Genauigkeit
                found = true;
                give(l);
            }, PATIENCE);
            timer.postDelayed(() -> {
                if (!found) error(why(c));
            }, LIMIT);
        }

        private void error(String message) {
            Bundle b = new Bundle();
            b.putString("message", message); // Text wertet die Web-App aus
            send(to, "onNewLocationError", b); // so heisst es in Chrome, nicht wie in android-browser-helper
        }

        /** Hilft bei der Fehlersuche: welche Quellen es gibt, was erlaubt ist und ob die App als sichtbar gilt. */
        @SuppressLint("MissingPermission")
        private String why(Context c) {
            StringBuilder s = new StringBuilder("Kein Signal: ");
            for (String provider : m.getProviders(true)) {
                Location l = null;
                try {
                    l = m.getLastKnownLocation(provider);
                } catch (SecurityException | IllegalArgumentException e) {
                    // ohne Angabe
                }
                s.append(provider).append(' ').append(l == null ? "leer" : Place.age(l) + " s").append(", ");
            }
            ActivityManager.RunningAppProcessInfo i = new ActivityManager.RunningAppProcessInfo();
            ActivityManager.getMyMemoryState(i);
            boolean exact = c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
            return s.append(exact ? "genau" : allowed(c) ? "ungefähr" : "nicht erlaubt").append(", Stufe ").append(i.importance).append(blocked(c) ? ", gesperrt" : "").toString();
        }

        private void stop() {
            timer.removeCallbacksAndMessages(null);
            if (m != null) m.removeUpdates(this);
            if (found) HereActivity.close();
            to = null;
            found = false;
        }

        /** Jeden Standort sofort weitergeben, die Web-App wartet selbst auf den besten. */
        @Override
        public void onLocationChanged(Location l) {
            if (to == null || Math.abs(System.currentTimeMillis() - l.getTime()) > 60_000L) return;
            found = true;
            give(l);
        }

        private void give(Location l) {
            send(to, "onNewLocationAvailable", bundle(l));
        }

        static Bundle bundle(Location l) {
            Bundle b = new Bundle();
            b.putDouble("latitude", l.getLatitude());
            b.putDouble("longitude", l.getLongitude());
            b.putLong("timeStamp", l.getTime());
            if (l.hasAccuracy()) b.putDouble("accuracy", l.getAccuracy());
            return b;
        }

        private void send(TrustedWebActivityCallbackRemote callback, String name, Bundle b) {
            try {
                if (callback != null) callback.runExtraCallback(name, b);
            } catch (RemoteException e) {
                stop(); // Chrome ist weg
            }
        }

        // Vor Android 11 ohne Standardverhalten
        @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
        @Override public void onProviderEnabled(String provider) {}
        @Override public void onProviderDisabled(String provider) {}
    }
}
