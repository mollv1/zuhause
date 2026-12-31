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
        if (quiet()) HereActivity.still(this);
        super.onCreate(state);
        RefreshJob.afterAppUse(this);
    }

    /** Nur die Antwort von HereActivity: Die Web-App ist schon offen und soll sich nicht bewegen. */
    private boolean quiet() {
        Uri u = getIntent().getData();
        return u != null && u.getFragment() != null && u.getFragment().startsWith("ort=");
    }

    @Override
    public void finish() {
        super.finish();
        if (quiet()) HereActivity.still(this);
    }

    /** Sagt der Web-App, welche Version installiert ist, für den Hinweis auf Updates. */
    @Override
    protected Uri getLaunchingUrl() {
        return withVersion(this, super.getLaunchingUrl());
    }

    static Uri withVersion(Context c, Uri u) {
        try {
            int v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
            // Auch Links ohne ?app=android, etwa aus Nachrichten oder Rezepten
            boolean ours = u.getQuery() == null || "app=android".equals(u.getQuery());
            return ours ? u.buildUpon().encodedQuery("app=android&v=" + v).build() : u;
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
