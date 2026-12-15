package com.yulibar.module;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {

    private interface ToggleListener { void onToggle(boolean checked); }

    // ==== State Konfigurasi ====
    private String barStyle = "2row";
    private int barHeight2Row = 46;
    private String batteryStyle = "oneui";
    private String signalStyle = "ios";
    private String clockPos = "top_left";
    private String batteryPos = "top_right";
    private String notifPos = "bottom_left";
    private String speedPos = "top_left";
    private String statusPos = "bottom_right";
    private boolean showSpeed = true;
    private boolean showVpn = true;
    private boolean showBatteryPercent = true;
    private String batteryPercentPos = "right"; // right | left | inside
    private boolean showVolte = true;
    private boolean showCarrier = true;
    private boolean showChargingBolt = true;
    private boolean showChargingAnim = true;

    private String clockStyle = "default";
    private int clockSize = 12;
    private int batteryScale = 85;
    private int batteryTextSize = 12;
    private int speedTextSize = 12;
    private String netText = "5G+";
    private String carrierText = "";
    private String carrierPos = "bottom_right";
    private int carrierTextSize = 11;
    private int netTextSize = 13;
    private int netTextY = 2;
    private String volteText = "voLTE";
    private int volteTextSize = 12;
    private int volteTextY = 1;

    private int padClockX = 8, padClockY = 0;
    private int padBatteryX = 15, padBatteryY = 0;
    private int padNotifX = 5, padNotifY = 0;
    private int padSignalX = 5, padSignalY = 0;

    // ==== Tema ====
    private boolean isDark = true;
    private boolean useWallpaperAccent = true;
    private int lastWallpaperAccent = 0;

    // ==== Opsi ====
    private final String[] BAR_STYLE_VALS = {"2row", "1row"};
    private final String[] BAR_STYLE_NAMES = {"2 Baris (Custom)", "1 Baris (Custom)"};

    private final String[] BATTERY_VALS = {
            "oneui", "ios15", "origami", "smiley",
            "inverter", "faintui", "heart", "circle", "stock17"
    };
    private final String[] BATTERY_NAMES = {
            "One UI 7 (Round Pill)",
            "iOS 15 (Horizontal)",
            "Origami (Folded Capsule)",
            "Smiley (Face Battery)",
            "Battery Inverter (+ -)",
            "FaintUI (Segmented Bars)",
            "Heart (Heart Shape)",
            "Circle",
            "iOS 16 (Horizontal)"
    };

    private final String[] BAT_PERCENT_POS_VALS = {"right", "left", "inside"};
    private final String[] BAT_PERCENT_POS_NAMES = {"Sebelah Kanan Baterai", "Sebelah Kiri Baterai", "Di Dalam Ikon"};

    private final String[] SIGNAL_VALS = {
            "dots",
            "ios",
            "aquarium",
            "daun",
            "dec",
            "deep",
            "dora",
            "equal",
            "faintui",
            "forlorn",
            "gradicon",
            "huawei",
            "inside",
            "nothingdot",
            "odin",
            "pills",
            "rel",
            "roman",
            "round",
            "scroll",
            "stack",
            "zigzag"
    };
    private final String[] SIGNAL_NAMES = {
            "Bulat (Dots)",
            "Kapsul (iOS)",
            "Aquarium Signal",
            "Daun Signal",
            "Dec Signal",
            "Deep Signal",
            "Dora Signal",
            "Equal Signal",
            "FaintUI Signal",
            "Forlorn Signal",
            "Gradicon Signal",
            "Huawei Signal",
            "Inside Signal",
            "NothingDot Signal",
            "Odin Signal",
            "Pills Signal",
            "Rel Signal",
            "Roman Signal",
            "Round Signal",
            "Scroll Signal",
            "Stack Signal",
            "ZigZag Signal"
    };

    private final String[] POS_VALS = {
            "top_left", "top_center", "top_right",
            "bottom_left", "bottom_center", "bottom_right",
            "hide"
    };
    private final String[] POS_NAMES = {
            "Kiri Atas", "Tengah Atas", "Kanan Atas",
            "Kiri Bawah", "Tengah Bawah", "Kanan Bawah",
            "Sembunyikan"
    };

    private final String[] SPEED_POS_VALS = {
            "next_to_clock",
            "top_left", "top_center", "top_right",
            "bottom_left", "bottom_center", "bottom_right",
            "hide"
    };
    private final String[] SPEED_POS_NAMES = {
            "Di Kanan Jam",
            "Kiri Atas", "Tengah Atas", "Kanan Atas",
            "Kiri Bawah", "Tengah Bawah", "Kanan Bawah",
            "Sembunyikan"
    };

    private final String[] CLOCK_STYLE_VALS = {
            "default", "ios", "ios_bold", "ios_italic", "ios_bold_italic",
            "normal", "bold", "italic", "bold_italic", "mono", "serif"
    };
    private final String[] CLOCK_STYLE_NAMES = {
            "Default (Bawaan ROM)", "iOS Medium", "iOS Bold", "iOS Italic", "iOS Bold Italic",
            "Normal", "Bold", "Italic", "Bold Italic", "Monospace", "Serif"
    };

    // ==== Palet Warna ====
    private int colBg, colCard, colCard2, colText, colSub, colAccent, colBorder;

    // ==== Kontrol UI ====
    private Spinner spBarStyle, spBattery, spSignal, spClock, spBatteryPos, spNotif, spSpeedPos, spStatusPos, spClockStyle, spBatteryPercentPos, spCarrierPos;
    private ToggleView swSpeed, swVpn, swBatteryPercent, swVolte, swWallpaperAccent, swChargingBolt, swChargingAnim, swCarrier;
    private EditText etNetText, etVolteText, etCarrierText;

    private SeekBar sbBarHeight, sbClockSize, sbBatteryScale, sbBatteryTextSize;
    private SeekBar sbSpeedTextSize, sbNetTextSize, sbNetTextY, sbVolteTextSize, sbVolteTextY, sbCarrierTextSize;
    private SeekBar sbPadClockX, sbPadClockY, sbPadBatteryX, sbPadBatteryY;
    private SeekBar sbPadNotifX, sbPadNotifY, sbPadSignalX, sbPadSignalY;

    private final Map<SeekBar, Integer> seekMin = new HashMap<>();

    private TextView badgeView, headerTitle, headerSub, btnBack;
    private ScrollView mainScroll;
    private LinearLayout gridContainer;
    private final String[] CATEGORY_NAMES = {
            "Umum", "Jam", "Baterai", "Notifikasi",
            "Sinyal", "Teks 4G", "VoLTE", "Net Speed", "Carrier"
    };
    private LinearLayout[] gridCards = new LinearLayout[9];
    private TextView[] gridCardTitles = new TextView[9];
    private LinearLayout[] panelViews = new LinearLayout[9];
    private int currentCategory = 0;
    private boolean isInDetailView = false;
    private boolean isLoading = false;
    private Object backCallbackObj = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);
        loadThemePref();
        loadConfig();
        applyPalette();
        buildUi();
        setupBackDispatcher();
    }

    private void setupBackDispatcher() {
        if (Build.VERSION.SDK_INT >= 33) {
            OnBackInvokedDispatcher dispatcher = getOnBackInvokedDispatcher();
            OnBackInvokedCallback cb = () -> {
                if (isInDetailView) {
                    showCategoryList();
                } else {
                    finish();
                }
            };
            dispatcher.registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            backCallbackObj = cb;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (useWallpaperAccent) {
            int newAccent = extractWallpaperAccent(isDark);
            if (lastWallpaperAccent != 0 && newAccent != lastWallpaperAccent) {
                applyPalette();
                buildUi();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (isInDetailView) {
            showCategoryList();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (Build.VERSION.SDK_INT >= 33 && backCallbackObj != null) {
            try {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                        (OnBackInvokedCallback) backCallbackObj);
            } catch (Throwable ignored) {}
        }
    }

    private void loadThemePref() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences("yulibar_ui", MODE_PRIVATE);
            isDark = sp.getBoolean("dark_mode", true);
            useWallpaperAccent = sp.getBoolean("use_wallpaper_accent", true);
        } catch (Throwable ignored) {}
    }

    private void saveThemePref() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences("yulibar_ui", MODE_PRIVATE);
            sp.edit()
                    .putBoolean("dark_mode", isDark)
                    .putBoolean("use_wallpaper_accent", useWallpaperAccent)
                    .apply();
        } catch (Throwable ignored) {}
    }

    private int extractWallpaperAccent(boolean dark) {
        int fallback = dark ? Color.parseColor("#3B82F6") : Color.parseColor("#2563EB");
        if (!useWallpaperAccent) return fallback;
        try {
            if (Build.VERSION.SDK_INT >= 27) {
                WallpaperManager wm = WallpaperManager.getInstance(this);
                android.app.WallpaperColors wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                if (wc == null) wc = wm.getWallpaperColors(WallpaperManager.FLAG_LOCK);
                if (wc != null) {
                    int[] candidates = new int[3];
                    int count = 0;
                    if (wc.getPrimaryColor() != null) candidates[count++] = wc.getPrimaryColor().toArgb();
                    if (wc.getSecondaryColor() != null) candidates[count++] = wc.getSecondaryColor().toArgb();
                    if (wc.getTertiaryColor() != null) candidates[count++] = wc.getTertiaryColor().toArgb();

                    int best = fallback;
                    float bestScore = -1f;
                    for (int i = 0; i < count; i++) {
                        float[] hsv = new float[3];
                        Color.colorToHSV(candidates[i], hsv);
                        float score = hsv[1] * 2.0f + (1f - Math.abs(hsv[2] - 0.55f));
                        if (score > bestScore) {
                            bestScore = score;
                            best = candidates[i];
                        }
                    }
                    return adjustAccentForTheme(best, dark);
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    private int adjustAccentForTheme(int color, boolean dark) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.max(hsv[1], 0.45f);
        hsv[1] = Math.min(hsv[1], 0.92f);
        if (dark) {
            hsv[2] = Math.max(hsv[2], 0.72f);
            hsv[2] = Math.min(hsv[2], 0.96f);
        } else {
            hsv[2] = Math.max(hsv[2], 0.42f);
            hsv[2] = Math.min(hsv[2], 0.68f);
        }
        return Color.HSVToColor(hsv);
    }

    private static int mixColor(int base, int overlay, float ratio) {
        float inv = 1f - ratio;
        int r = Math.round(Color.red(base) * inv + Color.red(overlay) * ratio);
        int g = Math.round(Color.green(base) * inv + Color.green(overlay) * ratio);
        int b = Math.round(Color.blue(base) * inv + Color.blue(overlay) * ratio);
        return Color.rgb(
                Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, g)),
                Math.max(0, Math.min(255, b))
        );
    }

    private void applyPalette() {
        int accent = extractWallpaperAccent(isDark);
        lastWallpaperAccent = accent;
        colAccent = accent;

        if (isDark) {
            int baseBg = Color.parseColor("#101318");
            int baseCard = Color.parseColor("#1A1F27");
            int baseCard2 = Color.parseColor("#222833");
            int baseBorder = Color.parseColor("#2C3442");
            if (useWallpaperAccent) {
                colBg = mixColor(baseBg, colAccent, 0.07f);
                colCard = mixColor(baseCard, colAccent, 0.11f);
                colCard2 = mixColor(baseCard2, colAccent, 0.16f);
                colBorder = mixColor(baseBorder, colAccent, 0.28f);
            } else {
                colBg = baseBg;
                colCard = baseCard;
                colCard2 = baseCard2;
                colBorder = baseBorder;
            }
            colText = Color.parseColor("#F1F5F9");
            colSub = Color.parseColor("#94A3B8");
        } else {
            int baseBg = Color.parseColor("#F4F6FA");
            int baseCard = Color.parseColor("#FFFFFF");
            int baseCard2 = Color.parseColor("#EEF2F7");
            int baseBorder = Color.parseColor("#DCE3ED");
            if (useWallpaperAccent) {
                colBg = mixColor(baseBg, colAccent, 0.05f);
                colCard = mixColor(baseCard, colAccent, 0.03f);
                colCard2 = mixColor(baseCard2, colAccent, 0.09f);
                colBorder = mixColor(baseBorder, colAccent, 0.25f);
            } else {
                colBg = baseBg;
                colCard = baseCard;
                colCard2 = baseCard2;
                colBorder = baseBorder;
            }
            colText = Color.parseColor("#0F172A");
            colSub = Color.parseColor("#64748B");
        }
    }

    private void buildUi() {
        seekMin.clear();
        isLoading = true;

        LinearLayout mainRoot = new LinearLayout(this);
        mainRoot.setOrientation(LinearLayout.VERTICAL);
        mainRoot.setBackgroundColor(colBg);
        mainRoot.setFitsSystemWindows(true);
        mainRoot.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = 0, bottom = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets ins = insets.getInsets(WindowInsets.Type.systemBars());
                top = ins.top;
                bottom = ins.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, top, 0, 0);
            int finalBottom = bottom;
            v.post(() -> {
                View bottomBar = v.findViewWithTag("bottom_bar");
                if (bottomBar != null) bottomBar.setPadding(dp(14), dp(10), dp(14), dp(14) + finalBottom);
            });
            return insets;
        });

        // ===== HEADER =====
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(14), dp(14), dp(14), dp(8));

        LinearLayout headerLeft = new LinearLayout(this);
        headerLeft.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        btnBack = new TextView(this);
        btnBack.setText("←");
        btnBack.setTextColor(colAccent);
        btnBack.setTextSize(20);
        btnBack.setTypeface(null, Typeface.BOLD);
        btnBack.setPadding(0, 0, dp(8), dp(2));
        btnBack.setVisibility(View.GONE);
        btnBack.setOnClickListener(v -> showCategoryList());
        titleRow.addView(btnBack);

        headerTitle = new TextView(this);
        headerTitle.setText("YULI-BAR");
        headerTitle.setTextColor(colText);
        headerTitle.setTextSize(20);
        headerTitle.setTypeface(null, Typeface.BOLD);
        headerTitle.setOnClickListener(v -> {
            if (isInDetailView) showCategoryList();
        });
        titleRow.addView(headerTitle);

        headerSub = new TextView(this);
        headerSub.setText("Pilih kategori pengaturan");
        headerSub.setTextColor(colSub);
        headerSub.setTextSize(11);

        headerLeft.addView(titleRow);
        headerLeft.addView(headerSub);

        LinearLayout headerRight = new LinearLayout(this);
        headerRight.setOrientation(LinearLayout.HORIZONTAL);
        headerRight.setGravity(Gravity.CENTER_VERTICAL);

        badgeView = new TextView(this);
        badgeView.setTextColor(colSub);
        badgeView.setTextSize(11);
        badgeView.setPadding(dp(10), dp(5), dp(10), dp(5));
        badgeView.setBackground(roundBg(colCard2, colBorder, 99, 1));
        headerRight.addView(badgeView);

        TextView btnTheme = new TextView(this);
        btnTheme.setText("Tema");
        btnTheme.setTextColor(Color.WHITE);
        btnTheme.setTextSize(11);
        btnTheme.setTypeface(null, Typeface.BOLD);
        btnTheme.setPadding(dp(10), dp(6), dp(10), dp(6));
        btnTheme.setBackground(roundBg(colAccent, colAccent, 10, 0));
        LinearLayout.LayoutParams themeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        themeLp.leftMargin = dp(6);
        btnTheme.setOnClickListener(v -> {
            collectFromUi();
            isDark = !isDark;
            saveThemePref();
            applyPalette();
            buildUi();
        });
        headerRight.addView(btnTheme, themeLp);

        header.addView(headerLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(headerRight);
        mainRoot.addView(header);

        // ===== SCROLL CONTENT =====
        mainScroll = new ScrollView(this);
        mainScroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(4), dp(14), dp(16));
        mainScroll.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mainRoot.addView(mainScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ===== CATEGORY GRID CONTAINER (Hanya tampil di halaman depan) =====
        gridContainer = new LinearLayout(this);
        gridContainer.setOrientation(LinearLayout.VERTICAL);

        for (int rowIdx = 0; rowIdx < 5; rowIdx++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(10);

            for (int colIdx = 0; colIdx < 2; colIdx++) {
                final int catIdx = rowIdx * 2 + colIdx;
                if (catIdx >= CATEGORY_NAMES.length) continue;
                LinearLayout card = new LinearLayout(this);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(dp(14), dp(16), dp(14), dp(16));
                TextView tv = new TextView(this);
                tv.setText(CATEGORY_NAMES[catIdx]);
                tv.setTextSize(14);
                tv.setTypeface(null, Typeface.BOLD);
                card.addView(tv);

                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (colIdx == 0) clp.rightMargin = dp(6);
                else clp.leftMargin = dp(6);

                card.setOnClickListener(v -> switchCategory(catIdx));
                row.addView(card, clp);
                gridCards[catIdx] = card;
                gridCardTitles[catIdx] = tv;
            }
            gridContainer.addView(row, rowLp);
        }
        content.addView(gridContainer);

        // ===== PANEL CONTAINERS =====
        // 0: UMUM
        LinearLayout p0 = new LinearLayout(this);
        p0.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardBar = makeCard("Gaya Status Bar");
        spBarStyle = addSpinnerRow(cardBar, "Mode Bar", BAR_STYLE_NAMES, BAR_STYLE_VALS, barStyle);
        sbBarHeight = addSliderRow(cardBar, "Tinggi Status Bar (2 Baris)", 40, 90, barHeight2Row, "dp");
        p0.addView(cardBar);

        LinearLayout cardTheme = makeCard("Tema & Aksen");
        swWallpaperAccent = addToggleRow(cardTheme, "Aksen Mengikuti Warna Wallpaper", useWallpaperAccent);
        p0.addView(cardTheme);

        // 1: JAM
        LinearLayout p1 = new LinearLayout(this);
        p1.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardClock = makeCard("Pengaturan Jam");
        spClockStyle = addSpinnerRow(cardClock, "Gaya Font", CLOCK_STYLE_NAMES, CLOCK_STYLE_VALS, clockStyle);
        sbClockSize = addSliderRow(cardClock, "Ukuran Jam", 10, 34, clockSize, "sp");
        spClock = addSpinnerRow(cardClock, "Posisi Jam", POS_NAMES, POS_VALS, clockPos);
        sbPadClockX = addSliderRow(cardClock, "Padding Kiri/Kanan Jam", 0, 40, padClockX, "dp");
        sbPadClockY = addSliderRow(cardClock, "Padding Atas/Bawah Jam", 0, 30, padClockY, "dp");
        p1.addView(cardClock);

        // 2: BATERAI
        LinearLayout p2 = new LinearLayout(this);
        p2.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardBat = makeCard("Pengaturan Baterai");
        spBattery = addSpinnerRow(cardBat, "Gaya Baterai", BATTERY_NAMES, BATTERY_VALS, batteryStyle);
        sbBatteryScale = addSliderRow(cardBat, "Skala Ikon Baterai", 50, 160, batteryScale, "%");
        swBatteryPercent = addToggleRow(cardBat, "Tampilkan Persentase Baterai", showBatteryPercent);
        swChargingBolt = addToggleRow(cardBat, "Tampilkan Ikon Petir saat Charging", showChargingBolt);
        swChargingAnim = addToggleRow(cardBat, "Animasi Charging Baterai", showChargingAnim);
        spBatteryPercentPos = addSpinnerRow(cardBat, "Posisi Persentase Baterai", BAT_PERCENT_POS_NAMES, BAT_PERCENT_POS_VALS, batteryPercentPos);
        sbBatteryTextSize = addSliderRow(cardBat, "Ukuran Teks Persentase", 8, 28, batteryTextSize, "sp");
        spBatteryPos = addSpinnerRow(cardBat, "Posisi Grup Baterai", POS_NAMES, POS_VALS, batteryPos);
        sbPadBatteryX = addSliderRow(cardBat, "Padding Kiri/Kanan Baterai", 0, 40, padBatteryX, "dp");
        sbPadBatteryY = addSliderRow(cardBat, "Padding Atas/Bawah Baterai", 0, 30, padBatteryY, "dp");
        p2.addView(cardBat);

        // 3: NOTIFIKASI
        LinearLayout p3 = new LinearLayout(this);
        p3.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardNotif = makeCard("Pengaturan Notifikasi");
        spNotif = addSpinnerRow(cardNotif, "Posisi Ikon Notifikasi", POS_NAMES, POS_VALS, notifPos);
        sbPadNotifX = addSliderRow(cardNotif, "Padding Kiri/Kanan Notif", 0, 40, padNotifX, "dp");
        sbPadNotifY = addSliderRow(cardNotif, "Padding Atas/Bawah Notif", 0, 30, padNotifY, "dp");
        p3.addView(cardNotif);

        // 4: SINYAL
        LinearLayout p4 = new LinearLayout(this);
        p4.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardSig = makeCard("Pengaturan Sinyal & Status Ikon");
        spSignal = addSpinnerRow(cardSig, "Gaya Sinyal", SIGNAL_NAMES, SIGNAL_VALS, signalStyle);
        spStatusPos = addSpinnerRow(cardSig, "Posisi Status Ikon (Sinyal/4G/VPN)", POS_NAMES, POS_VALS, statusPos);
        swVpn = addToggleRow(cardSig, "Tampilkan Ikon VPN saat aktif", showVpn);
        sbPadSignalX = addSliderRow(cardSig, "Padding Kiri/Kanan Status", 0, 40, padSignalX, "dp");
        sbPadSignalY = addSliderRow(cardSig, "Padding Atas/Bawah Status", 0, 30, padSignalY, "dp");
        p4.addView(cardSig);

        // 5: TEKS 4G
        LinearLayout p5 = new LinearLayout(this);
        p5.setOrientation(LinearLayout.VERTICAL);
        LinearLayout card4g = makeCard("Teks 4G / 5G");
        etNetText = addEditRow(card4g, "Teks Custom", netText);
        sbNetTextSize = addSliderRow(card4g, "Ukuran Teks 4G", 5, 18, netTextSize, "sp");
        sbNetTextY = addSliderRow(card4g, "Offset Atas/Bawah Teks 4G", -5, 5, netTextY, "dp");
        p5.addView(card4g);

        // 6: VOLTE
        LinearLayout p6 = new LinearLayout(this);
        p6.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardVolte = makeCard("Pengaturan VoLTE");
        swVolte = addToggleRow(cardVolte, "Tampilkan Ikon VoLTE", showVolte);
        etVolteText = addEditRow(cardVolte, "Teks Custom", volteText);
        sbVolteTextSize = addSliderRow(cardVolte, "Ukuran Teks VoLTE", 5, 18, volteTextSize, "sp");
        sbVolteTextY = addSliderRow(cardVolte, "Offset Atas/Bawah Teks VoLTE", -5, 5, volteTextY, "dp");
        p6.addView(cardVolte);

        // 7: KECEPATAN
        LinearLayout p7 = new LinearLayout(this);
        p7.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardSpeed = makeCard("Net Speed");
        swSpeed = addToggleRow(cardSpeed, "Tampilkan Kecepatan Internet (KB/s)", showSpeed);
        sbSpeedTextSize = addSliderRow(cardSpeed, "Ukuran Teks Kecepatan", 8, 24, speedTextSize, "sp");
        spSpeedPos = addSpinnerRow(cardSpeed, "Posisi Kecepatan Internet", SPEED_POS_NAMES, SPEED_POS_VALS, speedPos);
        p7.addView(cardSpeed);

        // 8: CARRIER
        LinearLayout p8 = new LinearLayout(this);
        p8.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cardCarrier = makeCard("Pengaturan Carrier Label");
        swCarrier = addToggleRow(cardCarrier, "Tampilkan Nama Operator (Carrier)", showCarrier);
        etCarrierText = addEditRow(cardCarrier, "Teks Operator (Carrier)", carrierText);
        sbCarrierTextSize = addSliderRow(cardCarrier, "Ukuran Teks Operator", 6, 18, carrierTextSize, "sp");
        spCarrierPos = addSpinnerRow(cardCarrier, "Posisi Carrier", POS_NAMES, POS_VALS, carrierPos);
        p8.addView(cardCarrier);

        panelViews[0] = p0;
        panelViews[1] = p1;
        panelViews[2] = p2;
        panelViews[3] = p3;
        panelViews[4] = p4;
        panelViews[5] = p5;
        panelViews[6] = p6;
        panelViews[7] = p7;
        panelViews[8] = p8;

        for (int i = 0; i < 9; i++) {
            panelViews[i].setVisibility(View.GONE);
            content.addView(panelViews[i]);
        }

        // ===== BOTTOM ACTION BAR =====
        View dividerBottom = new View(this);
        dividerBottom.setBackgroundColor(colBorder);
        mainRoot.addView(dividerBottom, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setTag("bottom_bar");
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setPadding(dp(14), dp(10), dp(14), dp(14));
        bottomBar.setBackgroundColor(colBg);

        TextView btnSave = new TextView(this);
        btnSave.setText("Simpan & Terapkan");
        btnSave.setTextColor(Color.WHITE);
        btnSave.setTextSize(14);
        btnSave.setTypeface(null, Typeface.BOLD);
        btnSave.setGravity(Gravity.CENTER);
        btnSave.setPadding(0, dp(13), 0, dp(13));
        btnSave.setBackground(roundBg(colAccent, colAccent, 12, 0));
        btnSave.setOnClickListener(v -> {
            collectFromUi();
            saveConfig();
            Toast.makeText(this, "Konfigurasi disimpan & diterapkan!", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2f);
        saveLp.rightMargin = dp(10);

        TextView btnReset = new TextView(this);
        btnReset.setText("Reset");
        btnReset.setTextColor(colText);
        btnReset.setTextSize(13);
        btnReset.setTypeface(null, Typeface.BOLD);
        btnReset.setGravity(Gravity.CENTER);
        btnReset.setPadding(0, dp(13), 0, dp(13));
        btnReset.setBackground(roundBg(colCard2, colBorder, 12, 1));
        btnReset.setOnClickListener(v -> {
            resetDefaults();
            buildUi();
            saveConfig();
            Toast.makeText(this, "Dikembalikan ke default", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);

        bottomBar.addView(btnSave, saveLp);
        bottomBar.addView(btnReset, resetLp);
        mainRoot.addView(bottomBar);

        setContentView(mainRoot);
        try {
            Window w = getWindow();
            if (Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController ctrl = w.getInsetsController();
                if (ctrl != null) {
                    boolean light = !isDark;
                    ctrl.setSystemBarsAppearance(
                            light ? android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS : 0,
                            android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    );
                }
            } else {
                View decor = w.getDecorView();
                int flags = decor.getSystemUiVisibility();
                if (!isDark) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                else flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                decor.setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {}

        wireListeners();
        if (isInDetailView) {
            applyDetailState(currentCategory);
        } else {
            showCategoryList();
        }
        updateBadge();
        isLoading = false;
    }

    private void showCategoryList() {
        isInDetailView = false;
        if (gridContainer != null) gridContainer.setVisibility(View.VISIBLE);
        for (int i = 0; i < 9; i++) {
            if (panelViews[i] != null) panelViews[i].setVisibility(View.GONE);
            if (gridCards[i] != null) {
                gridCards[i].setBackground(roundBg(colCard, colBorder, 14, 1));
                gridCardTitles[i].setTextColor(colText);
            }
        }
        if (headerTitle != null) headerTitle.setText("YULI-BAR");
        if (headerSub != null) headerSub.setText("Pilih kategori pengaturan");
        if (btnBack != null) btnBack.setVisibility(View.GONE);
        if (mainScroll != null) mainScroll.scrollTo(0, 0);
        updateBadge();
    }

    private void switchCategory(int idx) {
        isInDetailView = true;
        applyDetailState(idx);
    }

    private void applyDetailState(int idx) {
        currentCategory = idx;
        if (gridContainer != null) gridContainer.setVisibility(View.GONE);
        for (int i = 0; i < 9; i++) {
            if (panelViews[i] != null) {
                panelViews[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            }
            if (gridCards[i] != null) {
                boolean active = (i == idx);
                gridCards[i].setBackground(roundBg(
                        active ? colAccent : colCard,
                        active ? colAccent : colBorder,
                        14, 1
                ));
                gridCardTitles[i].setTextColor(active ? Color.WHITE : colText);
            }
        }
        if (headerTitle != null) headerTitle.setText(CATEGORY_NAMES[idx]);
        if (headerSub != null) headerSub.setText("Pengaturan " + CATEGORY_NAMES[idx]);
        if (btnBack != null) btnBack.setVisibility(View.VISIBLE);
        if (mainScroll != null) mainScroll.scrollTo(0, 0);
        updateBadge();
    }

    private void wireListeners() {
        spBarStyle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                barStyle = BAR_STYLE_VALS[pos]; updateBadge();
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spBattery.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                batteryStyle = BATTERY_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spBatteryPercentPos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                batteryPercentPos = BAT_PERCENT_POS_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spSignal.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                signalStyle = SIGNAL_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spClock.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                clockPos = POS_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spBatteryPos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                batteryPos = POS_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spNotif.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                notifPos = POS_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spSpeedPos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                speedPos = SPEED_POS_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spStatusPos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                statusPos = POS_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spCarrierPos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                carrierPos = POS_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        spClockStyle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                clockStyle = CLOCK_STYLE_VALS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        swBatteryPercent.setOnChange(v -> showBatteryPercent = v);
        if (swCarrier != null) swCarrier.setOnChange(v -> showCarrier = v);
        if (swChargingBolt != null) swChargingBolt.setOnChange(v -> showChargingBolt = v);
        if (swChargingAnim != null) swChargingAnim.setOnChange(v -> showChargingAnim = v);
        swVolte.setOnChange(v -> showVolte = v);
        swSpeed.setOnChange(v -> showSpeed = v);
        swVpn.setOnChange(v -> showVpn = v);
        swWallpaperAccent.setOnChange(v -> {
            useWallpaperAccent = v;
            saveThemePref();
            collectFromUi();
            applyPalette();
            buildUi();
        });

        etNetText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                netText = s.toString().trim();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        etCarrierText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                carrierText = s.toString().trim();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        etVolteText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                volteText = s.toString().trim();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void updateBadge() {
        try {
            int h = "1row".equals(barStyle) ? 30 : Math.max(36, Math.min(96, barHeight2Row));
            if (badgeView != null) {
                badgeView.setText(("1row".equals(barStyle) ? "1 Baris" : "2 Baris") + " • " + h + "dp");
            }
        } catch (Throwable ignored) {}
    }

    private LinearLayout makeCard(String titleText) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBg(colCard, colBorder, 16, 1));
        card.setPadding(dp(14), dp(14), dp(14), dp(8));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText(titleText.toUpperCase());
        title.setTextColor(colAccent);
        title.setTextSize(11);
        title.setTypeface(null, Typeface.BOLD);
        title.setLetterSpacing(0.04f);
        title.setPadding(0, 0, 0, dp(8));
        card.addView(title);

        return card;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(colBorder);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        v.setLayoutParams(lp);
        return v;
    }

    private Spinner addSpinnerRow(LinearLayout card, String label, String[] names, String[] vals, String current) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(colText);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names) {
            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                TextView v = (TextView) super.getView(pos, cv, parent);
                v.setTextColor(colText);
                v.setTextSize(12);
                v.setSingleLine(true);
                return v;
            }
            @Override
            public View getDropDownView(int pos, View cv, ViewGroup parent) {
                TextView v = (TextView) super.getDropDownView(pos, cv, parent);
                v.setTextColor(colText);
                v.setTextSize(13);
                v.setBackgroundColor(colCard2);
                v.setPadding(dp(10), dp(8), dp(10), dp(8));
                return v;
            }
        };
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setSelection(indexOf(vals, current, 0));
        sp.setBackground(roundBg(colCard2, colBorder, 10, 1));
        sp.setPadding(dp(8), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(dp(165), ViewGroup.LayoutParams.WRAP_CONTENT);
        row.addView(sp, spLp);

        card.addView(row);
        card.addView(divider());
        return sp;
    }

    private EditText addEditRow(LinearLayout card, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(colText);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        EditText et = new EditText(this);
        et.setText(value);
        et.setTextColor(colText);
        et.setTextSize(12);
        et.setSingleLine(true);
        et.setGravity(Gravity.CENTER);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setBackground(roundBg(colCard2, colBorder, 10, 1));
        et.setPadding(dp(8), dp(6), dp(8), dp(6));
        row.addView(et, new LinearLayout.LayoutParams(dp(120), ViewGroup.LayoutParams.WRAP_CONTENT));

        card.addView(row);
        card.addView(divider());
        return et;
    }

    private ToggleView addToggleRow(LinearLayout card, String label, boolean checked) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        ToggleView sw = new ToggleView(this, checked, colCard2, colAccent, colBorder, colSub);
        row.addView(sw, new LinearLayout.LayoutParams(dp(38), dp(22)));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(colText);
        tv.setTextSize(13);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = dp(10);
        row.addView(tv, tlp);

        card.addView(row);
        card.addView(divider());
        return sw;
    }

    private SeekBar addSliderRow(LinearLayout card, String label, int min, int max, int def, String unit) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(9), 0, dp(6));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextColor(colText);
        tvLabel.setTextSize(12);
        head.addView(tvLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVal = new TextView(this);
        tvVal.setText(def + unit);
        tvVal.setTextColor(colAccent);
        tvVal.setTextSize(12);
        tvVal.setTypeface(null, Typeface.BOLD);
        head.addView(tvVal);

        box.addView(head);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(def - min);
        sb.setProgressTintList(ColorStateList.valueOf(colAccent));
        sb.setThumbTintList(ColorStateList.valueOf(colAccent));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(colCard2));
        seekMin.put(sb, min);

        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int actual = progress + min;
                tvVal.setText((actual > 0 && min < 0 ? "+" : "") + actual + unit);
                if (!isLoading) { collectFromUi(); updateBadge(); }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        box.addView(sb, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(box);
        card.addView(divider());
        return sb;
    }

    private GradientDrawable roundBg(int fill, int stroke, float radiusDp, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) g.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return g;
    }

    private int val(SeekBar sb) {
        Integer m = seekMin.get(sb);
        return sb.getProgress() + (m != null ? m : 0);
    }

    private void collectFromUi() {
        if (spBarStyle == null) return;
        barStyle = BAR_STYLE_VALS[spBarStyle.getSelectedItemPosition()];
        barHeight2Row = val(sbBarHeight);
        batteryStyle = BATTERY_VALS[spBattery.getSelectedItemPosition()];
        batteryPercentPos = BAT_PERCENT_POS_VALS[spBatteryPercentPos.getSelectedItemPosition()];
        signalStyle = SIGNAL_VALS[spSignal.getSelectedItemPosition()];
        clockPos = POS_VALS[spClock.getSelectedItemPosition()];
        batteryPos = POS_VALS[spBatteryPos.getSelectedItemPosition()];
        notifPos = POS_VALS[spNotif.getSelectedItemPosition()];
        speedPos = SPEED_POS_VALS[spSpeedPos.getSelectedItemPosition()];
        statusPos = POS_VALS[spStatusPos.getSelectedItemPosition()];
        if (spCarrierPos != null) carrierPos = POS_VALS[spCarrierPos.getSelectedItemPosition()];
        clockStyle = CLOCK_STYLE_VALS[spClockStyle.getSelectedItemPosition()];

        clockSize = val(sbClockSize);
        batteryScale = val(sbBatteryScale);
        batteryTextSize = val(sbBatteryTextSize);
        speedTextSize = val(sbSpeedTextSize);
        netText = etNetText.getText().toString().trim();
        carrierText = etCarrierText != null ? etCarrierText.getText().toString().trim() : carrierText;
        carrierTextSize = sbCarrierTextSize != null ? val(sbCarrierTextSize) : carrierTextSize;
        carrierText = etCarrierText != null ? etCarrierText.getText().toString().trim() : carrierText;
        carrierTextSize = sbCarrierTextSize != null ? val(sbCarrierTextSize) : carrierTextSize;
        netTextSize = val(sbNetTextSize);
        netTextY = val(sbNetTextY);
        volteText = etVolteText.getText().toString().trim();
        volteTextSize = val(sbVolteTextSize);
        volteTextY = val(sbVolteTextY);

        padClockX = val(sbPadClockX);
        padClockY = val(sbPadClockY);
        padBatteryX = val(sbPadBatteryX);
        padBatteryY = val(sbPadBatteryY);
        padNotifX = val(sbPadNotifX);
        padNotifY = val(sbPadNotifY);
        padSignalX = val(sbPadSignalX);
        padSignalY = val(sbPadSignalY);

        showSpeed = swSpeed.isChecked;
        showVpn = swVpn.isChecked;
        showBatteryPercent = swBatteryPercent.isChecked;
        if (swCarrier != null) showCarrier = swCarrier.isChecked;
        if (swChargingBolt != null) showChargingBolt = swChargingBolt.isChecked;
        if (swChargingAnim != null) showChargingAnim = swChargingAnim.isChecked;
        showVolte = swVolte.isChecked;
        if (swWallpaperAccent != null) useWallpaperAccent = swWallpaperAccent.isChecked;
    }

    private void resetDefaults() {
        barStyle = "2row";
        barHeight2Row = 46;
        batteryStyle = "oneui";
        batteryPercentPos = "right";
        signalStyle = "ios";
        clockPos = "top_left";
        batteryPos = "top_right";
        notifPos = "bottom_left";
        speedPos = "top_left";
        statusPos = "bottom_right";
        showSpeed = true;
        showVpn = true;
        showBatteryPercent = true;
        showVolte = true;
        clockStyle = "default";
        clockSize = 12;
        batteryScale = 85;
        batteryTextSize = 12;
        speedTextSize = 12;
        netText = "5G+";
        netTextSize = 13;
        netTextY = 2;
        volteText = "voLTE";
        volteTextSize = 12;
        volteTextY = 1;
        padClockX = 8; padClockY = 0;
        padBatteryX = 15; padBatteryY = 0;
        padNotifX = 5; padNotifY = 0;
        padSignalX = 5; padSignalY = 0;
    }

    private void loadConfig() {
        try {
            Bundle b = getContentResolver().call(ConfigProvider.URI_CONFIG, "get", null, null);
            if (b != null) {
                barStyle = b.getString("bar_style", "2row");
                barHeight2Row = b.getInt("bar_height_2row", 46);
                batteryStyle = b.getString("battery_style", "oneui");
                batteryPercentPos = b.getString("battery_percent_pos", "right");
                signalStyle = b.getString("signal_style", "ios");
                clockPos = b.getString("clock_pos", "top_left");
                batteryPos = b.getString("battery_pos", "top_right");
                notifPos = b.getString("notif_pos", "bottom_left");
                speedPos = b.getString("speed_pos", "top_left");
                statusPos = b.getString("status_pos", "bottom_right");
                showSpeed = b.getBoolean("show_speed", true);
                showVpn = b.getBoolean("show_vpn", true);
                showBatteryPercent = b.getBoolean("show_battery_percent", true);
                showCarrier = b.getBoolean("show_carrier", true);
                showChargingBolt = b.getBoolean("show_charging_bolt", true);
                showChargingAnim = b.getBoolean("show_charging_anim", true);
                showVolte = b.getBoolean("show_volte", true);

                clockStyle = b.getString("clock_style", "default");
                clockSize = b.getInt("clock_size", 12);
                batteryScale = b.getInt("battery_scale", 85);
                batteryTextSize = b.getInt("battery_text_size", 12);
                speedTextSize = b.getInt("speed_text_size", 12);
                netText = b.getString("net_text", "5G+");
                carrierText = b.getString("carrier_text", "");
                carrierPos = b.getString("carrier_pos", "bottom_right");
                carrierTextSize = b.getInt("carrier_text_size", 11);
                netTextSize = b.getInt("net_text_size", 13);
                netTextY = b.getInt("net_text_y", 2);
                volteText = b.getString("volte_text", "voLTE");
                volteTextSize = b.getInt("volte_text_size", 12);
                volteTextY = b.getInt("volte_text_y", 1);

                padClockX = b.getInt("pad_clock_x", 8);
                padClockY = b.getInt("pad_clock_y", 0);
                padBatteryX = b.getInt("pad_battery_x", 15);
                padBatteryY = b.getInt("pad_battery_y", 0);
                padNotifX = b.getInt("pad_notif_x", 5);
                padNotifY = b.getInt("pad_notif_y", 0);
                padSignalX = b.getInt("pad_signal_x", 5);
                padSignalY = b.getInt("pad_signal_y", 0);
            }
        } catch (Throwable ignored) {}
    }

    private void saveConfig() {
        Bundle b = new Bundle();
        b.putString("bar_style", barStyle);
        b.putInt("bar_height_2row", barHeight2Row);
        b.putString("battery_style", batteryStyle);
        b.putString("battery_percent_pos", batteryPercentPos);
        b.putString("signal_style", signalStyle);
        b.putString("clock_pos", clockPos);
        b.putString("battery_pos", batteryPos);
        b.putString("notif_pos", notifPos);
        b.putString("speed_pos", speedPos);
        b.putString("status_pos", statusPos);
        b.putBoolean("show_speed", showSpeed);
        b.putBoolean("show_vpn", showVpn);
        b.putBoolean("show_battery_percent", showBatteryPercent);
        b.putBoolean("show_carrier", showCarrier);
        b.putBoolean("show_charging_bolt", showChargingBolt);
        b.putBoolean("show_charging_anim", showChargingAnim);
        b.putBoolean("show_volte", showVolte);

        b.putString("clock_style", clockStyle);
        b.putInt("clock_size", clockSize);
        b.putInt("battery_scale", batteryScale);
        b.putInt("battery_text_size", batteryTextSize);
        b.putInt("speed_text_size", speedTextSize);
        b.putString("net_text", netText);
        b.putString("carrier_text", carrierText);
        b.putString("carrier_pos", carrierPos);
        b.putInt("carrier_text_size", carrierTextSize);
        b.putInt("net_text_size", netTextSize);
        b.putInt("net_text_y", netTextY);
        b.putString("volte_text", volteText);
        b.putInt("volte_text_size", volteTextSize);
        b.putInt("volte_text_y", volteTextY);

        b.putInt("pad_clock_x", padClockX);
        b.putInt("pad_clock_y", padClockY);
        b.putInt("pad_battery_x", padBatteryX);
        b.putInt("pad_battery_y", padBatteryY);
        b.putInt("pad_notif_x", padNotifX);
        b.putInt("pad_notif_y", padNotifY);
        b.putInt("pad_signal_x", padSignalX);
        b.putInt("pad_signal_y", padSignalY);

        try {
            getContentResolver().call(ConfigProvider.URI_CONFIG, "set", null, b);
        } catch (Throwable ignored) {}
    }

    private int indexOf(String[] vals, String target, int def) {
        for (int i = 0; i < vals.length; i++) {
            if (vals[i].equals(target)) return i;
        }
        return def;
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private class ToggleView extends FrameLayout {
        boolean isChecked;
        private final View thumb;
        private final int colOff, colOn, colBorder, colThumbOff;
        private ToggleListener onChange;

        ToggleView(Context c, boolean checked, int colOff, int colOn, int colBorder, int colThumbOff) {
            super(c);
            this.isChecked = checked;
            this.colOff = colOff;
            this.colOn = colOn;
            this.colBorder = colBorder;
            this.colThumbOff = colThumbOff;

            thumb = new View(c);
            addView(thumb);

            setOnClickListener(v -> {
                isChecked = !isChecked;
                updateVisual();
                if (onChange != null) onChange.onToggle(isChecked);
            });
            updateVisual();
        }

        void setOnChange(ToggleListener r) { this.onChange = r; }

        private void updateVisual() {
            setBackground(roundBg(isChecked ? colOn : colOff, isChecked ? colOn : colBorder, 99, 1));
            thumb.setBackground(roundBg(isChecked ? Color.WHITE : colThumbOff, Color.TRANSPARENT, 99, 0));
            post(this::layoutThumb);
        }

        private void layoutThumb() {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            int thumbSize = h - dp(6);
            int left = isChecked ? w - thumbSize - dp(3) : dp(3);
            int top = dp(3);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(thumbSize, thumbSize);
            lp.leftMargin = left;
            lp.topMargin = top;
            thumb.setLayoutParams(lp);
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            super.onLayout(changed, left, top, right, bottom);
            layoutThumb();
        }
    }
}
