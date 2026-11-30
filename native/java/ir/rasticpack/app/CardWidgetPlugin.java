package ir.rasticpack.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "CardWidget")
public class CardWidgetPlugin extends Plugin {
    @PluginMethod
    public void save(PluginCall call) {
        String kind = call.getString("kind", "card");
        String text = call.getString("text", "");
        String after = call.getString("after", "tel");
        Prefs.save(getContext(), kind, text, after);
        JSObject r = new JSObject();
        r.put("ok", true);
        call.resolve(r);
    }

    @PluginMethod
    public void pin(PluginCall call) {
        String kind = call.getString("kind", "card");
        Class<?> cls = "addr".equals(kind) ? AddrWidgetProvider.class : CardWidgetProvider.class;
        JSObject r = new JSObject();
        r.put("requested", WidgetPin.request(getContext(), cls));
        call.resolve(r);
    }
}
