package ir.rasticpack.app;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileOutputStream;

/** Shares a file (base64) directly to a given app (e.g. Rubika); falls back to the system share sheet. */
@CapacitorPlugin(name = "RpShare")
public class RpSharePlugin extends Plugin {
    @PluginMethod
    public void shareFile(PluginCall call) {
        String b64 = call.getString("base64", "");
        String name = call.getString("name", "file.pdf");
        String mime = call.getString("mime", "application/pdf");
        String pkg = call.getString("package", "");
        if (b64.isEmpty()) { call.reject("فایل خالی است."); return; }
        try {
            name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
            File f = new File(getContext().getCacheDir(), name);
            FileOutputStream o = new FileOutputStream(f);
            o.write(Base64.decode(b64, Base64.DEFAULT));
            o.close();
            Uri u = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".rpshare", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mime);
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            boolean viaApp = false;
            if (!pkg.isEmpty()) {
                try {
                    Intent j = new Intent(i).setPackage(pkg);
                    getContext().startActivity(j);
                    viaApp = true;
                } catch (ActivityNotFoundException ignored) {}
            }
            if (!viaApp) {
                Intent c = Intent.createChooser(i, "ارسال");
                c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(c);
            }
            JSObject r = new JSObject();
            r.put("viaApp", viaApp);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("ارسال نشد: " + e.getMessage());
        }
    }
}
