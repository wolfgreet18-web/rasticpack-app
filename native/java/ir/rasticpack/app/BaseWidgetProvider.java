package ir.rasticpack.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;

abstract class BaseWidgetProvider extends AppWidgetProvider {
    abstract String label();
    abstract PendingIntent action(Context c);
    int layoutRes() { return R.layout.widget_card; }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), layoutRes());
            if (label() != null) v.setTextViewText(R.id.wg_label, label());
            v.setOnClickPendingIntent(R.id.wg_root, action(c));
            m.updateAppWidget(id, v);
        }
    }

    static PendingIntent copyIntent(Context c, String kind) {
        Intent i = new Intent(c, CopyActivity.class);
        i.putExtra("kind", kind);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, kind.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent quickIntent(Context c) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("restikpack://quick"));
        i.setPackage(c.getPackageName());
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 7001, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
