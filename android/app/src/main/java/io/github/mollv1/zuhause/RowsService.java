package io.github.mollv1.zuhause;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class RowsService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    static final class Factory implements RemoteViewsFactory {
        private final Context c;
        private JSONArray rows = new JSONArray();

        Factory(Context c) { this.c = c; }

        @Override public void onCreate() {}
        @Override public void onDestroy() {}

        @Override
        public void onDataSetChanged() {
            try {
                rows = new JSONArray(Store.prefs(c).getString(Store.ROWS, "[]"));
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
            v.setTextViewText(R.id.text, r.optString("t"));
            if (!head) {
                v.setTextViewText(R.id.side, r.optString("s"));
                v.setTextColor(R.id.side, c.getColor(r.optBoolean("w") ? R.color.warn : R.color.mut));
            }
            v.setOnClickFillInIntent(head ? R.id.text : R.id.row, new Intent().setData(Uri.parse(Widget.BASE + r.optString("v"))));
            return v;
        }

        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public long getItemId(int n) { return n; }
        @Override public boolean hasStableIds() { return false; }
    }
}
