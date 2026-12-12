package org.ready5g.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class MainActivity extends Activity {

    private static final String VERSION = "1.0";
    private static final int REQ_PHONE = 7;
    private static final long BITMASK_NR = 1L << 19;   // TelephonyManager.NETWORK_TYPE_BITMASK_NR
    private static final int NETWORK_TYPE_NR = 20;     // TelephonyManager.NETWORK_TYPE_NR

    private static final int BLUE = 0xFF0B5CAD, GREEN = 0xFF1E7D45, RED = 0xFFB3261E, AMBER = 0xFF9A6200;
    private static final int INK = 0xFF1C1C1E, QUIET = 0xFF5F6368, CARD = 0xFFFFFFFF, PAGE = 0xFFF2F4F7;

    private boolean ar = true;
    private SharedPreferences prefs;
    private LinearLayout root;
    private String report = "";

    // ---------- results of the checks ----------
    private String soc = "", platform = "", hardware = "";
    private ChipTable.Hit chip;
    private Boolean rafNr;          // from getSupportedRadioAccessFamily, null = not readable
    private Boolean capNrdc;        // modem reports NR dual-connectivity configuration
    private Boolean capSlicing;     // modem reports 5G network slicing support
    private int netType = -1;       // current data network type, -1 = not read

    private String t(String a, String e) { return ar ? a : e; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("ready5g", MODE_PRIVATE);
        ar = prefs.getInt("lang", 1) == 1;   // Arabic by default
        runChecks();
        render();
    }

    // =========================================================================================
    // Checks
    // =========================================================================================
    private void runChecks() {
        soc = buildField("SOC_MODEL");
        String socMaker = buildField("SOC_MANUFACTURER");
        if (soc.length() > 0 && socMaker.length() > 0) soc = socMaker + " " + soc;
        platform = sysProp("ro.board.platform");
        hardware = Build.HARDWARE == null ? "" : Build.HARDWARE;
        chip = ChipTable.lookup(soc, platform, hardware, sysProp("ro.hardware"), sysProp("ro.soc.model"));

        TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        rafNr = null; capNrdc = null; capSlicing = null;
        if (tm != null) {
            try {   // Android 12+: usually needs a privileged permission; try anyway
                Method m = TelephonyManager.class.getMethod("getSupportedRadioAccessFamily");
                long raf = (Long) m.invoke(tm);
                if (raf != 0) rafNr = (raf & BITMASK_NR) != 0;
            } catch (Throwable ignored) { }
            try {   // Android 12+: no permission needed
                Method m = TelephonyManager.class.getMethod("isRadioInterfaceCapabilitySupported", String.class);
                capNrdc = (Boolean) m.invoke(tm, "CAPABILITY_NR_DUAL_CONNECTIVITY_CONFIGURATION_AVAILABLE");
                capSlicing = (Boolean) m.invoke(tm, "CAPABILITY_SLICING_CONFIG_SUPPORTED");
            } catch (Throwable ignored) { }
            netType = -1;
            if (Build.VERSION.SDK_INT >= 23
                    && checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                try {
                    Method m = TelephonyManager.class.getMethod("getDataNetworkType");
                    netType = (Integer) m.invoke(tm);
                } catch (Throwable e) {
                    try { netType = tm.getNetworkType(); } catch (Throwable ignored) { }
                }
            }
        }
    }

    /** 1 = supports 5G, 0 = no 5G, -1 = unknown. */
    private int verdict() {
        if (netType == NETWORK_TYPE_NR) return 1;
        if (rafNr != null) return rafNr ? 1 : 0;
        if (Boolean.TRUE.equals(capNrdc) || Boolean.TRUE.equals(capSlicing)) return 1;
        if (chip != null) return chip.g5;
        return -1;
    }

    /** true when the verdict rests on the device itself, not only on the chipset table. */
    private boolean confirmed() {
        return netType == NETWORK_TYPE_NR || rafNr != null
                || Boolean.TRUE.equals(capNrdc) || Boolean.TRUE.equals(capSlicing);
    }

    private static String buildField(String name) {
        try {
            Field f = Build.class.getField(name);
            Object v = f.get(null);
            return v == null || "unknown".equalsIgnoreCase(v.toString()) ? "" : v.toString();
        } catch (Throwable e) { return ""; }
    }

    private static String sysProp(String key) {
        try {
            Class<?> c = Class.forName("android.os.SystemProperties");
            Object v = c.getMethod("get", String.class).invoke(null, key);
            return v == null ? "" : v.toString();
        } catch (Throwable e) { return ""; }
    }

    private String netName(int n) {
        switch (n) {
            case 1: case 2: case 4: case 7: case 11: case 16: return "2G";
            case 3: case 5: case 6: case 8: case 9: case 10: case 12: case 14: case 15: case 17: return "3G";
            case 13: case 18: case 19: return "4G (LTE)";
            case 20: return t("5G مستقل (SA)", "5G standalone (SA)");
            case 0: return t("غير معروف أو لا توجد بيانات خلوية", "Unknown, or no mobile data");
            default: return t("غير معروف", "Unknown");
        }
    }

    // =========================================================================================
    // UI
    // =========================================================================================
    private void render() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(PAGE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(ar ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int p = dp(16);
        root.setPadding(p, dp(20), p, dp(28));
        sv.addView(root);
        setContentView(sv);
        StringBuilder r = new StringBuilder();

        // ---- header ----
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(t("هل هاتفك جاهز للجيل الخامس؟", "Is your phone 5G-ready?"), 21, INK, true);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button lang = new Button(this);
        lang.setText(ar ? "English" : "العربية");
        lang.setAllCaps(false);
        lang.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            ar = !ar; prefs.edit().putInt("lang", ar ? 1 : 0).apply(); render(); } });
        head.addView(lang);
        root.addView(head);
        root.addView(text(t("فحص سريع على هاتفك، بلا إنترنت وبلا جمع بيانات.",
                "A quick check on your phone. No internet, no data collection."), 13, QUIET, false));

        // ---- verdict ----
        int v = verdict();
        boolean sure = confirmed();
        int col = v == 1 ? GREEN : v == 0 ? RED : AMBER;
        String big = v == 1 ? t("نعم، هاتفك يدعم الجيل الخامس", "Yes, your phone supports 5G")
                : v == 0 ? t("لا، هاتفك لا يدعم الجيل الخامس", "No, your phone does not support 5G")
                : t("لم نتمكن من التأكد", "We could not tell for sure");
        String conf = v == -1 ? t("استخدم الفحص اليدوي في الأسفل.", "Use the manual check below.")
                : sure ? t("الدرجة: مؤكد من الهاتف نفسه.", "Confidence: confirmed by the phone itself.")
                : t("الدرجة: مرجّح، بناءً على نوع المعالج.", "Confidence: likely, based on the chipset.");
        LinearLayout vc = card(col, true);
        vc.addView(text(big, 22, Color.WHITE, true));
        vc.addView(text(conf, 14, Color.WHITE, false));
        if (v == 0) vc.addView(text(t("ستبقى على شبكة 4G حتى بعد إطلاق 5G في العراق.",
                "You will stay on 4G even after 5G launches in Iraq."), 14, Color.WHITE, false));
        root.addView(vc);
        r.append(big).append(" — ").append(conf).append('\n');

        // ---- device ----
        LinearLayout dc = card(CARD, false);
        dc.addView(h(t("جهازك", "Your device")));
        String model = Build.MANUFACTURER + " " + Build.MODEL;
        String chipLine = chip != null ? chip.chip + (chip.g5 == 1 ? t(" — يحتوي مودم 5G", " — has a 5G modem")
                : chip.g5 == 0 ? t(" — مودم 4G فقط", " — 4G-only modem") : t(" — له نسختان 4G و5G", " — sold in 4G and 5G versions"))
                : t("غير موجود في جدولنا", "Not in our table");
        String id = soc.length() > 0 ? soc : (platform.length() > 0 ? platform : hardware);
        row(dc, t("الطراز", "Model"), model);
        row(dc, t("إصدار أندرويد", "Android version"), Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        row(dc, t("المعالج", "Chipset"), id + "\n" + chipLine);
        row(dc, t("قدرات المودم", "Modem capabilities"), modemLine());
        root.addView(dc);
        r.append(t("الطراز: ", "Model: ")).append(model).append('\n')
         .append(t("المعالج: ", "Chipset: ")).append(id).append(" (").append(chipLine.trim()).append(")\n");

        // ---- current network ----
        LinearLayout nc = card(CARD, false);
        nc.addView(h(t("شبكتك الآن", "Your network now")));
        if (netType >= 0) {
            row(nc, t("نوع الشبكة", "Network type"), netName(netType));
            nc.addView(text(t("ملاحظة: شبكة 5G غير المستقلة (NSA) تظهر هنا على أنها 4G، وأيقونة 5G في شريط الحالة هي المرجع حينها.",
                    "Note: non-standalone 5G (NSA) shows here as 4G; the 5G icon in the status bar is the guide in that case."), 12, QUIET, false));
            r.append(t("الشبكة الآن: ", "Network now: ")).append(netName(netType)).append('\n');
        } else {
            nc.addView(text(t("يحتاج التطبيق إذن \"الهاتف\" لقراءة نوع الشبكة فقط. لا يقرأ رقمك ولا مكالماتك.",
                    "The app needs the Phone permission only to read the network type. It does not read your number or calls."), 13, QUIET, false));
            Button gb = button(t("اسمح بقراءة نوع الشبكة", "Allow reading the network type"), BLUE);
            gb.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                if (Build.VERSION.SDK_INT >= 23) requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE}, REQ_PHONE); } });
            nc.addView(gb);
        }
        root.addView(nc);

        // ---- Iraq readiness: bands and SA ----
        LinearLayout ic = card(CARD, false);
        ic.addView(h(t("الجاهزية لشبكات العراق", "Readiness for Iraq's networks")));
        ic.addView(text(t("دعم 5G وحده لا يكفي. يُتوقع أن تعمل شبكات العراق على نطاقين، ويجب أن يدعمهما هاتفك:",
                "5G support alone is not enough. Iraq's networks are expected to use two bands, and your phone must support them:"), 14, INK, false));
        ic.addView(text(t("• n78 (3.5 GHz): السرعة والسعة في المدن. أغلب هواتف 5G تدعمه.",
                "• n78 (3.5 GHz): speed and capacity in cities. Most 5G phones support it."), 14, INK, false));
        ic.addView(text(t("• n28 (700 MHz): التغطية في الأرياف وداخل المباني. دعمه أقل انتشاراً.",
                "• n28 (700 MHz): coverage in rural areas and indoors. Less widely supported."), 14, INK, false));
        ic.addView(text(t("لا يسمح أندرويد للتطبيقات بقراءة النطاقات المدعومة، لذلك افحصها من صفحة مواصفات طرازك:",
                "Android does not let apps read the supported bands, so check them on your model's spec page:"), 13, QUIET, false));
        Button bands = button(t("افحص نطاقات طرازي", "Check my model's bands"), BLUE);
        bands.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            open("https://www.gsmarena.com/results.php3?sQuickSearch=yes&sName=" + Uri.encode(Build.MODEL)); } });
        ic.addView(bands);
        ic.addView(text(t("وضع SA: إذا اعتمد العراق 5G المستقل، فيلزم أن يفعّله صانع هاتفك لبلدك عبر تحديث النظام. أبقِ هاتفك محدّثاً.",
                "SA mode: if Iraq launches standalone 5G, your phone maker must enable it for your country through a system update. Keep your phone updated."), 13, QUIET, false));
        root.addView(ic);

        // ---- manual check ----
        LinearLayout mc = card(CARD, false);
        mc.addView(h(t("فحص يدوي مؤكد", "A definitive manual check")));
        mc.addView(text(t("افتح الإعدادات ← الاتصالات ← شبكات الجوال ← وضع الشبكة. إذا ظهر خيار فيه \"5G\" فهاتفك يدعم الجيل الخامس.",
                "Open Settings → Connections → Mobile networks → Network mode. If an option includes \"5G\", your phone supports 5G."), 14, INK, false));
        Button st = button(t("افتح إعدادات الشبكة", "Open network settings"), BLUE);
        st.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            try { startActivity(new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)); }
            catch (Throwable e) { try { startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); } catch (Throwable ignored) { } } } });
        mc.addView(st);
        root.addView(mc);

        // ---- status in Iraq ----
        LinearLayout sc = card(CARD, false);
        sc.addView(h(t("أين وصل 5G في العراق؟", "Where is 5G in Iraq?")));
        sc.addView(text(t("حتى كانون الأول 2026 لا توجد خدمة 5G تجارية في العراق. أول اتصال تجريبي جرى في 25 تشرين الثاني 2026 في مختبر بجامعة النهرين. إذا كنت ستشتري هاتفاً الآن، فاختر هاتفاً يدعم n78 وn28.",
                "As of December 2026, Iraq has no commercial 5G service. The first test call took place on 25 November 2026 in a laboratory at Al-Nahrain University. If you are buying a phone now, choose one that supports n78 and n28."), 14, INK, false));
        root.addView(sc);

        // ---- actions ----
        report = r.append(t("فحص بتطبيق «هل هاتفك جاهز للجيل الخامس؟»", "Checked with the \"Is your phone 5G-ready?\" app")).toString();
        Button share = button(t("شارك النتيجة", "Share the result"), GREEN);
        share.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, report);
            startActivity(Intent.createChooser(i, t("شارك عبر", "Share via"))); } });
        root.addView(share);
        Button again = button(t("أعد الفحص", "Check again"), QUIET);
        again.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { runChecks(); render(); } });
        root.addView(again);

        root.addView(text(t("النتيجة تقديرية في بعض الحالات، والفحص اليدوي هو المرجع النهائي. إعداد: د. مصطفى صادق لطيف · الإصدار ",
                "Results are estimates in some cases; the manual check is final. By Dr. Mustafa S. Aljumaily · version ") + VERSION,
                11, QUIET, false));
    }

    private String modemLine() {
        StringBuilder s = new StringBuilder();
        if (rafNr != null) s.append(rafNr ? t("النظام يعلن دعم 5G NR", "System reports 5G NR support") : t("النظام لا يعلن دعم 5G", "System reports no 5G"));
        if (Boolean.TRUE.equals(capNrdc)) { if (s.length() > 0) s.append('\n'); s.append(t("يدعم الربط المزدوج 4G+5G (NSA)", "Supports 4G+5G dual connectivity (NSA)")); }
        if (Boolean.TRUE.equals(capSlicing)) { if (s.length() > 0) s.append('\n'); s.append(t("يدعم تقطيع شبكة 5G (SA)", "Supports 5G network slicing (SA)")); }
        if (s.length() == 0) s.append(t("لم يُعلن الهاتف عن قدرات 5G للتطبيقات", "The phone exposes no 5G capability to apps"));
        return s.toString();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == REQ_PHONE) { runChecks(); render(); }
    }

    private void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Throwable ignored) { }
    }

    // ---------- small view helpers ----------
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s); tv.setTextSize(sp); tv.setTextColor(color);
        tv.setLineSpacing(0, 1.15f);
        tv.setTextDirection(ar ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, dp(4), 0, dp(4));
        return tv;
    }

    private TextView h(String s) { TextView tv = text(s, 16, BLUE, true); tv.setPadding(0, 0, 0, dp(6)); return tv; }

    private LinearLayout card(int bg, boolean filled) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg); g.setCornerRadius(dp(14));
        if (!filled) g.setStroke(dp(1), 0xFFDADDE1);
        c.setBackground(g);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        c.setLayoutParams(lp);
        return c;
    }

    private void row(LinearLayout parent, String k, String val) {
        parent.addView(text(k, 12, QUIET, false));
        TextView v = text(val, 15, INK, false);
        v.setPadding(0, 0, 0, dp(8));
        parent.addView(v);
    }

    private Button button(String s, int color) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setTextSize(15);
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(10));
        b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48));
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }
}
