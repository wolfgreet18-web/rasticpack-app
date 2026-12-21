package ir.rasticpack.app;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.CallLog;
import android.provider.ContactsContract;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * SMS inbox + call log + contacts (read only) and "open the SMS app with a ready draft".
 * The app never sends silently: sendSms() only opens the default SMS app with the text filled in,
 * and the user presses send there. (No SEND_SMS permission is requested at all.)
 */
@CapacitorPlugin(
    name = "RpSms",
    permissions = {
        @Permission(alias = "sms", strings = { Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS }),
        @Permission(alias = "calls", strings = { Manifest.permission.READ_CALL_LOG }),
        @Permission(alias = "contacts", strings = { Manifest.permission.READ_CONTACTS }),
        @Permission(alias = "notif", strings = { "android.permission.POST_NOTIFICATIONS" })
    }
)
public class RpSmsPlugin extends Plugin {
    static final String PREF = "rp_sms";

    static boolean has(Context c, String p) {
        return ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED;
    }

    static boolean notifOk(Context c) {
        return Build.VERSION.SDK_INT < 33 || has(c, "android.permission.POST_NOTIFICATIONS");
    }

    private JSObject statusObj() {
        Context c = getContext();
        JSObject r = new JSObject();
        r.put("sms", has(c, Manifest.permission.READ_SMS) && has(c, Manifest.permission.RECEIVE_SMS));
        r.put("calls", has(c, Manifest.permission.READ_CALL_LOG));
        r.put("contacts", has(c, Manifest.permission.READ_CONTACTS));
        r.put("notif", notifOk(c));
        r.put("sdk", Build.VERSION.SDK_INT);
        return r;
    }

    @PluginMethod
    public void usdAlerts(PluginCall call) {
        Context c = getContext();
        long hi = call.getData().optLong("hi", 0), lo = call.getData().optLong("lo", 0);
        c.getSharedPreferences(UsdJobService.PREF, Context.MODE_PRIVATE).edit()
            .putLong("hi", hi).putLong("lo", lo)
            .putBoolean("hiFired", call.getData().optBoolean("hiFired", false))
            .putBoolean("loFired", call.getData().optBoolean("loFired", false)).apply();
        UsdJobService.schedule(c);
        call.resolve();
    }

    @PluginMethod
    public void notify(PluginCall call) {
        if (!notifOk(getContext())) { call.reject("no notification permission"); return; }
        UsdJobService.show(getContext(), call.getString("title", ""), call.getString("body", ""), (int) (System.currentTimeMillis() % 100000) + 20);
        call.resolve();
    }

    @PluginMethod
    public void status(PluginCall call) {
        call.resolve(statusObj());
    }

    @PluginMethod
    public void requestPerms(PluginCall call) {
        requestPermissionForAliases(new String[] { "sms", "calls", "contacts", "notif" }, call, "permsDone");
    }

    @PermissionCallback
    private void permsDone(PluginCall call) {
        call.resolve(statusObj());
    }

    @PluginMethod
    public void setEnabled(PluginCall call) {
        boolean on = Boolean.TRUE.equals(call.getBoolean("enabled", false));
        getContext().getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("enabled", on).apply();
        call.resolve();
    }

    /* تشخیص برای بخش تنظیمات ایجنت */
    @PluginMethod
    public void diag(PluginCall call) {
        Context c = getContext();
        SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        JSObject r = new JSObject();
        r.put("recv", has(c, Manifest.permission.RECEIVE_SMS));
        r.put("read", has(c, Manifest.permission.READ_SMS));
        r.put("send", true); // ارسال = باز شدن برنامه‌ی پیامک با متن آماده
        r.put("notif", notifOk(c));
        r.put("calls", has(c, Manifest.permission.READ_CALL_LOG));
        r.put("lastRx", sp.getLong("lastRx", 0L));
        r.put("lastNote", sp.getString("lastNote", ""));
        int n = 0;
        try { n = new JSONArray(sp.getString("pending", "[]")).length(); } catch (Exception ignored) {}
        r.put("pending", n);
        r.put("sdk", Build.VERSION.SDK_INT);
        call.resolve(r);
    }

    /* ── پیامک‌های تازه که گیرنده‌ی پس‌زمینه نگه داشته ── */
    @PluginMethod
    public void getPending(PluginCall call) {
        SharedPreferences sp = getContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
        JSArray items = new JSArray();
        try {
            JSONArray a = new JSONArray(sp.getString("pending", "[]"));
            for (int i = 0; i < a.length(); i++) items.put(a.getJSONObject(i));
        } catch (Exception ignored) {}
        JSObject r = new JSObject();
        r.put("items", items);
        call.resolve(r);
    }

    @PluginMethod
    public void removePending(PluginCall call) {
        String id = call.getString("id", "");
        SharedPreferences sp = getContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
        try {
            JSONArray a = new JSONArray(sp.getString("pending", "[]"));
            JSONArray out = new JSONArray();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (!id.equals(o.optString("id"))) out.put(o);
            }
            sp.edit().putString("pending", out.toString()).apply();
        } catch (Exception ignored) {}
        call.resolve();
    }

    /* ── نام مخاطب از روی شماره ── */
    private final Map<String, String> nameCache = new HashMap<>();

    private String nameOf(String number) {
        if (number == null || number.isEmpty() || !has(getContext(), Manifest.permission.READ_CONTACTS)) return "";
        String hit = nameCache.get(number);
        if (hit != null) return hit;
        String name = "";
        try (Cursor c = getContext().getContentResolver().query(
            Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
            new String[] { ContactsContract.PhoneLookup.DISPLAY_NAME }, null, null, null)) {
            if (c != null && c.moveToFirst()) name = c.getString(0) == null ? "" : c.getString(0);
        } catch (Exception ignored) {}
        nameCache.put(number, name);
        return name;
    }

    /* ── صندوق ورودی پیامک ── */
    @PluginMethod
    public void readInbox(PluginCall call) {
        if (!has(getContext(), Manifest.permission.READ_SMS)) {
            call.reject("مجوز خواندن پیامک داده نشده است.");
            return;
        }
        long since = call.getLong("since", 0L);
        int limit = Math.max(1, Math.min(call.getInt("limit", 100), 1000));
        JSArray items = new JSArray();
        try (Cursor c = getContext().getContentResolver().query(
            Uri.parse("content://sms/inbox"),
            new String[] { "_id", "address", "body", "date" },
            "date>=?", new String[] { String.valueOf(since) }, "date DESC")) {
            while (c != null && c.moveToNext() && items.length() < limit) {
                JSObject o = new JSObject();
                String addr = c.getString(1) == null ? "" : c.getString(1);
                o.put("id", "in_" + c.getLong(0));
                o.put("sender", addr);
                o.put("name", nameOf(addr));
                o.put("body", c.getString(2) == null ? "" : c.getString(2));
                o.put("time", c.getLong(3));
                items.put(o);
            }
        } catch (Exception e) {
            call.reject("خواندن پیامک ممکن نشد: " + e.getMessage());
            return;
        }
        JSObject r = new JSObject();
        r.put("items", items);
        call.resolve(r);
    }

    /* ── تاریخچه‌ی تماس‌ها: type 1=دریافتی 2=خروجی 3=بی‌پاسخ 5=ردشده ── */
    @PluginMethod
    public void readCalls(PluginCall call) {
        if (!has(getContext(), Manifest.permission.READ_CALL_LOG)) {
            call.reject("مجوز خواندن تماس‌ها داده نشده است.");
            return;
        }
        long since = call.getLong("since", 0L);
        int limit = Math.max(1, Math.min(call.getInt("limit", 100), 1000));
        JSArray items = new JSArray();
        try (Cursor c = getContext().getContentResolver().query(
            CallLog.Calls.CONTENT_URI,
            new String[] { CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION },
            CallLog.Calls.DATE + ">=?", new String[] { String.valueOf(since) }, CallLog.Calls.DATE + " DESC")) {
            while (c != null && c.moveToNext() && items.length() < limit) {
                JSObject o = new JSObject();
                String num = c.getString(1) == null ? "" : c.getString(1);
                String nm = c.getString(2) == null ? "" : c.getString(2);
                if (nm.isEmpty()) nm = nameOf(num);
                o.put("id", "call_" + c.getLong(0));
                o.put("number", num);
                o.put("name", nm);
                o.put("type", c.getInt(3));
                o.put("time", c.getLong(4));
                o.put("duration", c.getLong(5));
                items.put(o);
            }
        } catch (Exception e) {
            call.reject("خواندن تماس‌ها ممکن نشد: " + e.getMessage());
            return;
        }
        JSObject r = new JSObject();
        r.put("items", items);
        call.resolve(r);
    }

    /* ── آماده‌کردن پیش‌نویس: برنامه‌ی پیامک گوشی با متن آماده باز می‌شود؛ ارسال با خود کاربر ── */
    @PluginMethod
    public void sendSms(PluginCall call) {
        String to = call.getString("to", "");
        String text = call.getString("text", "");
        if (to.isEmpty()) {
            call.reject("شماره‌ی گیرنده خالی است.");
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(to)));
            i.putExtra("sms_body", text);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            JSObject r = new JSObject();
            r.put("opened", true);
            r.put("sent", false);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("برنامه‌ی پیامک باز نشد: " + e.getMessage());
        }
    }
}
