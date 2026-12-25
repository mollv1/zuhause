package io.github.mollv1.zuhause;

import android.os.Bundle;

import com.google.androidbrowserhelper.trusted.LauncherActivity;

/** Öffnet die Web-App im Vollbild. Danach holt das Widget die Änderungen. */
public class MainActivity extends LauncherActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        RefreshJob.afterAppUse(this);
    }
}
