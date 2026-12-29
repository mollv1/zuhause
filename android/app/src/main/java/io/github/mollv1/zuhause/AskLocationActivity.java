package io.github.mollv1.zuhause;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;

import java.util.function.Consumer;

/** Durchsichtig: fragt für die Web-App, ob die App den Standort nutzen darf. */
public class AskLocationActivity extends Activity {
    /** Bekommt die Antwort. Dienst und Activity laufen im selben Prozess. */
    static Consumer<Boolean> done;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state == null) requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        finish();
    }

    @Override
    protected void onDestroy() {
        Consumer<Boolean> d = done;
        if (isFinishing() && d != null) {
            done = null;
            d.accept(WebService.Locations.allowed(this));
        }
        super.onDestroy();
    }
}
