package ir.rasticpack.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import androidx.core.app.NotificationCompat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Keeps incoming SMS (while the agent is switched on) and shows a notification that opens the app. */
public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (intent == null || !Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        SharedPreferences sp = ctx.getSharedPreferences(RpSmsPlugin.PREF, Context.MODE_PRIVATE);
        boolean on = sp.getBoolean("enabled", false);
        sp.edit().putLong("lastRx", System.currentTimeMillis()).putString("lastNote", on ? "ایجنت روشن" : "ایجنت خاموش؛ نگه‌داری نشد").apply();
        try { notifyDims(ctx, intent); } catch (Exception ignored) {}
        if (!on) return;
        try {
            SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
            if (parts == null || parts.length == 0) return;
            Map<String, StringBuilder> byAddr = new LinkedHashMap<>();
            long time = System.currentTimeMillis();
            for (SmsMessage m : parts) {
                String a = m.getOriginatingAddress() == null ? "" : m.getOriginatingAddress();
                StringBuilder sb = byAddr.get(a);
                if (sb == null) { sb = new StringBuilder(); byAddr.put(a, sb); }
                if (m.getMessageBody() != null) sb.append(m.getMessageBody());
            }
            JSONArray arr = new JSONArray(sp.getString("pending", "[]"));
            int n = 0;
            for (Map.Entry<String, StringBuilder> e : byAddr.entrySet()) {
                JSONObject o = new JSONObject();
                o.put("id", "p_" + time + "_" + (n++));
                o.put("sender", e.getKey());
                o.put("body", e.getValue().toString());
                o.put("time", time);
                arr.put(o);
                // no generic notification here: only SMS that contain dimensions notify (see notifyDims)
            }
            JSONArray keep = new JSONArray();
            for (int i = Math.max(0, arr.length() - 50); i < arr.length(); i++) keep.put(arr.get(i));
            sp.edit().putString("pending", keep.toString()).apply();
        } catch (Exception ignored) {}
    }


    private static final String NUM = "(\\d{1,4}(?:\\.\\d{1,2})?)";
    private static final String SEP = "\\s*(?:[xX\\u00D7*\\u2715\\u2716]|\\u0627\\u06CC\\u06A9\\u0633|\\u0636\\u0631\\u0628\\u062F\\u0631|\\u062F\\u0631)\\s*"; // x × * ✕ ✖ ایکس ضربدر
    private static final Pattern DIMS = Pattern.compile("(?<![\\d.])" + NUM + SEP + NUM + SEP + NUM + "(?![\\d])");
    private static final Pattern QTY = Pattern.compile("(?:\\u062A\\u0639\\u062F\\u0627\\u062F|qty|Qty)\\s*[:\\uFF1A]?\\s*(\\d{1,7})|(\\d{1,7})\\s*(?:\\u0639\\u062F\\u062F|\\u062A\\u0627\\b)");

    /** Persian / Arabic-Indic digits and separators to ASCII. */
    static String norm(String t) {
        StringBuilder b = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= '\u06F0' && c <= '\u06F9') c = (char) ('0' + (c - '\u06F0'));
            else if (c >= '\u0660' && c <= '\u0669') c = (char) ('0' + (c - '\u0660'));
            else if (c == '\u066B' || c == '\u066C' || c == '\u060C') c = '.';
            b.append(c);
        }
        return b.toString();
    }

    /** Notification only when the SMS really contains L x W x H (three numbers). Shows the dimensions in the title. */
    private void notifyDims(Context ctx, Intent intent) {
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0) return;
        StringBuilder all = new StringBuilder();
        String from = "";
        for (SmsMessage m : parts) {
            if (m.getOriginatingAddress() != null) from = m.getOriginatingAddress();
            if (m.getMessageBody() != null) all.append(m.getMessageBody());
        }
        String body = all.toString();
        Matcher m = DIMS.matcher(norm(body));
        if (!m.find()) return;
        String l = m.group(1), w = m.group(2), h = m.group(3);
        String qty = "";
        Matcher q = QTY.matcher(norm(body));
        if (q.find()) qty = q.group(1) != null ? q.group(1) : q.group(2);
        String title = "ابعاد: " + l + " × " + w + " × " + h + (qty.isEmpty() ? "" : "  |  تعداد " + qty);
        notifyUser(ctx, title, from, body, (int) (System.currentTimeMillis() % 100000) + 7);
    }

    private void notifyUser(Context ctx, String from, String body, int id) {
        notifyUser(ctx, "پیامک از " + from, from, body, id);
    }

    private void notifyUser(Context ctx, String title, String from, String body, int id) {
        if (!RpSmsPlugin.notifOk(ctx)) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel("rp_sms", "پیامک مشتری", NotificationManager.IMPORTANCE_HIGH));
        }
        Intent open = new Intent(ctx, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        nm.notify(id, new NotificationCompat.Builder(ctx, "rp_sms")
            .setSmallIcon(ctx.getApplicationInfo().icon)
            .setContentTitle(title)
            .setSubText(from)
            .setContentText(body)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build());
    }
}
