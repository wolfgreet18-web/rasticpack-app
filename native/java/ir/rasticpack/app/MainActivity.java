package ir.rasticpack.app;

import android.os.Bundle;
import android.view.WindowManager;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(CardWidgetPlugin.class);
        registerPlugin(RestikWidgetPlugin.class);
        registerPlugin(RpSmsPlugin.class);
        registerPlugin(RpLinkPlugin.class);
        registerPlugin(RpSharePlugin.class);
        registerPlugin(DivarAutoPlugin.class);
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
}
