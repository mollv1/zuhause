package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.Intent;
import android.text.SpannableString;
import android.text.style.StrikethroughSpan;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONArray;
import org.json.JSONObject;

public class RowsService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        String[] key = intent.getData().getSchemeSpecificPart().split("/");
        return new Factory(getApplicationContext(), key[0], Integer.parseInt(key[1]));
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
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.row_item);
            boolean done = r.optBoolean("d");
            SpannableString t = new SpannableString(r.optString("t"));
            if (done) t.setSpan(new StrikethroughSpan(), 0, t.length(), 0);
            v.setTextViewText(R.id.text, t);
            v.setTextColor(R.id.text, c.getColor(done ? R.color.mut : R.color.ink));
            v.setImageViewResource(R.id.check, done ? R.drawable.ic_done : R.drawable.ic_open);
            v.setContentDescription(R.id.check, done ? "Erledigt" : "Offen");
            v.setTextViewText(R.id.side, r.optString("s"));
            v.setTextColor(R.id.side, c.getColor(r.optBoolean("w") ? R.color.warn : R.color.mut));
            v.setOnClickFillInIntent(R.id.row, new Intent().putExtra("v", view).putExtra("id", r.optString("id")));
            return v;
        }

        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 1; }
        @Override public long getItemId(int n) { return n; }
        @Override public boolean hasStableIds() { return false; }
    }
}
