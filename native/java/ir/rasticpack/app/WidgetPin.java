package ir.rasticpack.app;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;

final class WidgetPin {
    static boolean request(Context c, Class<?> provider) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                AppWidgetManager m = AppWidgetManager.getInstance(c);
                if (m.isRequestPinAppWidgetSupported()) {
                    return m.requestPinAppWidget(new ComponentName(c, provider), null, null);
                }
            }
        } catch (Exception ignored) { }
        return false;
    }
}
