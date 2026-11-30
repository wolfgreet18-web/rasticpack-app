package ir.rasticpack.app;

import android.app.PendingIntent;
import android.content.Context;

public class CardWidgetProvider extends BaseWidgetProvider {
    @Override String label() { return null; }
    @Override int layoutRes() { return R.layout.widget_card_img; }
    @Override PendingIntent action(Context c) { return copyIntent(c, "card"); }
}
