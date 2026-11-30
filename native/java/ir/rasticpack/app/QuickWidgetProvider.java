package ir.rasticpack.app;

import android.app.PendingIntent;
import android.content.Context;

public class QuickWidgetProvider extends BaseWidgetProvider {
    @Override String label() { return "قیمت سریع"; }
    @Override PendingIntent action(Context c) { return quickIntent(c); }
}
