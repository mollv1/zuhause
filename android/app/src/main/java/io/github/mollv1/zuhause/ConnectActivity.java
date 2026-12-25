package io.github.mollv1.zuhause;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Nimmt die Anmeldung aus der Web-App entgegen: zuhausewidget://connect?t=TOKEN */
public class ConnectActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int d = Math.round(24 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(d, d, d, d);
        TextView text = new TextView(this);
        text.setTextSize(18);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, 0, 0, d);
        text.setText("Widget wird verbunden …");
        Button button = new Button(this);
        button.setText("Schliessen");
        button.setOnClickListener(v -> finish());
        box.addView(text);
        box.addView(button);
        setContentView(box);

        Uri u = getIntent().getData();
        String token = u == null ? null : u.getQueryParameter("t");
        if (token == null || token.isEmpty()) {
            text.setText("Bitte in der App unter Einstellungen auf «Widget verbinden» tippen.");
            return;
        }
        new Thread(() -> {
            String msg;
            boolean ok = false;
            try {
                Api.Session s = Api.login(token);
                Store.prefs(this).edit().clear().putString(Store.TOKEN, s.refreshToken).putString(Store.UID, s.uid).commit();
                RefreshJob.refresh(getApplicationContext());
                ok = true;
                msg = "Verbunden als " + s.email + ".";
            } catch (Exception e) {
                msg = "Das hat nicht geklappt (" + e.getMessage() + "). Prüfe das Internet und versuche es nochmals.";
            }
            String m = msg;
            boolean good = ok;
            runOnUiThread(() -> {
                text.setText(m);
                AppWidgetManager am = getSystemService(AppWidgetManager.class);
                if (good && am.isRequestPinAppWidgetSupported()) {
                    pin(box, am, "Widget «Einkauf» hinzufügen", Widget.class);
                    pin(box, am, "Widget «To-dos» hinzufügen", TodoWidget.class);
                }
            });
        }).start();
    }

    private void pin(LinearLayout box, AppWidgetManager am, String label, Class<?> widget) {
        ComponentName n = new ComponentName(this, widget);
        if (am.getAppWidgetIds(n).length > 0) return;
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> am.requestPinAppWidget(n, null, null));
        box.addView(b, box.getChildCount() - 1);
    }
}
