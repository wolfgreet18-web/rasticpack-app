package ir.rasticpack.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

public class CopyActivity extends Activity {
    private boolean done = false;

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !done) {
            done = true;
            run();
            finish();
        }
    }

    private void run() {
        String kind = getIntent().getStringExtra("kind");
        if (kind == null) kind = "card";
        String text = Prefs.text(this, kind);
        String after = Prefs.after(this, kind);
        if (text != null && !text.isEmpty()) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("rasticpack", text));
            Toast.makeText(this, "کپی شد", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "ابتدا برنامه را یک بار باز کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if ("tel".equals(after)) {
                startActivity(new Intent(Intent.ACTION_DIAL));
            } else if ("sms".equals(after)) {
                startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING));
            } else if ("quick".equals(after)) {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("restikpack://quick"));
                i.setPackage(getPackageName());
                startActivity(i);
            }
        } catch (Exception ignored) { }
    }
}
