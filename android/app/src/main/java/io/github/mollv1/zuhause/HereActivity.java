package io.github.mollv1.zuhause;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import java.util.Locale;

/**
 * Durchsichtig: holt den Standort für die Web-App. Diese läuft in Chrome, darum gilt die App sonst als Hintergrund und bekommt keinen.
 * zuhausewidget://here?back=1 öffnet die Web-App danach mit #ort=Breite,Länge,Genauigkeit oder #ort=Grund (Vertrag mit posHash in index.html).
 * Ohne back geht der Standort über WebService an Chrome. Antippen bricht ab.
 */
public class HereActivity extends Activity {
    private static HereActivity open;
    private Place place;
    private boolean back;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        open = this;
        Uri u = getIntent().getData();
        back = u != null && "1".equals(u.getQueryParameter("back"));
        View v = new View(this);
        v.setOnClickListener(x -> finish());
        setContentView(v);
        if (WebService.Locations.allowed(this)) locate();
        else if (!back) finish();
        else if (state == null) requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (results.length == 0) return; // Abfrage unterbrochen
        if (WebService.Locations.allowed(this)) locate();
        else answer("verboten");
    }

    private void locate() {
        if (place != null) return;
        boolean off = true;
        for (String p : getSystemService(LocationManager.class).getProviders(true)) off &= LocationManager.PASSIVE_PROVIDER.equals(p);
        if (off && back) {
            answer("aus");
            return;
        }
        place = Place.find(this, l -> {
            WebService.Locations.keep(l);
            if (back) answer(l == null ? "nichts" : text(l));
            else finish();
        });
    }

    static String text(Location l) {
        return String.format(Locale.ROOT, "%.6f,%.6f,%.0f", l.getLatitude(), l.getLongitude(), l.getAccuracy());
    }

    private void answer(String s) {
        if (isFinishing() || isDestroyed()) return;
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Widget.BASE + "ort=" + s), this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }

    static void close() {
        if (open != null && !open.back) open.finish();
    }

    @Override
    protected void onDestroy() {
        if (place != null) place.cancel();
        if (open == this) open = null;
        super.onDestroy();
    }
}
