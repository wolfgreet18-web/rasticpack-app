package ir.rasticpack.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "RestikWidget")
public class RestikWidgetPlugin extends Plugin {
    @PluginMethod
    public void update(PluginCall call) {
        Boolean en = call.getBoolean("enabled", false);
        Prefs.setQuickEnabled(getContext(), en != null && en);
        JSObject r = new JSObject();
        r.put("ok", true);
        call.resolve(r);
    }

    @PluginMethod
    public void pin(PluginCall call) {
        JSObject r = new JSObject();
        r.put("requested", WidgetPin.request(getContext(), QuickWidgetProvider.class));
        call.resolve(r);
    }
}
