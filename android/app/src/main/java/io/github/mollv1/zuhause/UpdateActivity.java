package io.github.mollv1.zuhause;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Lädt eine neue Version und öffnet den Installer von Android: zuhausewidget://update?v=37, gestartet von der Web-App.
 * Geladen wird nur von den Releases dieses Repositorys. Der Installer fragt selbst nach und nimmt nur Dateien mit derselben Unterschrift.
 */
public class UpdateActivity extends Activity {
    private static final String SOURCE = "https://github.com/mollv1/zuhause/releases/download/v1.";
    private ProgressBar bar;
    private TextView text;
    private Button main, leave;
    private int version;
    private Thread loading;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setFinishOnTouchOutside(false);
        version = number(getIntent().getData());
        if (version == 0) {
            finish();
            return;
        }
        int d = Math.round(20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(d, d / 2, d, d / 2);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        text = new TextView(this);
        text.setTextSize(16);
        text.setPadding(0, d / 2, 0, d / 2);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.END);
        leave = new Button(this, null, android.R.attr.borderlessButtonStyle);
        leave.setOnClickListener(v -> finish());
        main = new Button(this, null, android.R.attr.borderlessButtonStyle);
        row.addView(leave);
        row.addView(main);
        TextView title = new TextView(this);
        title.setText("Version 1." + version);
        title.setTextSize(20);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(0, d / 2, 0, d / 2);
        box.addView(title);
        box.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(text);
        box.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(box);
        load();
    }

    static int number(Uri u) {
        String v = u == null ? null : u.getQueryParameter("v");
        return v != null && v.matches("[1-9]\\d{0,5}") ? Integer.parseInt(v) : 0;
    }

    /** Eigener Ordner, nur diesen gibt der FileProvider frei (update_paths.xml). */
    private File file(String name) {
        File dir = new File(getCacheDir(), "update");
        dir.mkdirs();
        return new File(dir, name);
    }

    private File apk() {
        return file("Zuhause.apk");
    }

    private void show(String t, String button, View.OnClickListener action, String other) {
        text.setText(t);
        main.setVisibility(button == null ? View.GONE : View.VISIBLE);
        main.setText(button);
        main.setOnClickListener(action);
        leave.setText(other);
    }

    private void load() {
        bar.setVisibility(View.VISIBLE);
        bar.setProgress(0);
        show("Wird geladen …", null, null, "Abbrechen");
        loading = new Thread(() -> {
            boolean ok = false;
            File part = file("part");
            try {
                if (!isUpdate(apk())) {
                    fetch(part);
                    ok = isUpdate(part) && (!apk().exists() || apk().delete()) && part.renameTo(apk());
                } else ok = true;
            } catch (IOException e) {
                // Meldung unten
            } finally {
                part.delete();
            }
            boolean good = ok;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                bar.setVisibility(View.GONE);
                if (good) install();
                else show("Das hat nicht geklappt. Prüfe die Verbindung und versuche es nochmals.", "Nochmals", v -> load(), "Schliessen");
            });
        });
        loading.start();
    }

    private void fetch(File target) throws IOException {
        HttpURLConnection c = null;
        try {
            for (String name : new String[]{"Zuhause-1." + version + ".apk", "Zuhause.apk"}) { // bis 1.36 ohne Version im Namen
                c = (HttpURLConnection) new URL(SOURCE + version + "/" + name).openConnection();
                c.setConnectTimeout(15_000);
                c.setReadTimeout(30_000);
                if (c.getResponseCode() == 200) break;
                c.disconnect();
            }
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            long total = c.getContentLength(), done = 0;
            try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(target)) {
                byte[] b = new byte[32_768];
                for (int n; (n = in.read(b)) > 0; ) {
                    if (Thread.interrupted()) throw new IOException("Abgebrochen");
                    out.write(b, 0, n);
                    done += n;
                    int p = total > 0 ? (int) (done * 100 / total) : 0;
                    runOnUiThread(() -> bar.setProgress(p));
                }
            }
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** Diese App in genau der verlangten, neueren Version. */
    private boolean isUpdate(File f) {
        PackageManager pm = getPackageManager();
        PackageInfo i = f.exists() ? pm.getPackageArchiveInfo(f.getPath(), 0) : null;
        try {
            return i != null && getPackageName().equals(i.packageName) && i.versionCode == version
                    && i.versionCode > pm.getPackageInfo(getPackageName(), 0).versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Fehlt die Erlaubnis für unbekannte Apps, fragt der Installer selbst danach. */
    private void install() {
        show("Die neue Version ist geladen. Bestätige die Installation. Fragt Android nach der Erlaubnis für unbekannte Apps, erlaube sie für Mollet.",
                "Installieren", v -> install(), "Später");
        Uri u = FileProvider.getUriForFile(this, getPackageName() + ".update", apk());
        try {
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch (ActivityNotFoundException | SecurityException e) {
            show("Der Installer lässt sich nicht öffnen.", "Nochmals", v -> install(), "Schliessen");
        }
    }

    @Override
    protected void onDestroy() {
        if (loading != null) loading.interrupt();
        super.onDestroy();
    }
}
