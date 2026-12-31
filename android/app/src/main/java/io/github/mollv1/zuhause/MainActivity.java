package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;

import androidx.browser.customtabs.CustomTabsCallback;

import com.google.androidbrowserhelper.trusted.LauncherActivity;
import com.google.androidbrowserhelper.trusted.QualityEnforcer;

/** Öffnet die Web-App im Vollbild. Danach holt das Widget die Änderungen. */
public class MainActivity extends LauncherActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        RefreshJob.afterAppUse(this);
    }

    /** Sagt der Web-App, welche Version installiert ist, für den Hinweis auf Updates. */
    @Override
    protected Uri getLaunchingUrl() {
        return withVersion(this, super.getLaunchingUrl());
    }

    static Uri withVersion(Context c, Uri u) {
        try {
            int v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
            return Uri.parse(u.toString().replace("?app=android#", "?app=android&v=" + v + "#"));
        } catch (PackageManager.NameNotFoundException e) {
            return u;
        }
    }

    /** Sobald die App verlassen wird, lädt das Widget neu. */
    @Override
    protected CustomTabsCallback getCustomTabsCallback() {
        Context c = getApplicationContext();
        return new QualityEnforcer() {
            @Override
            public void onNavigationEvent(int event, Bundle extras) {
                super.onNavigationEvent(event, extras);
                if (event == TAB_HIDDEN) RefreshJob.afterLeaving(c);
            }
        };
    }
}
