package ir.rasticpack.app;

import android.content.Intent;
import android.net.Uri;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Opens a link outside the app: preferably in the given app package (e.g. Divar), otherwise the browser. */
@CapacitorPlugin(name = "RpLink")
public class RpLinkPlugin extends Plugin {
    @PluginMethod
    public void openUrl(PluginCall call) {
        String url = call.getString("url", "");
        String pkg = call.getString("package", "");
        if (url.isEmpty()) { call.reject("آدرس خالی است."); return; }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            boolean viaApp = false;
            if (!pkg.isEmpty()) {
                try {
                    Intent j = new Intent(i).setPackage(pkg);
                    getContext().startActivity(j);
                    viaApp = true;
                } catch (android.content.ActivityNotFoundException ignored) {}
            }
            if (!viaApp) getContext().startActivity(i);
            JSObject r = new JSObject();
            r.put("viaApp", viaApp);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("باز نشد: " + e.getMessage());
        }
    }
}
