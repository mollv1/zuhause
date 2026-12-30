package io.github.mollv1.zuhause;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

/** «Jetzt einkaufen» im Widget. Kurz sichtbar, weil Android den Standort nur einer geöffneten App gibt. Antippen bricht ab. */
public class StartActivity extends Activity {
    private Place place;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        float d = getResources().getDisplayMetrics().density;
        TextView t = new TextView(this);
        t.setText(R.string.searching);
        t.setTextSize(17);
        t.setTextColor(0xffffffff);
        t.setBackgroundResource(R.drawable.tab_on);
        t.setPadding(Math.round(24 * d), Math.round(16 * d), Math.round(24 * d), Math.round(16 * d));
        FrameLayout f = new FrameLayout(this);
        f.addView(t, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        f.setOnClickListener(v -> finish());
        setContentView(f);

        if (allowed()) locate();
        else if (state == null) requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
    }

    private boolean allowed() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (allowed()) locate();
        else inApp("Ohne genauen Standort: Laden in der App wählen");
    }

    private void locate() {
        if (place == null) place = Place.find(this, this::start);
    }

    private void start(Location l) {
        if (l == null) {
            inApp("Kein Standort gefunden");
            return;
        }
        String list = Rows.selected(Store.rows(this), Widget.SHOP, Store.prefs(this).getString(Store.tab(getIntent().getIntExtra("w", 0)), ""));
        new Thread(() -> {
            String name = null, problem = "Kein Laden erkannt";
            try {
                if (!isFinishing()) name = Shopping.start(getApplicationContext(), l.getLatitude(), l.getLongitude(), l.getAccuracy(), list);
            } catch (Exception e) {
                problem = "Keine Verbindung";
            }
            if (name != null) RefreshJob.refresh(getApplicationContext());
            String n = name, p = problem;
            runOnUiThread(() -> {
                if (n == null) {
                    inApp(p);
                    return;
                }
                Toast.makeText(getApplicationContext(), "Einkauf bei " + n, Toast.LENGTH_SHORT).show();
                finish();
            });
        }).start();
    }

    /** Den Laden von Hand wählen geht nur in der App. */
    private void inApp(String why) {
        if (isFinishing() || isDestroyed()) return;
        Toast.makeText(getApplicationContext(), why, Toast.LENGTH_LONG).show();
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Widget.BASE + "wo"), this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }

    @Override
    protected void onDestroy() {
        if (place != null) place.cancel();
        super.onDestroy();
    }
}
