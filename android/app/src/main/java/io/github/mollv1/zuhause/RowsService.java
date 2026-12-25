package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.Intent;
import android.text.SpannableString;
import android.text.style.StrikethroughSpan;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class RowsService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext(), intent.getData().getSchemeSpecificPart());
    }

    static final class Factory implements RemoteViewsFactory {
        private final Context c;
        private JSONArray rows = new JSONArray();

        private final String view;

        Factory(Context c, String view) { this.c = c; this.view = view; }

        @Override public void onCreate() {}
        @Override public void onDestroy() {}

        @Override
        public void onDataSetChanged() {
            try {
                rows = Rows.of(new JSONArray(Store.prefs(c).getString(Store.ROWS, "[]")), view);
            } catch (JSONException e) {
                rows = new JSONArray();
            }
        }

        @Override public int getCount() { return rows.length(); }

        @Override
        public RemoteViews getViewAt(int n) {
            JSONObject r = rows.optJSONObject(n);
            if (r == null) return null;
            boolean head = "head".equals(r.optString("k"));
            RemoteViews v = new RemoteViews(c.getPackageName(), head ? R.layout.row_head : R.layout.row_item);
            boolean done = r.optBoolean("d");
            SpannableString t = new SpannableString(r.optString("t"));
            if (done) t.setSpan(new StrikethroughSpan(), 0, t.length(), 0);
            v.setTextViewText(R.id.text, t);
            if (!head) {
                v.setTextColor(R.id.text, c.getColor(done ? R.color.mut : R.color.ink));
                v.setImageViewResource(R.id.check, done ? R.drawable.ic_done : R.drawable.ic_open);
                v.setContentDescription(R.id.check, done ? "Erledigt" : "Offen");
                v.setOnClickFillInIntent(R.id.row, new Intent().putExtra("v", view).putExtra("id", r.optString("id")));
                v.setTextViewText(R.id.side, r.optString("s"));
                v.setTextColor(R.id.side, c.getColor(r.optBoolean("w") ? R.color.warn : R.color.mut));
            }
            return v;
        }

        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public long getItemId(int n) { return n; }
        @Override public boolean hasStableIds() { return false; }
    }
}
