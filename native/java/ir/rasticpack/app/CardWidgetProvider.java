package ir.rasticpack.app;

import android.app.PendingIntent;
import android.content.Context;

public class CardWidgetProvider extends BaseWidgetProvider {
    @Override String label() { return "کپی شماره کارت"; }
    @Override PendingIntent action(Context c) { return copyIntent(c, "card"); }
}
