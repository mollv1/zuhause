package io.github.mollv1.zuhause;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

/**
 * Durchsichtig: zuhausewidget://here. Die Web-App läuft in Chrome, darum gilt diese App als Hintergrund und bekommt von Android
 * keinen Standort. Solange dieses Fenster offen ist, schon. Schliesst sich von selbst, Antippen schliesst sofort.
 */
public class HereActivity extends Activity {
    private static HereActivity open;
    private Place place;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        open = this;
        View v = new View(this);
        v.setOnClickListener(x -> finish());
        setContentView(v);
        if (!WebService.Locations.allowed(this)) {
            finish();
            return;
        }
        place = Place.find(this, l -> {
            WebService.Locations.keep(l);
            finish();
        });
    }

    static void close() {
        if (open != null) open.finish();
    }

    @Override
    protected void onDestroy() {
        if (place != null) place.cancel();
        if (open == this) open = null;
        super.onDestroy();
    }
}
