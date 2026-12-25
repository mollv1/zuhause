package io.github.mollv1.zuhause;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Nach einem Update der App: Widgets neu zeichnen, Daten laden und Wecker neu stellen. */
public class UpdatedReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()) && Widget.exists(c)) Widget.start(c);
    }
}
