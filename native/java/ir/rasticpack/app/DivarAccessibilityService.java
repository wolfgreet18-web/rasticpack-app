package ir.rasticpack.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Clicks, one after another, the buttons whose text is in the user's step list inside the Divar app.
 * It only sees the Divar app (packageNames in the config), and stops before the final payment.
 */
public class DivarAccessibilityService extends AccessibilityService {
    static final String DIVAR = "ir.divar";
    static volatile DivarAccessibilityService inst;
    static volatile boolean running = false, stopFlag = false;
    static volatile String message = "";
    static volatile int step = 0, total = 0;

    @Override public void onServiceConnected() { inst = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
    @Override public boolean onUnbind(android.content.Intent i) { inst = null; stopFlag = true; return super.onUnbind(i); }

    static String norm(CharSequence c) {
        if (c == null) return "";
        return c.toString().replace('ي', 'ی').replace('ك', 'ک').replace('\u200c', ' ').replace("  ", " ").trim().toLowerCase();
    }

    static synchronized void start(final List<String> steps, final long timeoutMs) {
        if (running) return;
        running = true; stopFlag = false; step = 0; total = steps.size(); message = "در حال شروع…";
        new Thread(() -> {
            try { runSteps(steps, Math.max(4000, timeoutMs)); }
            catch (Exception e) { message = "❌ خطا: " + e.getMessage(); }
            running = false;
        }, "divar-auto").start();
    }

    static void stop() { stopFlag = true; if (running) message = "⏹ متوقف شد"; }

    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) {} }

    private static void runSteps(List<String> steps, long timeoutMs) {
        sleep(2500); // برنامه‌ی دیوار بالا بیاید
        for (int i = 0; i < steps.size(); i++) {
            if (stopFlag) return;
            step = i + 1;
            String want = steps.get(i);
            message = "مرحله " + (i + 1) + ": «" + want + "»";
            long end = System.currentTimeMillis() + timeoutMs;
            boolean done = false;
            int tries = 0;
            while (System.currentTimeMillis() < end && !stopFlag) {
                DivarAccessibilityService s = inst;
                if (s == null) { message = "❌ سرویس دسترسی‌پذیری قطع شد."; return; }
                AccessibilityNodeInfo root = s.getRootInActiveWindow();
                if (root != null && DIVAR.contentEquals(root.getPackageName() == null ? "" : root.getPackageName())) {
                    AccessibilityNodeInfo hit = find(root, norm(want));
                    if (hit != null) { done = s.click(hit); if (done) break; }
                    else if (++tries % 3 == 0) scroll(root);
                }
                sleep(700);
            }
            if (stopFlag) return;
            if (!done) { message = "❌ مرحله " + (i + 1) + " پیدا نشد: «" + want + "»"; return; }
            sleep(1600); // صفحه‌ی بعد باز شود
        }
        message = "✅ تمام شد؛ پرداخت آخر را خودت بزن.";
    }

    /** اول متن برابر، بعد متن شامل؛ فقط گره‌ای که خودش یا پدرش قابل‌کلیک است */
    private static AccessibilityNodeInfo find(AccessibilityNodeInfo root, String want) {
        List<AccessibilityNodeInfo> all = new ArrayList<>();
        collect(root, all, 0);
        AccessibilityNodeInfo contains = null;
        for (AccessibilityNodeInfo n : all) {
            String t = norm(n.getText()), d = norm(n.getContentDescription());
            boolean eq = t.equals(want) || d.equals(want);
            boolean has = !want.isEmpty() && (t.contains(want) || d.contains(want));
            if (!eq && !has) continue;
            if (clickable(n) == null) continue;
            if (eq) return n;
            if (contains == null) contains = n;
        }
        return contains;
    }

    private static void collect(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> out, int depth) {
        if (n == null || depth > 40) return;
        out.add(n);
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), out, depth + 1);
    }

    private static AccessibilityNodeInfo clickable(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo p = n;
        for (int i = 0; i < 6 && p != null; i++) { if (p.isClickable()) return p; p = p.getParent(); }
        return null;
    }

    private static void scroll(AccessibilityNodeInfo root) {
        List<AccessibilityNodeInfo> all = new ArrayList<>();
        collect(root, all, 0);
        for (AccessibilityNodeInfo n : all) if (n.isScrollable()) { n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD); return; }
    }

    private boolean click(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo c = clickable(n);
        if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        if (r.isEmpty()) return false;
        Path p = new Path();
        p.moveTo(r.centerX(), r.centerY());
        return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p, 0, 70)).build(), null, null);
    }
}
