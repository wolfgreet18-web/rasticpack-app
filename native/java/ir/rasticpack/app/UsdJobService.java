package ir.rasticpack.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Background USD price check (about every 15 min, even when the app is closed): notifies when the price crosses the user's high / low limit. */
public class UsdJobService extends JobService {
    static final String PREF = "rp_usd";
    static final int JOB_ID = 7311;

    static void schedule(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        if (sp.getLong("hi", 0) <= 0 && sp.getLong("lo", 0) <= 0) { js.cancel(JOB_ID); return; }
        js.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(c, UsdJobService.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(15 * 60 * 1000L)
            .setPersisted(false)
            .build());
    }

    @Override
    public boolean onStartJob(final JobParameters p) {
        new Thread(() -> {
            try { check(getApplicationContext()); } catch (Exception ignored) {}
            jobFinished(p, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) { return true; }

    static String get(String u) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(u).openConnection();
        h.setConnectTimeout(10000); h.setReadTimeout(10000);
        BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder(); String l;
        while ((l = r.readLine()) != null) sb.append(l);
        r.close();
        return sb.toString();
    }

    static long norm(double v) {
        if (v <= 0) return 0;
        if (v < 1e6) v *= 10;
        return (v >= 1e6 && v <= 3e7) ? Math.round(v) : 0;
    }

    static long fetchPrice() {
        try { long v = norm(new JSONObject(get("https://nerkh.jahankhahan.shop/data/live.json")).getJSONObject("rates").getDouble("dollar")); if (v > 0) return v; } catch (Exception ignored) {}
        String[] us = { "https://iran-market.github.io/data/popular.json",
                        "https://cdn.jsdelivr.net/gh/iran-market/iran-market.github.io@main/data/popular.json",
                        "https://raw.githubusercontent.com/iran-market/iran-market.github.io/main/data/popular.json" };
        for (String u : us) {
            try {
                JSONArray a = new JSONObject(get(u)).getJSONArray("data");
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    if ("USD_IRR_FREE".equals(o.optString("symbol"))) { long v = norm(o.getDouble("price")); if (v > 0) return v; }
                }
            } catch (Exception ignored) {}
        }
        return 0;
    }

    static void check(Context c) {
        SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long hi = sp.getLong("hi", 0), lo = sp.getLong("lo", 0);
        if (hi <= 0 && lo <= 0) return;
        long p = fetchPrice();
        if (p <= 0) return;
        boolean hf = sp.getBoolean("hiFired", false), lf = sp.getBoolean("loFired", false);
        SharedPreferences.Editor ed = sp.edit().putLong("last", p).putLong("lastAt", System.currentTimeMillis());
        String f = String.format(Locale.US, "%,d", p);
        if (hi > 0) {
            if (p >= hi && !hf) { ed.putBoolean("hiFired", true); show(c, "دلار بالا رفت", "قیمت دلار " + f + " ریال (حد بالا: " + String.format(Locale.US, "%,d", hi) + ")", 7312); }
            else if (p < hi && hf) ed.putBoolean("hiFired", false);
        }
        if (lo > 0) {
            if (p <= lo && !lf) { ed.putBoolean("loFired", true); show(c, "دلار پایین آمد", "قیمت دلار " + f + " ریال (حد پایین: " + String.format(Locale.US, "%,d", lo) + ")", 7313); }
            else if (p > lo && lf) ed.putBoolean("loFired", false);
        }
        ed.apply();
    }

    static void show(Context c, String title, String body, int id) {
        if (!RpSmsPlugin.notifOk(c)) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("rp_usd", "قیمت دلار", NotificationManager.IMPORTANCE_HIGH));
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        nm.notify(id, new NotificationCompat.Builder(c, "rp_usd").setSmallIcon(c.getApplicationInfo().icon)
            .setContentTitle(title).setContentText(body).setAutoCancel(true).setContentIntent(pi).build());
    }
}
