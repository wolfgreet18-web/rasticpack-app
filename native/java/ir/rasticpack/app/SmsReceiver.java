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
                notifyUser(ctx, e.getKey(), e.getValue().toString(), (int) (time % 100000) + n);
            }
            JSONArray keep = new JSONArray();
            for (int i = Math.max(0, arr.length() - 50); i < arr.length(); i++) keep.put(arr.get(i));
            sp.edit().putString("pending", keep.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void notifyUser(Context ctx, String from, String body, int id) {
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
            .setContentTitle("پیامک از " + from)
            .setContentText(body)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build());
    }
}
