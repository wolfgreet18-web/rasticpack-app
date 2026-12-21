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

    /** برای مقایسه‌ی سخت‌گیرانه‌تر: بدون فاصله، همزه و اعراب (ارتقاء = ارتقا) */
    static String loose(CharSequence c) {
        String t = norm(c);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch == ' ' || ch == '\u0621' || ch == '\u0654' || ch == '\u064B' || ch == '\u064C' || ch == '\u064D' || ch == '\u064E' || ch == '\u064F' || ch == '\u0650' || ch == '\u0651' || ch == '\u0652') continue;
            if (ch == '\u0623' || ch == '\u0625' || ch == '\u0622') ch = '\u0627';
            if (ch == '\u0624') ch = '\u0648';
            if (ch == '\u0626') ch = '\u06CC';
            if (ch == '\u0629') ch = '\u0647';
            b.append(ch);
        }
        return b.toString();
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
        sleep(1000); // برنامه‌ی دیوار بالا بیاید
        for (int i = 0; i < steps.size(); i++) {
            if (stopFlag) return;
            step = i + 1;
            String want = steps.get(i);
            message = "مرحله " + (i + 1) + ": «" + want + "»";
            long end = System.currentTimeMillis() + timeoutMs;
            boolean done = false;
            int tries = 0;
            boolean adClicked = false;
            while (System.currentTimeMillis() < end && !stopFlag) {
                DivarAccessibilityService s = inst;
                if (s == null) { message = "❌ سرویس دسترسی‌پذیری قطع شد."; return; }
                AccessibilityNodeInfo root = s.getRootInActiveWindow();
                if (root != null && DIVAR.contentEquals(root.getPackageName() == null ? "" : root.getPackageName())) {
                    AccessibilityNodeInfo hit = null;
                    if (norm(want).equals("افزایش بازدید آگهی")) hit = findLoose(root, loose("افزایش بازدید آگهی و ارتقاء"));   // آیتم لیست «مدیریت آگهی»؛ نه دکمه‌ی قرمز پایین
                    if (hit == null) hit = find(root, norm(want));
                    if (hit != null) { done = s.click(hit); if (done) break; }
                    else if (!adClicked && s.clickFirstAd(root)) { adClicked = true; message = "روی اولین آگهی زده شد…"; sleep(500); continue; }
                    else if (++tries % 10 == 0) scroll(root);
                }
                sleep(100);
            }
            if (stopFlag) return;
            if (!done) { message = "❌ مرحله " + (i + 1) + " پیدا نشد: «" + want + "»"; return; }
            sleep(350); // صفحه‌ی بعد باز شود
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

    /** مقایسه‌ی «سست»؛ گره‌ی بدون والد قابل‌کلیک هم پذیرفته می‌شود (کلیک با لمس انجام می‌شود) */
    private static AccessibilityNodeInfo findLoose(AccessibilityNodeInfo root, String want) {
        List<AccessibilityNodeInfo> all = new ArrayList<>();
        collect(root, all, 0);
        AccessibilityNodeInfo best = null;
        for (AccessibilityNodeInfo n : all) {
            String t = loose(n.getText()), d = loose(n.getContentDescription());
            if (t.contains(want) || d.contains(want)) { if (clickable(n) != null) return n; if (best == null) best = n; }
        }
        return best;
    }

    private static void collect(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> out, int depth) {
        if (n == null || depth > 40) return;
        out.add(n);
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), out, depth + 1);
    }

    private static AccessibilityNodeInfo clickable(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo p = n;
        for (int i = 0; i < 12 && p != null; i++) { if (p.isClickable()) return p; p = p.getParent(); }
        return null;
    }

    private static void scroll(AccessibilityNodeInfo root) {
        List<AccessibilityNodeInfo> all = new ArrayList<>();
        collect(root, all, 0);
        for (AccessibilityNodeInfo n : all) if (n.isScrollable()) { n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD); return; }
    }

    /** صفحه‌ی «آگهی‌های من»: کارت اولین آگهی را با متن «توسط: شما» پیدا می‌کند و روی آن می‌زند */
    private boolean clickFirstAd(AccessibilityNodeInfo root) {
        List<AccessibilityNodeInfo> all = new ArrayList<>();
        collect(root, all, 0);
        AccessibilityNodeInfo best = null; int bestTop = Integer.MAX_VALUE;
        Rect r = new Rect();
        for (AccessibilityNodeInfo n : all) {
            String t = norm(n.getText());
            if (!(t.startsWith("توسط") && t.contains("شما"))) continue;
            n.getBoundsInScreen(r);
            if (r.top < bestTop) { bestTop = r.top; best = n; }
        }
        if (best == null) return false;
        // بالا برو تا گره‌ای که قابل‌کلیک است و دکمه‌ی «بازدید رو زیاد کن / آمار آگهی» نیست
        AccessibilityNodeInfo p = best;
        for (int i = 0; i < 8 && p != null; i++) {
            if (p.isClickable()) { String tx = norm(p.getText()); if (!tx.contains("زیاد") && !tx.contains("آمار")) { if (p.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true; } }
            p = p.getParent();
        }
        best.getBoundsInScreen(r);
        Path path = new Path();
        path.moveTo(r.centerX(), r.centerY());
        return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0, 70)).build(), null, null);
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
