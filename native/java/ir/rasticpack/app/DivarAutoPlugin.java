package ir.rasticpack.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.List;

@CapacitorPlugin(name = "DivarAuto")
public class DivarAutoPlugin extends Plugin {
    private boolean installed() {
        return getContext().getPackageManager().getLaunchIntentForPackage(DivarAccessibilityService.DIVAR) != null;
    }

    private boolean enabled() {
        try {
            String flat = Settings.Secure.getString(getContext().getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (flat == null) return false;
            String me = new ComponentName(getContext(), DivarAccessibilityService.class).flattenToString();
            String meShort = new ComponentName(getContext(), DivarAccessibilityService.class).flattenToShortString();
            for (String s : flat.split(":")) if (s.equalsIgnoreCase(me) || s.equalsIgnoreCase(meShort)) return true;
        } catch (Exception ignored) {}
        return false;
    }

    @PluginMethod
    public void status(PluginCall call) {
        JSObject r = new JSObject();
        r.put("installed", installed());
        r.put("enabled", enabled());
        r.put("running", DivarAccessibilityService.running);
        r.put("message", DivarAccessibilityService.message);
        r.put("step", DivarAccessibilityService.step);
        r.put("total", DivarAccessibilityService.total);
        call.resolve(r);
    }

    @PluginMethod
    public void openAccessibilitySettings(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    @PluginMethod
    public void start(PluginCall call) {
        if (!installed()) { call.reject("DIVAR_NOT_INSTALLED"); return; }
        if (!enabled() || DivarAccessibilityService.inst == null) { call.reject("ACCESSIBILITY_OFF"); return; }
        List<String> steps = new ArrayList<>();
        JSArray a = call.getArray("steps");
        try { if (a != null) for (int i = 0; i < a.length(); i++) { String s = a.getString(i); if (s != null && !s.trim().isEmpty()) steps.add(s.trim()); } } catch (Exception ignored) {}
        if (steps.isEmpty()) { call.reject("مراحل خالی است."); return; }
        long t = call.getLong("timeoutMs", 15000L);
        Intent open = getContext().getPackageManager().getLaunchIntentForPackage(DivarAccessibilityService.DIVAR);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(open);
        DivarAccessibilityService.start(steps, t);
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        DivarAccessibilityService.stop();
        call.resolve();
    }
}
