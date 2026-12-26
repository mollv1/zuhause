package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;

/** Einträge für Android 11 und älter. Neuere Versionen bekommen sie direkt, siehe Widget.views. */
public class RowsService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        String[] key = intent.getData().getSchemeSpecificPart().split("/");
        return new Factory(getApplicationContext(), key[0], Integer.parseInt(key[1]));
    }

    static RemoteViews row(Context c, String view, JSONObject r) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.row_item);
        v.setTextViewText(R.id.text, r.optString("t"));
        v.setTextViewText(R.id.side, r.optString("s"));
        v.setTextColor(R.id.side, c.getColor(r.optBoolean("w") ? R.color.warn : R.color.mut));
        String id = r.optString("id");
        v.setOnClickFillInIntent(R.id.row, new Intent().putExtra("v", view).putExtra("id", id));
        boolean due = r.optBoolean("b"), open = due && Shift.isOpen(c, id);
        v.setViewVisibility(R.id.shift, due ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.options, open ? View.VISIBLE : View.GONE);
        if (due) v.setOnClickFillInIntent(R.id.shift, shift(view, id, Shift.OPEN));
        if (open) {
            Iterator<String> o = Shift.options(Toggle.today()).keySet().iterator();
            for (int button : new int[]{R.id.option1, R.id.option2, R.id.option3}) {
                v.setViewVisibility(button, o.hasNext() ? View.VISIBLE : View.GONE);
                if (!o.hasNext()) continue;
                String label = o.next();
                v.setTextViewText(button, label);
                v.setOnClickFillInIntent(button, shift(view, id, label));
            }
        }
        return v;
    }

    private static Intent shift(String view, String id, String choice) {
        return new Intent().putExtra("v", view).putExtra("id", id).putExtra(Shift.EXTRA, choice);
    }

    static final class Factory implements RemoteViewsFactory {
        private final Context c;
        private final String view;
        private final int widgetId;
        private JSONArray rows = new JSONArray();

        Factory(Context c, String view, int widgetId) { this.c = c; this.view = view; this.widgetId = widgetId; }

        @Override public void onCreate() {}
        @Override public void onDestroy() {}

        @Override
        public void onDataSetChanged() {
            JSONArray all = Store.rows(c);
            rows = Rows.items(all, view, Rows.selected(all, view, Store.prefs(c).getString(Store.tab(widgetId), "")));
        }

        @Override public int getCount() { return rows.length(); }

        @Override
        public RemoteViews getViewAt(int n) {
            JSONObject r = rows.optJSONObject(n);
            if (r == null) return null;
            return row(c, view, r);
        }

        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 1; }
        @Override public long getItemId(int n) { return n; }
        @Override public boolean hasStableIds() { return false; }
    }
}
