package ir.rasticpack.app;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("rp_widgets", Context.MODE_PRIVATE);
    }
    static void save(Context c, String kind, String text, String after) {
        sp(c).edit().putString("text_" + kind, text).putString("after_" + kind, after).apply();
    }
    static String text(Context c, String kind) { return sp(c).getString("text_" + kind, ""); }
    static String after(Context c, String kind) { return sp(c).getString("after_" + kind, "tel"); }
    static void setQuickEnabled(Context c, boolean on) { sp(c).edit().putBoolean("quick_enabled", on).apply(); }
}
