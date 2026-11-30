package ir.rasticpack.app;

import android.app.PendingIntent;
import android.content.Context;

public class AddrWidgetProvider extends BaseWidgetProvider {
    @Override String label() { return "کپی آدرس"; }
    @Override PendingIntent action(Context c) { return copyIntent(c, "addr"); }
}
