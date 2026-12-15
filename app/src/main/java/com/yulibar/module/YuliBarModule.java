package com.yulibar.module;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.*;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.*;
import android.media.AudioManager;
import android.net.*;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.os.*;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.view.*;
import android.widget.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public final class YuliBarModule extends XposedModule {

    private static final String TAG = "YULI_BAR_DUAL";

    private static boolean observerRegistered = false;
    private static View currentBar;
    private static View origClock;
    private static View origNotif;
    private static Typeface origClockTypeface = null;
    private static Handler syncHandler;
    private static Runnable syncRunnable;

    private static String cfgBarStyle = "2row";
    private static int cfgBarHeight2Row = 46;
    private static String cfgBatteryStyle = "oneui";
    private static String cfgSignalStyle = "ios";
    private static String cfgClockPos = "top_left";
    private static String cfgBatteryPos = "top_right";
    private static String cfgNotifPos = "bottom_left";
    private static String cfgSpeedPos = "top_left";
    private static String cfgStatusPos = "bottom_right";
    private static boolean cfgShowSpeed = true;
    private static boolean cfgShowVpn = true;
    private static boolean cfgShowBatteryPercent = true;
    private static String cfgBatteryPercentPos = "right";
    private static boolean cfgShowVolte = true;
    private static boolean cfgShowCarrier = true;
    private static boolean cfgShowChargingBolt = true;
    private static boolean cfgShowChargingAnim = true;

    private static String cfgClockStyle = "default";
    private static int cfgClockSize = 12;
    private static int cfgBatteryScale = 85;
    private static int cfgBatteryTextSize = 12;
    private static int cfgSpeedTextSize = 12;
    private static String cfgNetText = "5G+";
    private static String cfgCarrierPos = "bottom_right";
    private static String cfgCarrierText = "";
    private static int cfgCarrierTextSize = 11;
    private static int cfgNetTextSize = 13;
    private static int cfgNetTextY = 2;
    private static String cfgVolteText = "voLTE";
    private static int cfgVolteTextSize = 12;
    private static int cfgVolteTextY = 1;

    private static int cfgPadClockX = 8, cfgPadClockY = 0;
    private static int cfgPadBatteryX = 15, cfgPadBatteryY = 0;
    private static int cfgPadNotifX = 5, cfgPadNotifY = 0;
    private static int cfgPadSignalX = 5, cfgPadSignalY = 0;

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        super.onPackageReady(param);
        if (!"com.android.systemui".equals(param.getPackageName())) return;

        try {
            Class<?> cls = param.getClassLoader().loadClass(
                    "com.android.systemui.statusbar.phone.PhoneStatusBarView");

            java.lang.reflect.Method onAttach = cls.getDeclaredMethod("onAttachedToWindow");
            hook(onAttach).intercept(chain -> {
                Object res = chain.proceed();
                try {
                    View bar = (View) chain.getThisObject();
                    currentBar = bar;
                    registerObserver(bar.getContext());
                    loadConfig(bar.getContext());
                    rebuild(bar);
                } catch (Throwable t) {
                    android.util.Log.e(TAG, "Install failed", t);
                }
                return res;
            });

            java.lang.reflect.Method onInsets = cls.getDeclaredMethod(
                    "onApplyWindowInsets", WindowInsets.class);
            hook(onInsets).intercept(chain -> {
                Object res = chain.proceed();
                try { enforceHeight((View) chain.getThisObject()); } catch (Throwable ignored) {}
                return res;
            });

            java.lang.reflect.Method updateHeight = cls.getDeclaredMethod("updateStatusBarHeight");
            hook(updateHeight).intercept(chain -> {
                Object res = chain.proceed();
                try { enforceHeight((View) chain.getThisObject()); } catch (Throwable ignored) {}
                return res;
            });

            java.lang.reflect.Method updateInsets = cls.getDeclaredMethod("updateSafeInsets");
            hook(updateInsets).intercept(chain -> {
                Object res = chain.proceed();
                try { enforceHeight((View) chain.getThisObject()); } catch (Throwable ignored) {}
                return res;
            });

            hookWindowController(param.getClassLoader());
            android.util.Log.i(TAG, "Hook installed");
        } catch (Throwable t) {
            android.util.Log.e(TAG, "Hook failed", t);
        }
    }

    private void registerObserver(Context ctx) {
        if (observerRegistered) return;
        observerRegistered = true;
        try {
            ctx.getContentResolver().registerContentObserver(
                    ConfigProvider.URI_CHANGED, false, new ContentObserver(new Handler(Looper.getMainLooper())) {
                        @Override
                        public void onChange(boolean selfChange) {
                            try {
                                if (currentBar != null) {
                                    loadConfig(currentBar.getContext());
                                    rebuild(currentBar);
                                }
                            } catch (Throwable ignored) {}
                        }
                    });
        } catch (Throwable ignored) {}
    }

    private void loadConfig(Context ctx) {
        try {
            Bundle b = ctx.getContentResolver().call(ConfigProvider.URI_CONFIG, "get", null, null);
            if (b != null) {
                cfgBarStyle = b.getString("bar_style", "2row");
                cfgBarHeight2Row = b.getInt("bar_height_2row", 46);
                cfgBatteryStyle = b.getString("battery_style", "oneui");
                cfgSignalStyle = b.getString("signal_style", "ios");
                cfgClockPos = b.getString("clock_pos", "top_left");
                cfgBatteryPos = b.getString("battery_pos", "top_right");
                cfgNotifPos = b.getString("notif_pos", "bottom_left");
                cfgSpeedPos = b.getString("speed_pos", "top_left");
                cfgStatusPos = b.getString("status_pos", "bottom_right");
                cfgShowSpeed = b.getBoolean("show_speed", true);
                cfgShowVpn = b.getBoolean("show_vpn", true);
                cfgShowBatteryPercent = b.getBoolean("show_battery_percent", true);
                cfgBatteryPercentPos = b.getString("battery_percent_pos", "right");
                cfgShowVolte = b.getBoolean("show_volte", true);
                cfgShowCarrier = b.getBoolean("show_carrier", true);
                cfgShowChargingBolt = b.getBoolean("show_charging_bolt", true);
                cfgShowChargingAnim = b.getBoolean("show_charging_anim", true);

                cfgClockStyle = b.getString("clock_style", "default");
                cfgClockSize = b.getInt("clock_size", 12);
                cfgBatteryScale = b.getInt("battery_scale", 85);
                cfgBatteryTextSize = b.getInt("battery_text_size", 12);
                cfgSpeedTextSize = b.getInt("speed_text_size", 12);
                cfgNetText = b.getString("net_text", "5G+");
                cfgCarrierText = b.getString("carrier_text", "");
                cfgCarrierTextSize = b.getInt("carrier_text_size", 11);
                cfgCarrierPos = b.getString("carrier_pos", "bottom_right");
                cfgShowCarrier = b.getBoolean("show_carrier", true);
                cfgCarrierText = b.getString("carrier_text", "");
                cfgCarrierTextSize = b.getInt("carrier_text_size", 11);
                cfgNetTextSize = b.getInt("net_text_size", 13);
                cfgNetTextY = b.getInt("net_text_y", 2);
                cfgVolteText = b.getString("volte_text", "voLTE");
                cfgVolteTextSize = b.getInt("volte_text_size", 12);
                cfgVolteTextY = b.getInt("volte_text_y", 1);

                cfgPadClockX = b.getInt("pad_clock_x", 8);
                cfgPadClockY = b.getInt("pad_clock_y", 0);
                cfgPadBatteryX = b.getInt("pad_battery_x", 15);
                cfgPadBatteryY = b.getInt("pad_battery_y", 0);
                cfgPadNotifX = b.getInt("pad_notif_x", 5);
                cfgPadNotifY = b.getInt("pad_notif_y", 0);
                cfgPadSignalX = b.getInt("pad_signal_x", 5);
                cfgPadSignalY = b.getInt("pad_signal_y", 0);
            }
        } catch (Throwable ignored) {}
    }

    private static int barTargetHeightDp() {
        return "1row".equals(cfgBarStyle) ? 30 : Math.max(36, Math.min(96, cfgBarHeight2Row));
    }

    private void rebuild(View bar) {
        if (!(bar instanceof ViewGroup)) return;
        try {
            Context ctx = bar.getContext();
            Resources res = ctx.getResources();

            int idClock = res.getIdentifier("clock", "id", "com.android.systemui");
            int idNotif = res.getIdentifier("notification_icon_area", "id", "com.android.systemui");

            if (origClock == null && idClock != 0) {
                origClock = bar.findViewById(idClock);
                if (origClock instanceof TextView) {
                    origClockTypeface = ((TextView) origClock).getTypeface();
                }
            }
            if (origNotif == null && idNotif != 0) origNotif = bar.findViewById(idNotif);

            if (syncHandler != null && syncRunnable != null) {
                syncHandler.removeCallbacks(syncRunnable);
            }

            View oldRoot = bar.findViewWithTag(TAG);
            if (oldRoot != null) {
                stopAllResources(oldRoot);
                detachFromParent(origClock);
                detachFromParent(origNotif);
                detachFromParent(oldRoot);
            }

            int idContents = res.getIdentifier("status_bar_contents", "id", "com.android.systemui");
            int idCentered = res.getIdentifier("centered_area", "id", "com.android.systemui");
            int idLights = res.getIdentifier("notification_lights_out", "id", "com.android.systemui");
            if (idContents != 0) { View v = bar.findViewById(idContents); if (v != null) v.setVisibility(View.GONE); }
            if (idCentered != 0) { View v = bar.findViewById(idCentered); if (v != null) v.setVisibility(View.GONE); }
            if (idLights != 0) { View v = bar.findViewById(idLights); if (v != null) v.setVisibility(View.GONE); }

            enforceHeight(bar);

            bar.post(() -> {
                try {
                    LinearLayout root = new LinearLayout(ctx);
                    root.setTag(TAG);
                    root.setOrientation(LinearLayout.VERTICAL);
                    root.setGravity(Gravity.CENTER_VERTICAL);
                    root.setClipChildren(false);
                    root.setClipToPadding(false);

                    DualRightTop batteryView = new DualRightTop(ctx, cfgBatteryStyle, cfgBatteryScale);
                    SpeedView speedView = new SpeedView(ctx, cfgShowSpeed, cfgSpeedTextSize);
                    StatusGroupView statusView = new StatusGroupView(ctx, cfgSignalStyle, cfgShowVpn);
                    final TextView[] carrierHolder = new TextView[1];
                    if (cfgShowCarrier) {
                        String cText = cfgCarrierText;
                        if (cText == null || cText.isEmpty()) {
                            try {
                                TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
                                if (tm != null) {
                                    cText = tm.getNetworkOperatorName();
                                    if (cText == null || cText.isEmpty()) {
                                        cText = tm.getSimOperatorName();
                                    }
                                    if (cText == null || cText.isEmpty()) {
                                        int subId = SubscriptionManager.getDefaultDataSubscriptionId();
                                        if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                                            TelephonyManager tm2 = tm.createForSubscriptionId(subId);
                                            if (tm2 != null) cText = tm2.getSimOperatorName();
                                        }
                                    }
                                }
                            } catch (Throwable ignored) {}
                            if (cText == null || cText.isEmpty()) {
                                try {
                                    cText = Settings.Global.getString(ctx.getContentResolver(), "operator_name");
                                } catch (Throwable ignored) {}
                            }
                        }
                        android.util.Log.d(TAG, "carrier text=" + cText + " show=" + cfgShowCarrier + " pos=" + cfgCarrierPos);
                        android.util.Log.d(TAG, "carrier text=" + cText + " show=" + cfgShowCarrier + " pos=" + cfgCarrierPos);
                        if (cText != null && !cText.isEmpty()) {
                            carrierHolder[0] = makeText(ctx, cText, cfgCarrierTextSize, false, Color.WHITE);
                            carrierHolder[0].setSingleLine(true);
                            detachFromParent(carrierHolder[0]);
                        }
                    }
                    android.util.Log.d(TAG, "rebuild signalStyle=" + cfgSignalStyle + " batteryStyle=" + cfgBatteryStyle);

                    boolean speedNextToClock = "next_to_clock".equals(cfgSpeedPos);

                    View clockCombined = origClock;
                    if (speedNextToClock) {
                        LinearLayout clockSpeed = new LinearLayout(ctx);
                        clockSpeed.setOrientation(LinearLayout.HORIZONTAL);
                        clockSpeed.setGravity(Gravity.CENTER_VERTICAL);
                        clockSpeed.setClipChildren(false);
                        clockSpeed.setClipToPadding(false);
                        if (origClock != null) {
                            detachFromParent(origClock);
                            if (origClock instanceof TextView) {
                                TextView tv = (TextView) origClock;
                                tv.setTextSize(cfgClockSize);
                                applyClockStyle(tv, cfgClockStyle);
                                tv.setIncludeFontPadding(false);
                                tv.setPadding(0, 0, 0, 0);
                            }
                            clockSpeed.addView(origClock, new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.WRAP_CONTENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT));
                        }
                        if (cfgShowSpeed) {
                            View gapCS = new View(ctx);
                            clockSpeed.addView(gapCS, new LinearLayout.LayoutParams(dp(ctx, 5), 1));
                            clockSpeed.addView(speedView, new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.WRAP_CONTENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT));
                        }
                        clockCombined = clockSpeed;
                    } else {
                        if (origClock instanceof TextView) {
                            TextView tv = (TextView) origClock;
                            tv.setTextSize(cfgClockSize);
                            applyClockStyle(tv, cfgClockStyle);
                            tv.setIncludeFontPadding(false);
                            tv.setPadding(0, 0, 0, 0);
                        }
                    }

                    View statusCombined;
                    if (!speedNextToClock && samePosition(cfgSpeedPos, cfgStatusPos)) {
                        LinearLayout comb = new LinearLayout(ctx);
                        comb.setOrientation(LinearLayout.HORIZONTAL);
                        comb.setGravity(Gravity.CENTER_VERTICAL);
                        comb.setClipChildren(false);
                        comb.setClipToPadding(false);
                        if (cfgShowSpeed) {
                            comb.addView(speedView, new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.WRAP_CONTENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT));
                            View gap = new View(ctx);
                            comb.addView(gap, new LinearLayout.LayoutParams(dp(ctx, 5), 1));
                        }
                        comb.addView(statusView, new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT));
                        statusCombined = comb;
                    } else {
                        statusCombined = statusView;
                    }

                    if ("1row".equals(cfgBarStyle)) {
                        FrameLayout row = makeRowFrame(ctx);
                        LinearLayout leftSlot = makeSlot(ctx);
                        LinearLayout centerSlot = makeSlot(ctx);
                        LinearLayout rightSlot = makeSlot(ctx);

                        addToFrame(row, leftSlot, Gravity.START | Gravity.CENTER_VERTICAL);
                        addToFrame(row, centerSlot, Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
                        addToFrame(row, rightSlot, Gravity.END | Gravity.CENTER_VERTICAL);

                        if (clockCombined != null) {
                            detachFromParent(clockCombined);
                            addToSlot(leftSlot, clockCombined, 0, 0);
                        }
                        if (origNotif != null) {
                            detachFromParent(origNotif);
                            View gapL = new View(ctx);
                            leftSlot.addView(gapL, new LinearLayout.LayoutParams(dp(ctx, 6), 1));
                            addToSlot(leftSlot, origNotif, 0, 0);
                        }

                        if (!speedNextToClock && cfgShowSpeed && !"hide".equals(cfgSpeedPos)) {
                            if ("bottom_right".equals(cfgSpeedPos) || "top_right".equals(cfgSpeedPos)) {
                                addToSlot(rightSlot, speedView, 0, 0);
                                View gap = new View(ctx);
                                rightSlot.addView(gap, new LinearLayout.LayoutParams(dp(ctx, 8), 1));
                            } else if ("bottom_left".equals(cfgSpeedPos) || "top_left".equals(cfgSpeedPos)) {
                                addToSlot(leftSlot, speedView, 0, 0);
                            } else {
                                addToSlot(centerSlot, speedView, 0, 0);
                            }
                        }

                        if (!"hide".equals(cfgStatusPos)) {
                            if ("bottom_left".equals(cfgStatusPos) || "top_left".equals(cfgStatusPos)) {
                                addToSlot(leftSlot, statusView, 0, 0);
                            } else if ("bottom_center".equals(cfgStatusPos) || "top_center".equals(cfgStatusPos)) {
                                addToSlot(centerSlot, statusView, 0, 0);
                            } else {
                                addToSlot(rightSlot, statusView, 0, 0);
                                View gap = new View(ctx);
                                rightSlot.addView(gap, new LinearLayout.LayoutParams(dp(ctx, 8), 1));
                            }
                        }

                        addToSlot(rightSlot, batteryView, 0, 0);
                        if (carrierHolder[0] != null) {
                            if ("top_left".equals(cfgCarrierPos) || "bottom_left".equals(cfgCarrierPos)) {
                                addToSlot(leftSlot, carrierHolder[0], 0, 0);
                            } else if ("top_center".equals(cfgCarrierPos) || "bottom_center".equals(cfgCarrierPos)) {
                                addToSlot(centerSlot, carrierHolder[0], 0, 0);
                            } else {
                                addToSlot(rightSlot, carrierHolder[0], 0, 0);
                            }
                        }

                        root.addView(row, new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.MATCH_PARENT));
                    } else {
                        FrameLayout topFrame = makeRowFrame(ctx);
                        FrameLayout bottomFrame = makeRowFrame(ctx);

                        LinearLayout topLeft = makeSlot(ctx);
                        LinearLayout topCenter = makeSlot(ctx);
                        LinearLayout topRight = makeSlot(ctx);
                        LinearLayout bottomLeft = makeSlot(ctx);
                        LinearLayout bottomCenter = makeSlot(ctx);
                        LinearLayout bottomRight = makeSlot(ctx);

                        addToFrame(topFrame, topLeft, Gravity.START | Gravity.CENTER_VERTICAL);
                        addToFrame(topFrame, topCenter, Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
                        addToFrame(topFrame, topRight, Gravity.END | Gravity.CENTER_VERTICAL);

                        addToFrame(bottomFrame, bottomLeft, Gravity.START | Gravity.CENTER_VERTICAL);
                        addToFrame(bottomFrame, bottomCenter, Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
                        addToFrame(bottomFrame, bottomRight, Gravity.END | Gravity.CENTER_VERTICAL);

                        placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                clockCombined, cfgClockPos, cfgPadClockX, cfgPadClockY);
                        if (!("top_right".equals(cfgCarrierPos) && carrierHolder[0] != null)) {
                            placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                    batteryView, cfgBatteryPos, cfgPadBatteryX, cfgPadBatteryY);
                        }
                        if (!("bottom_left".equals(cfgCarrierPos) && carrierHolder[0] != null)) {
                            placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                    origNotif, cfgNotifPos, cfgPadNotifX, cfgPadNotifY);
                        }
                        if (carrierHolder[0] != null) {
                            detachFromParent(carrierHolder[0]);
                            if ("top_right".equals(cfgCarrierPos)) {
                                // di kiri ikon baterai: gabung carrierView + batteryView dalam satu LinearLayout
                                detachFromParent(batteryView);
                                LinearLayout rightCombo = new LinearLayout(ctx);
                                rightCombo.setOrientation(LinearLayout.HORIZONTAL);
                                rightCombo.setGravity(Gravity.CENTER_VERTICAL);
                                View gap = new View(ctx);
                                rightCombo.addView(carrierHolder[0], new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.WRAP_CONTENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                rightCombo.addView(gap, new LinearLayout.LayoutParams(dp(ctx, 5), 1));
                                rightCombo.addView(batteryView, new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.WRAP_CONTENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                addToSlot(topRight, rightCombo, 0, 0);
                            } else if ("bottom_left".equals(cfgCarrierPos)) {
                                // di kiri ikon notif: gabung carrierView + origNotif
                                detachFromParent(origNotif);
                                LinearLayout leftCombo = new LinearLayout(ctx);
                                leftCombo.setOrientation(LinearLayout.HORIZONTAL);
                                leftCombo.setGravity(Gravity.CENTER_VERTICAL);
                                leftCombo.addView(carrierHolder[0], new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.WRAP_CONTENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT));
                                View gap = new View(ctx);
                                leftCombo.addView(gap, new LinearLayout.LayoutParams(dp(ctx, 5), 1));
                                if (origNotif != null) {
                                    leftCombo.addView(origNotif, new LinearLayout.LayoutParams(
                                            LinearLayout.LayoutParams.WRAP_CONTENT,
                                            LinearLayout.LayoutParams.WRAP_CONTENT));
                                }
                                addToSlot(bottomLeft, leftCombo, 0, 0);
                            } else {
                                placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                        carrierHolder[0], cfgCarrierPos, cfgPadSignalX, cfgPadSignalY);
                            }
                        }

                        if (!speedNextToClock && cfgShowSpeed && !"hide".equals(cfgSpeedPos)) {
                            if (samePosition(cfgSpeedPos, cfgStatusPos) && !"hide".equals(cfgStatusPos)) {
                                placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                        statusCombined, cfgStatusPos, cfgPadSignalX, cfgPadSignalY);
                            } else {
                                placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                        speedView, cfgSpeedPos, cfgPadSignalX, cfgPadSignalY);
                                if (!"hide".equals(cfgStatusPos)) {
                                    placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                            statusView, cfgStatusPos, cfgPadSignalX, cfgPadSignalY);
                                }
                            }
                        } else {
                            if (!"hide".equals(cfgStatusPos)) {
                                placeInSlot(topLeft, topCenter, topRight, bottomLeft, bottomCenter, bottomRight,
                                        statusView, cfgStatusPos, cfgPadSignalX, cfgPadSignalY);
                            }
                        }

                        root.addView(topFrame, new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
                        root.addView(bottomFrame, new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
                    }

                    ((ViewGroup) bar).addView(root, new ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

                    bar.requestLayout();
                    root.requestLayout();

                    syncHandler = new Handler(Looper.getMainLooper());
                    syncRunnable = new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (!root.isAttachedToWindow()) return;
                                int c = Color.WHITE;
                                if (origClock instanceof TextView) {
                                    c = ((TextView) origClock).getCurrentTextColor();
                                }
                                batteryView.setTint(c);
                                speedView.setTint(c);
                                statusView.setTint(c);
                                if (carrierHolder[0] != null) carrierHolder[0].setTextColor(c);
                            } catch (Throwable ignored) {}
                            try {
                                syncHandler.postDelayed(this, 1000);
                            } catch (Throwable ignored) {}
                        }
                    };
                    syncHandler.post(syncRunnable);
                } catch (Throwable ignored) {}
            });
        } catch (Throwable ignored) {}
    }

    private static boolean samePosition(String a, String b) {
        if (a == null || b == null) return false;
        boolean aTop = a.startsWith("top_");
        boolean bTop = b.startsWith("top_");
        boolean aBot = a.startsWith("bottom_");
        boolean bBot = b.startsWith("bottom_");
        if (aTop && bTop) return a.equals(b);
        if (aBot && bBot) return a.equals(b);
        return false;
    }

    private void addToSlot(LinearLayout slot, View view, int padX, int padY) {
        if (view == null) return;
        Context ctx = slot.getContext();
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.setClipChildren(false);
        wrap.setClipToPadding(false);
        wrap.setPadding(dp(ctx, padX), dp(ctx, padY), dp(ctx, padX), dp(ctx, padY));
        wrap.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_VERTICAL));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER_VERTICAL;
        slot.addView(wrap, lp);
    }

    private static void detachFromParent(View v) {
        try {
            if (v != null && v.getParent() instanceof ViewGroup) {
                ((ViewGroup) v.getParent()).removeView(v);
            }
        } catch (Throwable ignored) {}
    }

    private FrameLayout makeRowFrame(Context ctx) {
        FrameLayout f = new FrameLayout(ctx);
        f.setClipChildren(false);
        f.setClipToPadding(false);
        return f;
    }

    private LinearLayout makeSlot(Context ctx) {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setClipChildren(false);
        l.setClipToPadding(false);
        return l;
    }

    private void addToFrame(FrameLayout frame, View child, int gravity) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        lp.gravity = gravity;
        frame.addView(child, lp);
    }

    private void placeInSlot(LinearLayout tl, LinearLayout tc, LinearLayout tr,
                             LinearLayout bl, LinearLayout bc, LinearLayout br,
                             View view, String pos, int padX, int padY) {
        if (view == null || "hide".equals(pos)) return;
        LinearLayout target;
        switch (pos) {
            case "top_left": target = tl; break;
            case "top_center": target = tc; break;
            case "top_right": target = tr; break;
            case "bottom_left": target = bl; break;
            case "bottom_center": target = bc; break;
            case "bottom_right": target = br; break;
            default: return;
        }
        detachFromParent(view);
        addToSlot(target, view, padX, padY);
        target.requestLayout();
        target.invalidate();
    }

    private static void applyClockStyle(TextView tv, String style) {
        if (style == null) style = "default";
        switch (style) {
            case "default":
                if (origClockTypeface != null) tv.setTypeface(origClockTypeface);
                else tv.setTypeface(Typeface.DEFAULT);
                break;
            case "ios":
                tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                break;
            case "ios_bold":
                tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                break;
            case "ios_italic":
                tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.ITALIC));
                break;
            case "ios_bold_italic":
                tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD_ITALIC));
                break;
            case "normal":
                tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)); break;
            case "bold":
                tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD)); break;
            case "italic":
                tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)); break;
            case "bold_italic":
                tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)); break;
            case "mono":
                tv.setTypeface(Typeface.MONOSPACE); break;
            case "serif":
                tv.setTypeface(Typeface.SERIF); break;
            default:
                if (origClockTypeface != null) tv.setTypeface(origClockTypeface);
                else tv.setTypeface(Typeface.DEFAULT);
                break;
        }
    }

    private void stopAllResources(View v) {
        try {
            if (v instanceof StatusGroupView) {
                ((StatusGroupView) v).stop();
            } else if (v instanceof DualRightTop) {
                ((DualRightTop) v).stop();
            } else if (v instanceof SpeedView) {
                ((SpeedView) v).stop();
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    stopAllResources(g.getChildAt(i));
                }
            }
        } catch (Throwable ignored) {}
    }

    private void enforceHeight(View bar) {
        try {
            if (bar == null) return;
            Context ctx = bar.getContext();
            int target = dp(ctx, barTargetHeightDp());
            ViewGroup.LayoutParams lp = bar.getLayoutParams();
            if (lp == null) {
                lp = new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, target);
                bar.setLayoutParams(lp);
            } else if (lp.height != target) {
                lp.height = target;
                bar.setLayoutParams(lp);
            }
            if (bar.getMinimumHeight() != target) bar.setMinimumHeight(target);
            int padH = dp(ctx, 10);
            int padV = "1row".equals(cfgBarStyle) ? dp(ctx, 1) : dp(ctx, 2);
            if (bar.getPaddingLeft() != padH || bar.getPaddingTop() != padV
                    || bar.getPaddingRight() != padH || bar.getPaddingBottom() != padV) {
                bar.setPadding(padH, padV, padH, padV);
            }
            if (bar instanceof ViewGroup) {
                ((ViewGroup) bar).setClipChildren(false);
                ((ViewGroup) bar).setClipToPadding(false);
            }

            ViewParent pWin = bar.getParent();
            while (pWin instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) pWin;
                if (vg.getClass().getSimpleName().endsWith("StatusBarWindowView")) {
                    ViewGroup.LayoutParams wlp = vg.getLayoutParams();
                    if (wlp != null && wlp.height != target) {
                        wlp.height = target;
                        try { vg.setLayoutParams(wlp); } catch (Throwable ignored) {}
                        try {
                            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
                            if (wm != null && vg.isAttachedToWindow()) wm.updateViewLayout(vg, wlp);
                        } catch (Throwable ignored) {}
                    }
                    break;
                }
                pWin = vg.getParent();
            }
        } catch (Throwable ignored) {}
    }

    private void hookWindowController(ClassLoader cl) {
        try {
            Class<?> wc = cl.loadClass(
                    "com.android.systemui.statusbar.window.StatusBarWindowControllerImpl");
            java.lang.reflect.Method refresh = wc.getDeclaredMethod("refreshStatusBarHeight");
            hook(refresh).intercept(chain -> {
                Object res = chain.proceed();
                try { enforceWindowHeight(chain.getThisObject()); } catch (Throwable ignored) {}
                return res;
            });

            Class<?> stateCls = cl.loadClass(
                    "com.android.systemui.statusbar.window.StatusBarWindowControllerImpl$State");
            java.lang.reflect.Method apply = wc.getDeclaredMethod("apply", stateCls);
            hook(apply).intercept(chain -> {
                Object res = chain.proceed();
                try { enforceWindowHeight(chain.getThisObject()); } catch (Throwable ignored) {}
                return res;
            });
        } catch (Throwable ignored) {}
    }

    private void enforceWindowHeight(Object controller) {
        try {
            Class<?> cls = controller.getClass();
            Field fView = cls.getDeclaredField("mStatusBarWindowView");
            fView.setAccessible(true);
            View view = (View) fView.get(controller);
            if (view == null) return;

            int target = dp(view.getContext(), barTargetHeightDp());
            Field fBarH = cls.getDeclaredField("mBarHeight");
            fBarH.setAccessible(true);
            if (fBarH.getInt(controller) != target) fBarH.setInt(controller, target);

            boolean changed = false;
            Field fLpChanged = cls.getDeclaredField("mLpChanged");
            fLpChanged.setAccessible(true);
            WindowManager.LayoutParams lpChanged =
                    (WindowManager.LayoutParams) fLpChanged.get(controller);
            if (lpChanged != null && lpChanged.height != target) {
                lpChanged.height = target;
                changed = true;
            }

            Field fLp = cls.getDeclaredField("mLp");
            fLp.setAccessible(true);
            WindowManager.LayoutParams lp = (WindowManager.LayoutParams) fLp.get(controller);
            if (lp != null && lp.height != target) {
                lp.height = target;
                changed = true;
            }

            if (changed && lp != null) {
                Field fWm = cls.getDeclaredField("mWindowManager");
                fWm.setAccessible(true);
                WindowManager wm = (WindowManager) fWm.get(controller);
                if (wm != null && view.isAttachedToWindow()) {
                    wm.updateViewLayout(view, lp);
                }
            }
        } catch (Throwable ignored) {}
    }

    private static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static TextView makeText(Context c, String s, int sp, boolean bold, int color) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextColor(color);
        v.setTextSize(sp);
        v.setGravity(Gravity.CENTER);
        if (bold) v.setTypeface(null, Typeface.BOLD);
        v.setIncludeFontPadding(false);
        return v;
    }

    private static class SpeedView extends LinearLayout {
        private final TextView speedText;
        private final TextView arrowText;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final boolean showSpeed;
        private long lastRx = 0, lastTx = 0;
        private boolean running = true;

        private final Runnable updater = new Runnable() {
            @Override
            public void run() {
                try {
                    if (!running) return;
                    long rx = TrafficStats.getTotalRxBytes();
                    long tx = TrafficStats.getTotalTxBytes();
                    if (lastRx > 0 && lastTx > 0) {
                        long bytesPerSec = Math.max(0, (rx - lastRx) + (tx - lastTx));
                        if (showSpeed) speedText.setText(formatSpeed(bytesPerSec));
                    }
                    lastRx = rx;
                    lastTx = tx;
                } catch (Throwable ignored) {}
                try {
                    if (running) handler.postDelayed(this, 1000);
                } catch (Throwable ignored) {}
            }
        };

        SpeedView(Context c, boolean showSpeed, int textSizeSp) {
            super(c);
            this.showSpeed = showSpeed;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setClipChildren(false);
            setClipToPadding(false);

            speedText = makeText(c, "0KB/s", textSizeSp, false, Color.WHITE);
            arrowText = makeText(c, "↑↓", textSizeSp + 2, true, Color.WHITE);

            if (showSpeed) {
                addView(speedText);
                View gap = new View(c);
                addView(gap, new LayoutParams(dp(c, 4), 1));
                addView(arrowText);
            }
            handler.post(updater);
        }

        void stop() {
            running = false;
            handler.removeCallbacksAndMessages(null);
        }

        void setTint(int color) {
            try {
                speedText.setTextColor(color);
                arrowText.setTextColor(color);
            } catch (Throwable ignored) {}
        }

        private static String formatSpeed(long bps) {
            if (bps >= 1024 * 1024) {
                String s = String.format(java.util.Locale.US, "%.1fMB/s", bps / 1048576.0);
                return s.replace('.', ',');
            }
            if (bps >= 1024) {
                return String.format(java.util.Locale.US, "%.0fKB/s", bps / 1024.0);
            }
            return bps + "B/s";
        }
    }

    private static class StatusGroupView extends LinearLayout {
        private final SyncedStatusView statusView;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final boolean showVpn;
        private boolean running = true;

        private final Runnable updater = new Runnable() {
            @Override
            public void run() {
                try {
                    if (!running) return;
                    statusView.refreshState(showVpn);
                } catch (Throwable ignored) {}
                try {
                    if (running) handler.postDelayed(this, 1000);
                } catch (Throwable ignored) {}
            }
        };

        StatusGroupView(Context c, String signalStyle, boolean showVpn) {
            super(c);
            this.showVpn = showVpn;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setClipChildren(false);
            setClipToPadding(false);

            statusView = new SyncedStatusView(c, signalStyle);
            addView(statusView, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(c, 17)));
            handler.post(updater);
        }

        void stop() {
            running = false;
            handler.removeCallbacksAndMessages(null);
        }

        void setTint(int color) {
            statusView.setTint(color);
        }
    }

    private static class DualRightTop extends LinearLayout {
        private final TextView percent;
        private final BatteryCustomView batteryView;
        private final ChargingBoltView boltView;
        private final BroadcastReceiver batteryReceiver;

        DualRightTop(Context c, String style, int scalePercent) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setClipChildren(false);
            setClipToPadding(false);

            batteryView = new BatteryCustomView(c, style);
            boltView = new ChargingBoltView(c);
            boltView.setVisibility(View.GONE);
            int baseW = batteryBaseWidthDp(style);
            int baseH = batteryBaseHeightDp(style);
            float scale = Math.max(0.5f, Math.min(1.6f, scalePercent / 100f));
            int bw = Math.round(dp(c, baseW) * scale);
            int bh = Math.round(dp(c, baseH) * scale);

            boolean drawInside = "inside".equals(cfgBatteryPercentPos) && !"stock17".equals(style);
            boolean showExternal = cfgShowBatteryPercent && !drawInside;
            batteryView.setInsidePercent(drawInside, cfgBatteryTextSize);

            percent = makeText(c, "0%", cfgBatteryTextSize, true, Color.WHITE);
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(c, 5);
            lp.rightMargin = dp(c, 5);

            LayoutParams boltLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            boltLp.rightMargin = dp(c, 3);

            if (showExternal && "left".equals(cfgBatteryPercentPos)) {
                addView(boltView, boltLp);
                addView(percent, lp);
                addView(batteryView, new LayoutParams(bw, bh));
            } else {
                addView(batteryView, new LayoutParams(bw, bh));
                if (showExternal) {
                    addView(boltView, boltLp);
                    addView(percent, lp);
                }
            }

            batteryReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    try {
                        int level = intent.getIntExtra("level", 0);
                        int scale = intent.getIntExtra("scale", 100);
                        if (scale > 0) level = level * 100 / scale;
                        percent.setText(level + "%");
                        batteryView.setLevel(level);
                        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                                || status == BatteryManager.BATTERY_STATUS_FULL
                                || plugged != 0;
                        batteryView.setCharging(charging, cfgShowChargingBolt, cfgShowChargingAnim);
                        updatePercentColor(level, charging);
                        boltView.setVisibility((charging && cfgShowChargingBolt) ? View.VISIBLE : View.GONE);
                    } catch (Throwable ignored) {}
                }
            };
            try {
                Intent sticky = c.registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (sticky != null) {
                    int lv = sticky.getIntExtra("level", 0);
                    int sc = sticky.getIntExtra("scale", 100);
                    if (sc > 0) lv = lv * 100 / sc;
                    int st = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                    int pl = sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                    boolean ch = st == BatteryManager.BATTERY_STATUS_CHARGING
                            || st == BatteryManager.BATTERY_STATUS_FULL || pl != 0;
                    batteryView.setLevel(lv);
                    batteryView.setCharging(ch, cfgShowChargingBolt, cfgShowChargingAnim);
                    updatePercentColor(lv, ch);
                    boltView.setVisibility((ch && cfgShowChargingBolt) ? View.VISIBLE : View.GONE);
                    percent.setText(lv + "%");
                }
            } catch (Throwable ignored) {}
        }

        void stop() {
            try { getContext().unregisterReceiver(batteryReceiver); } catch (Throwable ignored) {}
        }

        void setTint(int color) {
            try {
                lastTint = color;
                updatePercentColor(lastLevel, lastCharging);
                batteryView.setTint(color);
                boltView.setTint(color);
            } catch (Throwable ignored) {}
        }

        private int lastTint = Color.WHITE;
        private int lastLevel = 100;
        private boolean lastCharging = false;

        void updatePercentColor(int level, boolean charging) {
            lastLevel = level;
            lastCharging = charging;
            try {
                if (charging) {
                    percent.setTextColor(Color.rgb(34, 197, 94));
                } else if (level <= 20) {
                    percent.setTextColor(Color.rgb(220, 35, 45));
                } else {
                    percent.setTextColor(lastTint);
                }
            } catch (Throwable ignored) {}
        }

        private static int batteryBaseWidthDp(String style) {
            if ("circle".equals(style)) return 20;
            if ("heart".equals(style)) return 22;
            if ("inverter".equals(style)) return 26;
            if ("faintui".equals(style)) return 28;
            if ("oneui".equals(style)) return 30;
            if ("origami".equals(style)) return 28;
            if ("smiley".equals(style)) return 31;
            if ("stock17".equals(style)) return 34;
            return 29;
        }

        private static int batteryBaseHeightDp(String style) {
            if ("circle".equals(style)) return 18;
            if ("heart".equals(style)) return 19;
            if ("inverter".equals(style)) return 19;
            return 18;
        }
    }

    private static class SyncedStatusView extends View {

        private static class Item {
            int type;
            String text;
            float textSizeSp;
            float widthPx;
            float yOffsetDp;

            Item(int type, String text, float textSizeSp, float widthPx, float yOffsetDp) {
                this.type = type;
                this.text = text;
                this.textSizeSp = textSizeSp;
                this.widthPx = widthPx;
                this.yOffsetDp = yOffsetDp;
            }
        }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String signalStyle;
        private int tint = Color.WHITE;

        private boolean btOn = false;
        private boolean vpnOn = false;
        private boolean nfcOn = false;
        private boolean airplane = false;
        private boolean wifiOn = false;
        private boolean alarmOn = false;
        private boolean dndOn = false;
        private boolean silentOn = false;
        private boolean vibrateOn = false;
        private boolean hotspotOn = false;
        private boolean dataSaverOn = false;
        private int signalLevel = 4;
        private String dataNetLabel = null;
        private String volteLabel = null;

        private List<Item> items = new ArrayList<>();

        SyncedStatusView(Context c, String signalStyle) {
            super(c);
            this.signalStyle = signalStyle;
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setColor(tint);
        }

        private static int getDataNetTypeReflect(TelephonyManager tm, int subId) {
            try {
                java.lang.reflect.Method m = TelephonyManager.class.getDeclaredMethod("getDataNetworkType", int.class);
                m.setAccessible(true);
                Object r = m.invoke(tm, subId);
                if (r instanceof Integer) return (Integer) r;
            } catch (Throwable ignored) {}
            try {
                java.lang.reflect.Method m = TelephonyManager.class.getDeclaredMethod("getDataNetworkType");
                m.setAccessible(true);
                Object r = m.invoke(tm);
                if (r instanceof Integer) return (Integer) r;
            } catch (Throwable ignored) {}
            return TelephonyManager.NETWORK_TYPE_UNKNOWN;
        }

        void setTint(int c) {
            tint = c;
            textPaint.setColor(c);
            invalidate();
        }

        void refreshState(boolean checkVpn) {
            try {
                Context ctx = getContext();
                float d = ctx.getResources().getDisplayMetrics().density;
                float sd = ctx.getResources().getDisplayMetrics().scaledDensity;

                boolean newBt = false, newVpn = false, newNfc = false, newAirplane = false;
                boolean newWifi = false, newAlarm = false, newDnd = false;
                boolean newSilent = false, newVibrate = false, newHotspot = false, newDataSaver = false;
                int newSignal = 4;
                String newDataNet = null;
                String newVolte = null;

                try {
                    newBt = Settings.Global.getInt(ctx.getContentResolver(),
                            Settings.Global.BLUETOOTH_ON, 0) == 1;
                } catch (Throwable ignored) {}

                try {
                    newAirplane = Settings.Global.getInt(ctx.getContentResolver(),
                            Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
                } catch (Throwable ignored) {}

                try {
                    ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
                    if (cm != null) {
                        Network n = cm.getActiveNetwork();
                        NetworkCapabilities caps = n != null ? cm.getNetworkCapabilities(n) : null;
                        newWifi = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);

                        if (checkVpn) {
                            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                                newVpn = true;
                            } else {
                                for (Network net : cm.getAllNetworks()) {
                                    NetworkCapabilities nc = cm.getNetworkCapabilities(net);
                                    if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                                        newVpn = true;
                                        break;
                                    }
                                }
                            }
                        }
                        try {
                            newDataSaver = cm.getRestrictBackgroundStatus() == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED;
                        } catch (Throwable ignored) {}
                    }
                } catch (Throwable ignored) {}

                try {
                    TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
                    if (tm != null) {
                        try {
                            if (tm.getSignalStrength() != null) {
                                newSignal = tm.getSignalStrength().getLevel();
                            }
                        } catch (Throwable ignored) {}

                        boolean dataEnabled = true;
                        try { dataEnabled = tm.isDataEnabled(); } catch (Throwable ignored) {}

                        if (!newAirplane) {
                            int nt = TelephonyManager.NETWORK_TYPE_UNKNOWN;
                            try {
                                int subId = SubscriptionManager.getDefaultDataSubscriptionId();
                                if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                                    nt = getDataNetTypeReflect(tm, subId);
                                }
                            } catch (Throwable ignored) {}
                            if (nt == TelephonyManager.NETWORK_TYPE_UNKNOWN) {
                                nt = getDataNetTypeReflect(tm, -1);
                            }
                            if (nt == TelephonyManager.NETWORK_TYPE_UNKNOWN) {
                                try { nt = tm.getNetworkType(); } catch (Throwable ignored) {}
                            }

                            boolean dataConnected = false;
                            boolean roaming = false;
                            try { dataConnected = tm.getDataState() == TelephonyManager.DATA_CONNECTED; } catch (Throwable ignored) {}
                            try { roaming = tm.isNetworkRoaming(); } catch (Throwable ignored) {}

                            if (dataEnabled && (dataConnected || nt != TelephonyManager.NETWORK_TYPE_UNKNOWN)) {
                                switch (nt) {
                                    case TelephonyManager.NETWORK_TYPE_NR: newDataNet = "5G"; break;
                                    case TelephonyManager.NETWORK_TYPE_LTE: newDataNet = "4G"; break;
                                    case TelephonyManager.NETWORK_TYPE_HSPAP: newDataNet = "H+"; break;
                                    case TelephonyManager.NETWORK_TYPE_HSDPA:
                                    case TelephonyManager.NETWORK_TYPE_HSUPA:
                                    case TelephonyManager.NETWORK_TYPE_HSPA: newDataNet = "H"; break;
                                    case TelephonyManager.NETWORK_TYPE_UMTS:
                                    case TelephonyManager.NETWORK_TYPE_EVDO_0:
                                    case TelephonyManager.NETWORK_TYPE_EVDO_A:
                                    case TelephonyManager.NETWORK_TYPE_EVDO_B: newDataNet = "3G"; break;
                                    case TelephonyManager.NETWORK_TYPE_EDGE: newDataNet = "E"; break;
                                    case TelephonyManager.NETWORK_TYPE_GPRS: newDataNet = "G"; break;
                                    default: break;
                                }
                                if (newDataNet != null && roaming) {
                                    newDataNet = "R" + newDataNet;
                                }
                            }

                            if (cfgNetText != null && !cfgNetText.isEmpty() && dataEnabled) {
                                newDataNet = cfgNetText;
                            }

                            boolean volte = false, vowifi = false;
                            try {
                                java.lang.reflect.Method m = TelephonyManager.class.getMethod("isVolteAvailable");
                                Object r = m.invoke(tm);
                                if (r instanceof Boolean) volte = (Boolean) r;
                            } catch (Throwable ignored) {}
                            try {
                                java.lang.reflect.Method m = TelephonyManager.class.getMethod("isVowifiAvailable");
                                Object r = m.invoke(tm);
                                if (r instanceof Boolean) vowifi = (Boolean) r;
                            } catch (Throwable ignored) {}

                            if (!cfgShowVolte) {
                                newVolte = null;
                            } else if (cfgVolteText != null && !cfgVolteText.isEmpty()) {
                                newVolte = cfgVolteText;
                            } else if (volte) {
                                newVolte = "VoLTE";
                            } else if (vowifi) {
                                newVolte = "VoWiFi";
                            }
                        }
                    }
                } catch (Throwable ignored) {}

                try {
                    NfcAdapter nfc = NfcAdapter.getDefaultAdapter(ctx);
                    newNfc = nfc != null && nfc.isEnabled();
                } catch (Throwable ignored) {}

                try {
                    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
                    newAlarm = am != null && am.getNextAlarmClock() != null;
                } catch (Throwable ignored) {}

                try {
                    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                    newDnd = nm != null && nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL;
                } catch (Throwable ignored) {}

                try {
                    AudioManager audio = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                    if (audio != null) {
                        int mode = audio.getRingerMode();
                        newSilent = mode == AudioManager.RINGER_MODE_SILENT;
                        newVibrate = mode == AudioManager.RINGER_MODE_VIBRATE;
                    }
                } catch (Throwable ignored) {}

                try {
                    WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                    if (wm != null) {
                        java.lang.reflect.Method m = wm.getClass().getMethod("getWifiApState");
                        int st = (Integer) m.invoke(wm);
                        newHotspot = (st == 13 || st == 12);
                    }
                } catch (Throwable ignored) {}

                btOn = newBt;
                vpnOn = newVpn;
                nfcOn = newNfc;
                airplane = newAirplane;
                wifiOn = newWifi;
                alarmOn = newAlarm;
                dndOn = newDnd;
                silentOn = newSilent;
                vibrateOn = newVibrate;
                hotspotOn = newHotspot;
                dataSaverOn = newDataSaver;
                signalLevel = newSignal;
                dataNetLabel = newDataNet;
                volteLabel = newVolte;

                buildItems(d, sd);
            } catch (Throwable ignored) {}
        }

        private void buildItems(float d, float sd) {
            try {
                List<Item> list = new ArrayList<>();
                if (btOn) list.add(new Item(0, null, 0, 13 * d, 0));
                if (nfcOn) {
                    textPaint.setTextSize(9.5f * sd);
                    float w = textPaint.measureText("N") + 3 * d;
                    list.add(new Item(5, "N", 9.5f, w, cfgNetTextY));
                }
                if (hotspotOn) list.add(new Item(11, null, 0, 14 * d, 0));
                if (alarmOn) list.add(new Item(7, null, 0, 13 * d, 0));
                if (dataSaverOn) list.add(new Item(12, null, 0, 13 * d, 0));
                if (wifiOn && !airplane) list.add(new Item(6, null, 0, 19 * d, 0));

                if (vpnOn) list.add(new Item(1, null, 0, 17 * d, 0));

                if (silentOn) list.add(new Item(9, null, 0, 13 * d, 0));
                else if (vibrateOn) list.add(new Item(10, null, 0, 13 * d, 0));
                else if (dndOn) list.add(new Item(8, null, 0, 13 * d, 0));

                if (airplane) {
                    list.add(new Item(3, null, 0, 18 * d, 0));
                } else {
                    if (volteLabel != null && cfgShowVolte) {
                        textPaint.setTextSize(cfgVolteTextSize * sd);
                        float w = textPaint.measureText(volteLabel) + 3.5f * d;
                        list.add(new Item(5, volteLabel, cfgVolteTextSize, w, cfgVolteTextY));
                    }
                    if (dataNetLabel != null) {
                        textPaint.setTextSize(cfgNetTextSize * sd);
                        float w = textPaint.measureText(dataNetLabel) + 3.5f * d;
                        list.add(new Item(5, dataNetLabel, cfgNetTextSize, w, cfgNetTextY));
                    }
                    list.add(new Item(4, null, 0, 22 * d, 0));
                }

                boolean changed = list.size() != items.size();
                if (!changed) {
                    for (int i = 0; i < list.size(); i++) {
                        Item a = list.get(i), b = items.get(i);
                        if (a.type != b.type || a.widthPx != b.widthPx || a.textSizeSp != b.textSizeSp
                                || a.yOffsetDp != b.yOffsetDp
                                || (a.text != null ? !a.text.equals(b.text) : b.text != null)) {
                            changed = true;
                            break;
                        }
                    }
                }
                items = list;
                if (changed) requestLayout();
                invalidate();
            } catch (Throwable ignored) {}
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            try {
                float d = getResources().getDisplayMetrics().density;
                float w = 0;
                for (Item it : items) w += it.widthPx;
                int finalW = (int) Math.max(8 * d, w);
                int finalH = (int) (17 * d);
                setMeasuredDimension(finalW, finalH);
            } catch (Throwable ignored) {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            try {
                super.onDraw(canvas);
                float d = getResources().getDisplayMetrics().density;
                float sd = getResources().getDisplayMetrics().scaledDensity;
                float x = 0;
                float h = getHeight();

                for (Item it : items) {
                    switch (it.type) {
                        case 0: drawBluetooth(canvas, x + it.widthPx / 2f, h, d); break;
                        case 1: drawVpn(canvas, x + it.widthPx / 2f, h, d); break;
                        case 3: drawAirplane(canvas, x + it.widthPx / 2f, h, d); break;
                        case 4: drawSignal(canvas, x, h, d, signalLevel, signalStyle); break;
                        case 5:
                            textPaint.setColor(tint);
                            textPaint.setTextSize(it.textSizeSp * sd);
                            Paint.FontMetrics fm = textPaint.getFontMetrics();
                            float baseline = h - 1.5f * d - fm.descent + it.yOffsetDp * d;
                            canvas.drawText(it.text, x + 1.5f * d, baseline, textPaint);
                            break;
                        case 6: drawWifi(canvas, x + it.widthPx / 2f, h, d); break;
                        case 7: drawAlarm(canvas, x + it.widthPx / 2f, h, d); break;
                        case 8: drawDnd(canvas, x + it.widthPx / 2f, h, d); break;
                        case 9: drawMute(canvas, x + it.widthPx / 2f, h, d); break;
                        case 10: drawVibrate(canvas, x + it.widthPx / 2f, h, d); break;
                        case 11: drawHotspot(canvas, x + it.widthPx / 2f, h, d); break;
                        case 12: drawDataSaver(canvas, x + it.widthPx / 2f, h, d); break;
                    }
                    x += it.widthPx;
                }
            } catch (Throwable ignored) {}
        }

        private void drawBluetooth(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f * d);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeCap(Paint.Cap.ROUND);
            Path path = new Path();
            path.moveTo(cx, 2*d);
            path.lineTo(cx, h - 2*d);
            path.lineTo(cx + 4*d, h*0.35f);
            path.lineTo(cx - 4*d, h*0.68f);
            path.moveTo(cx, 2*d);
            path.lineTo(cx - 4*d, h*0.32f);
            path.lineTo(cx + 4*d, h*0.68f);
            c.drawPath(path, p);
        }

        private void drawVpn(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * d);
            c.drawCircle(cx, h*0.35f, 3.2f*d, p);
            c.drawLine(cx, h*0.35f + 3*d, cx, h - 2*d, p);
            c.drawLine(cx, h*0.65f, cx + 3*d, h*0.65f, p);
            c.drawLine(cx, h*0.80f, cx + 2.5f*d, h*0.80f, p);
        }

        private void drawAirplane(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.FILL);
            Path path = new Path();
            path.moveTo(cx, h*0.15f);
            path.lineTo(cx + 2*d, h*0.42f);
            path.lineTo(cx + 7*d, h*0.56f);
            path.lineTo(cx + 7*d, h*0.64f);
            path.lineTo(cx + 1.5f*d, h*0.56f);
            path.lineTo(cx + 1.5f*d, h*0.78f);
            path.lineTo(cx + 4*d, h*0.88f);
            path.lineTo(cx + 4*d, h*0.94f);
            path.lineTo(cx, h*0.86f);
            path.lineTo(cx - 4*d, h*0.94f);
            path.lineTo(cx - 4*d, h*0.88f);
            path.lineTo(cx - 1.5f*d, h*0.78f);
            path.lineTo(cx - 1.5f*d, h*0.56f);
            path.lineTo(cx - 7*d, h*0.64f);
            path.lineTo(cx - 7*d, h*0.56f);
            path.lineTo(cx - 2*d, h*0.42f);
            path.close();
            c.drawPath(path, p);
        }

        private void drawSignal(Canvas c, float x, float h, float d, int level, String style) {
            try {
                int lv = Math.max(1, Math.min(4, level));
                if (style == null) style = "ios";
                // log sekali per style agar kelihatan di logcat kalau ada masalah
                switch (style) {
                    case "dots": drawDots(c, x, h, d, lv); break;
                    case "ios": drawIosCapsule(c, x, h, d, lv); break;
                    case "aquarium": drawAquarium(c, x, h, d, lv); break;
                    case "daun": drawDaun(c, x, h, d, lv); break;
                    case "dec": drawDec(c, x, h, d, lv); break;
                    case "deep": drawDeep(c, x, h, d, lv); break;
                    case "dora": drawDora(c, x, h, d, lv); break;
                    case "equal": drawEqual(c, x, h, d, lv); break;
                    case "faintui": drawFaintUI(c, x, h, d, lv); break;
                    case "forlorn": drawForlorn(c, x, h, d, lv); break;
                    case "gradicon": drawGradicon(c, x, h, d, lv); break;
                    case "huawei": drawHuawei(c, x, h, d, lv); break;
                    case "inside": drawInside(c, x, h, d, lv); break;
                    case "nothingdot": drawNothingDot(c, x, h, d, lv); break;
                    case "odin": drawOdin(c, x, h, d, lv); break;
                    case "pills": drawPills(c, x, h, d, lv); break;
                    case "rel": drawRel(c, x, h, d, lv); break;
                    case "roman": drawRoman(c, x, h, d, lv); break;
                    case "round": drawRound(c, x, h, d, lv); break;
                    case "scroll": drawScroll(c, x, h, d, lv); break;
                    case "stack": drawStack(c, x, h, d, lv); break;
                    case "zigzag": drawZigZag(c, x, h, d, lv); break;
                    default: drawIosCapsule(c, x, h, d, lv); break;
                }
            } catch (Throwable t) {
                android.util.Log.e("YULI_BAR_DUAL", "drawSignal error style=" + style, t);
            }
        }

        private int dim() { return (tint & 0x00FFFFFF) | 0x55000000; }

        private void drawBars(Canvas c, float x, float h, float d, int lv) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (1 + i * 5.0f) * d;
                float barH = (4 + i * 3.2f) * d;
                c.drawRoundRect(left, h - barH - 1*d, left + 3.0f*d, h - 1*d, 0.8f*d, 0.8f*d, p);
            }
        }

        private void drawDots(Canvas c, float x, float h, float d, int lv) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float r = (1.8f + i * 0.45f) * d;
                float cx = x + (3 + i * 5.0f) * d;
                float cy = h - r - 2*d;
                c.drawCircle(cx, cy, r, p);
            }
        }

        private void drawIosCapsule(Canvas c, float x, float h, float d, int lv) {
            // 4 kapsul vertikal bertingkat, ujung sangat membulat (iOS style)
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (2 + i * 4.8f) * d;
                float barH = (5 + i * 2.9f) * d;
                float r = 1.9f * d;
                c.drawRoundRect(left, h - barH - 1*d, left + 3.6f*d, h - 1*d, r, r, p);
            }
        }

        private void drawAquarium(Canvas c, float x, float h, float d, int lv) {
            // kotak outline dengan gelombang air di dalam
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            RectF box = new RectF(x + 1.5f*d, 2*d, x + 19*d, h - 2*d);
            c.drawRoundRect(box, 3.5f*d, 3.5f*d, p);
            // air
            p.setStyle(Paint.Style.FILL);
            p.setColor(tint);
            float waterTop = h * (0.30f + (1f - lv / 4f) * 0.35f);
            Path water = new Path();
            water.moveTo(x + 4*d, h - 4*d);
            water.lineTo(x + 4*d, waterTop);
            water.quadTo(x + 8*d, waterTop - 2*d, x + 11*d, waterTop);
            water.quadTo(x + 15*d, waterTop + 2*d, x + 17*d, waterTop);
            water.lineTo(x + 17*d, h - 4*d);
            water.close();
            c.drawPath(water, p);
        }

        private void drawAurora(Canvas c, float x, float h, float d, int lv) {
            // bar bertingkat dengan ujung atas membulat besar
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.0f*d);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float cx = x + (4 + i * 4.4f) * d;
                float top = h - (4 + i * 3.0f) * d;
                c.drawLine(cx, h - 2*d, cx, top, p);
            }
        }

        private void drawDaun(Canvas c, float x, float h, float d, int lv) {
            // daun: garis utama melengkung + area daun di kanan
            p.setStyle(Paint.Style.FILL);
            p.setColor(tint);
            Path leaf = new Path();
            leaf.moveTo(x + 2*d, h - 2*d);
            leaf.cubicTo(x + 8*d, h - 16*d, x + 18*d, h - 14*d, x + 18*d, 3*d);
            leaf.cubicTo(x + 12*d, h * 0.45f, x + 7*d, h * 0.60f, x + 4*d, h - 2*d);
            leaf.close();
            c.drawPath(leaf, p);
            p.setColor(dim());
            Path inner = new Path();
            inner.moveTo(x + 5*d, h - 3*d);
            inner.quadTo(x + 11*d, h * 0.55f, x + 16*d, 4*d);
            c.drawPath(inner, p);
        }

        private void drawDec(Canvas c, float x, float h, float d, int lv) {
            // titik + gelombang berlapis
            p.setStyle(Paint.Style.FILL);
            p.setColor(tint);
            c.drawCircle(x + 4*d, h - 4*d, 1.6f*d, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.4f*d);
            for (int i = 0; i < 3; i++) {
                p.setColor(i < lv - 1 ? tint : dim());
                Path w = new Path();
                float y0 = h * (0.75f - i * 0.16f);
                w.moveTo(x + 6*d, y0);
                w.quadTo(x + 10*d, y0 - 3*d, x + 14*d, y0);
                w.quadTo(x + 17*d, y0 + 2*d, x + 19*d, y0);
                c.drawPath(w, p);
            }
        }

        private void drawDeep(Canvas c, float x, float h, float d, int lv) {
            // rounded square outline dengan garis diagonal arsir
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            RectF box = new RectF(x + 2*d, 2*d, x + 19*d, h - 2*d);
            c.drawRoundRect(box, 4*d, 4*d, p);
            p.setColor(dim());
            for (int i = 0; i < 4; i++) {
                float bx = x + (5 + i * 3.2f) * d;
                c.drawLine(bx, h - 4*d, bx + 4*d, 4*d, p);
            }
        }

        private void drawDora(Canvas c, float x, float h, float d, int lv) {
            // 4 bar dengan kepala orang/bulat di atas
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float cx = x + (4 + i * 4.3f) * d;
                float top = h - (5 + i * 2.8f) * d;
                c.drawRoundRect(cx - 1.3f*d, top, cx + 1.3f*d, h - 1*d, 1.3f*d, 1.3f*d, p);
                c.drawCircle(cx, top - 1.5f*d, 1.3f*d, p);
            }
        }

        private void drawEqual(Canvas c, float x, float h, float d, int lv) {
            // slider 3 garis vertikal dengan knob bulat
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.4f*d);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float bx = x + (4 + i * 4.3f) * d;
                c.drawLine(bx, 3*d, bx, h - 3*d, p);
                float knobY = 4*d + (h - 8*d) * (i / 3f);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(bx, knobY, 1.5f*d, p);
                p.setStyle(Paint.Style.STROKE);
            }
        }

        private void drawFaintUI(Canvas c, float x, float h, float d, int lv) {
            // square outline dengan checklist + bar
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f*d);
            p.setColor(tint);
            RectF box = new RectF(x + 2*d, 2*d, x + 18*d, h - 2*d);
            c.drawRoundRect(box, 3*d, 3*d, p);
            p.setColor(tint);
            Path check = new Path();
            check.moveTo(x + 5*d, h * 0.45f);
            check.lineTo(x + 7.5f*d, h * 0.55f);
            check.lineTo(x + 11*d, h * 0.30f);
            c.drawPath(check, p);
            p.setColor(dim());
            c.drawLine(x + 11*d, h * 0.40f, x + 16*d, h * 0.40f, p);
            c.drawLine(x + 11*d, h * 0.55f, x + 16*d, h * 0.55f, p);
        }

        private void drawFan(Canvas c, float x, float h, float d, int lv) {
            // kipas: 3-4 segmen melengkung
            p.setStyle(Paint.Style.FILL);
            float cx = x + 11*d;
            float cy = h - 2*d;
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                Path blade = new Path();
                float ang = -90 + i * 22;
                blade.moveTo(cx, cy);
                blade.arcTo(new RectF(cx - 9*d, cy - 9*d, cx + 9*d, cy + 9*d), ang, 18, true);
                blade.close();
                c.drawPath(blade, p);
            }
        }

        private void drawForlorn(Canvas c, float x, float h, float d, int lv) {
            // rounded triangular outline + titik
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            Path tri = new Path();
            tri.moveTo(x + 2*d, h - 2*d);
            tri.quadTo(x + 10*d, 2*d, x + 18*d, 5*d);
            tri.quadTo(x + 19*d, h * 0.6f, x + 18*d, h - 2*d);
            tri.close();
            c.drawPath(tri, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x + 14*d, h * 0.65f, 1.5f*d, p);
        }

        private void drawGradicon(Canvas c, float x, float h, float d, int lv) {
            // 4 bar dengan tinggi gradasi
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (2 + i * 4.3f) * d;
                float barH = (2 + i * 3.2f) * d;
                c.drawRect(left, h - barH - 2*d, left + 3*d, h - 2*d, p);
            }
        }

        private void drawHuawei(Canvas c, float x, float h, float d, int lv) {
            // kelopak bunga bertingkat (huawei flower)
            p.setStyle(Paint.Style.FILL);
            float cx = x + 10*d;
            float cy = h - 2*d;
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                Path petal = new Path();
                float r = (3 + i * 2.0f) * d;
                petal.moveTo(cx, cy);
                petal.quadTo(cx - r * 0.8f, cy - r, cx, cy - r * 1.4f);
                petal.quadTo(cx + r * 0.8f, cy - r, cx, cy);
                petal.close();
                c.drawPath(petal, p);
            }
        }

        private void drawInside(Canvas c, float x, float h, float d, int lv) {
            // segitiga outline dengan bar di dalam
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            Path t = new Path();
            t.moveTo(x + 2*d, h - 2*d);
            t.lineTo(x + 18*d, h - 2*d);
            t.lineTo(x + 18*d, 3*d);
            t.close();
            c.drawPath(t, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < lv; i++) {
                p.setColor(tint);
                float bx = x + (5 + i * 3.0f) * d;
                c.drawRect(bx, h - 5*d, bx + 2.0f*d, h - 2*d, p);
            }
        }

        private void drawMini(Canvas c, float x, float h, float d, int lv) {
            // triangle outline + 1 titik
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            Path t = new Path();
            t.moveTo(x + 2*d, h - 2*d);
            t.lineTo(x + 18*d, h - 2*d);
            t.lineTo(x + 18*d, 3*d);
            t.close();
            c.drawPath(t, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x + 15*d, h * 0.5f, 1.2f*d * (0.5f + 0.125f * lv), p);
        }

        private void drawNothingDot(Canvas c, float x, float h, float d, int lv) {
            // grid titik naik diagonal
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 8; i++) {
                int col = i % 4;
                int row = i / 4;
                boolean on = i < lv * 2;
                p.setColor(on ? tint : dim());
                float cx = x + (3 + col * 4.0f) * d;
                float cy = h - (3 + row * 4.0f) * d;
                c.drawCircle(cx, cy, 1.3f*d, p);
            }
        }

        private void drawOdin(Canvas c, float x, float h, float d, int lv) {
            // garis diagonal + garis bawah, seperti 'L' dengan bar
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            Path pth = new Path();
            pth.moveTo(x + 2*d, h - 2*d);
            pth.lineTo(x + 18*d, h - 2*d);
            pth.moveTo(x + 6*d, h - 4*d);
            pth.lineTo(x + 16*d, 3*d);
            c.drawPath(pth, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < lv; i++) {
                p.setColor(tint);
                c.drawCircle(x + (8 + i * 2.2f) * d, h - 4*d, 1.2f*d, p);
            }
        }

        private void drawPills(Canvas c, float x, float h, float d, int lv) {
            // triangle outline dengan pills di dalam
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f*d);
            p.setColor(tint);
            Path tri = new Path();
            tri.moveTo(x + 2*d, h - 2*d);
            tri.lineTo(x + 18*d, h - 2*d);
            tri.lineTo(x + 18*d, 3*d);
            tri.close();
            c.drawPath(tri, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < lv; i++) {
                p.setColor(tint);
                float bx = x + (6 + i * 3.0f) * d;
                c.drawRoundRect(bx, h - 5*d, bx + 2.0f*d, h - 3*d, 1*d, 1*d, p);
            }
        }

        private void drawPlumpy(Canvas c, float x, float h, float d, int lv) {
            // bar gemuk dengan ujung membulat besar
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (1 + i * 4.6f) * d;
                float barH = (4 + i * 3.0f) * d;
                c.drawRoundRect(left, h - barH - 1*d, left + 3.4f*d, h - 1*d, 1.7f*d, 1.7f*d, p);
            }
        }

        private void drawRel(Canvas c, float x, float h, float d, int lv) {
            // kurva melengkung seperti bendera
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            Path arc = new Path();
            arc.moveTo(x + 2*d, h - 3*d);
            arc.quadTo(x + 10*d, h * 0.5f, x + 18*d, 3*d);
            c.drawPath(arc, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x + 18*d, 3*d, 1.5f*d, p);
        }

        private void drawRoman(Canvas c, float x, float h, float d, int lv) {
            // satu garis vertikal (I)
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.4f*d);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(tint);
            float cx = x + 10*d;
            c.drawLine(cx, 3*d, cx, h - 3*d, p);
        }

        private void drawRound(Canvas c, float x, float h, float d, int lv) {
            // lingkaran outline + bar bertingkat
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f*d);
            p.setColor(tint);
            c.drawCircle(x + 4*d, h - 4*d, 2.2f*d, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (8 + i * 3.4f) * d;
                float barH = (3 + i * 3.0f) * d;
                c.drawRoundRect(left, h - barH - 2*d, left + 2.6f*d, h - 2*d, 1.3f*d, 1.3f*d, p);
            }
        }

        private void drawScroll(Canvas c, float x, float h, float d, int lv) {
            // garis L dengan ujung melingkar + titik
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            Path pth = new Path();
            pth.moveTo(x + 2*d, h - 2*d);
            pth.lineTo(x + 18*d, h - 2*d);
            pth.lineTo(x + 18*d, 7*d);
            pth.quadTo(x + 10*d, 7*d, x + 10*d, 3*d);
            c.drawPath(pth, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x + 6*d, h * 0.55f, 1.3f*d * (0.5f + 0.125f * lv), p);
        }

        private void drawSea(Canvas c, float x, float h, float d, int lv) {
            // bar bertingkat dengan warna gradasi
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (2 + i * 4.3f) * d;
                float barH = (3 + i * 3.0f) * d;
                c.drawRoundRect(left, h - barH - 1*d, left + 3*d, h - 1*d, 0.6f*d, 0.6f*d, p);
            }
        }

        private void drawSneaky(Canvas c, float x, float h, float d, int lv) {
            // bentuk trapesium membulat dengan highlight
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < lv; i++) {
                p.setColor(tint);
                float bx = x + (3 + i * 4.2f) * d;
                c.drawRoundRect(bx, h * 0.4f + i * 1.4f*d, bx + 3*d, h * 0.7f + i * 1.4f*d, 1.5f*d, 1.5f*d, p);
            }
            p.setColor(dim());
            c.drawRoundRect(x + 3*d, h - 5*d, x + 18*d, h - 2*d, 1*d, 1*d, p);
        }

        private void drawStack(Canvas c, float x, float h, float d, int lv) {
            // susunan balok bata + gelembung
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 8; i++) {
                int col = i % 4, row = i / 4;
                boolean on = i < lv * 2;
                p.setColor(on ? tint : dim());
                float bx = x + (2 + col * 4.2f) * d;
                float by = h - (4 + row * 4.0f) * d;
                c.drawRect(bx, by, bx + 3*d, by + 2*d, p);
            }
            p.setColor(tint);
            for (int i = 0; i < lv; i++) {
                c.drawCircle(x + (5 + i * 3.5f)*d, 4*d, 1.2f*d, p);
            }
        }

        private void drawStroke(Canvas c, float x, float h, float d, int lv) {
            // segitiga outline bulat
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.7f*d);
            p.setColor(tint);
            Path t = new Path();
            t.moveTo(x + 2*d, h - 2*d);
            t.lineTo(x + 18*d, h - 2*d);
            t.lineTo(x + 18*d, 3*d);
            t.close();
            c.drawPath(t, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x + 12*d, h * 0.55f, 1.3f*d * (0.5f + 0.125f * lv), p);
        }

        private void drawWannui(Canvas c, float x, float h, float d, int lv) {
            // bar naik dengan ujung bulat
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (2 + i * 4.3f) * d;
                float barH = (2 + i * 3.4f) * d;
                c.drawRoundRect(left, h - barH - 2*d, left + 2.8f*d, h - 2*d, 1.4f*d, 1.4f*d, p);
            }
        }

        private void drawWavy(Canvas c, float x, float h, float d, int lv) {
            // bentuk segitiga melengkung dengan highlight
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f*d);
            p.setColor(tint);
            Path w = new Path();
            w.moveTo(x + 2*d, h - 2*d);
            w.quadTo(x + 10*d, 4*d, x + 18*d, 3*d);
            w.lineTo(x + 18*d, h - 2*d);
            w.close();
            c.drawPath(w, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x + 13*d, h * 0.6f, 1.3f*d * (0.5f + 0.125f * lv), p);
        }

        private void drawWindows(Canvas c, float x, float h, float d, int lv) {
            // 4 panel jendela melengkung (Windows logo)
            p.setStyle(Paint.Style.FILL);
            float cx = x + 10*d;
            float cy = h * 0.55f;
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                Path win = new Path();
                float qx = cx + (i % 2 == 0 ? -3.5f : 0.5f) * d;
                float qy = cy + (i < 2 ? -4.5f : -0.5f) * d;
                win.moveTo(qx, qy);
                win.quadTo(qx + 2.5f*d, qy - 1.5f*d, qx + 4.5f*d, qy + 0.5f*d);
                win.lineTo(qx + 4.5f*d, qy + 4.5f*d);
                win.quadTo(qx + 2.5f*d, qy + 3.0f*d, qx, qy + 4.0f*d);
                win.close();
                c.drawPath(win, p);
            }
        }

        private void drawWing(Canvas c, float x, float h, float d, int lv) {
            // sayap: 3 bulu melengkung
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 3; i++) {
                p.setColor(i < lv - 1 ? tint : dim());
                Path feather = new Path();
                feather.moveTo(x + 3*d, h - 3*d);
                feather.quadTo(x + (8 + i*3)*d, h * 0.4f, x + (15 + i*1.5f)*d, 3*d + i*2*d);
                feather.quadTo(x + 10*d, h * 0.5f, x + 3*d, h - 3*d);
                feather.close();
                c.drawPath(feather, p);
            }
        }

        private void drawXperia(Canvas c, float x, float h, float d, int lv) {
            // 4 bar pendek naik (ala Xperia)
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i < lv ? tint : dim());
                float left = x + (2 + i * 4.2f) * d;
                float barH = (3 + i * 3.0f) * d;
                c.drawRect(left, h - barH - 1*d, left + 2.8f*d, h - 1*d, p);
            }
        }

        private void drawZigZag(Canvas c, float x, float h, float d, int lv) {
            // garis zigzag naik (N-shape)
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.0f*d);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(tint);
            Path z = new Path();
            z.moveTo(x + 2*d, h - 2*d);
            z.lineTo(x + 6*d, h * 0.45f);
            z.lineTo(x + 10*d, h * 0.75f);
            z.lineTo(x + 15*d, 3*d);
            c.drawPath(z, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < lv; i++) {
                p.setColor(tint);
                c.drawCircle(x + (5 + i * 3.2f)*d, h - 4*d, 1.3f*d, p);
            }
        }

        private void drawWifi(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.9f * d);
            p.setStrokeCap(Paint.Cap.ROUND);
            float cy = h - 2.5f * d;
            for (int i = 1; i <= 3; i++) {
                float r = i * 3.6f * d;
                RectF rect = new RectF(cx - r, cy - r, cx + r, cy + r);
                c.drawArc(rect, 225, 90, false, p);
            }
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, 1.5f * d, p);
        }

        private void drawAlarm(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * d);
            float cy = h / 2f;
            float r = 4.8f * d;
            c.drawCircle(cx, cy, r, p);
            c.drawLine(cx, cy, cx, cy - 2.5f * d, p);
            c.drawLine(cx, cy, cx + 2.2f * d, cy + 1f * d, p);
        }

        private void drawDnd(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f * d);
            float cy = h / 2f;
            float r = 5.2f * d;
            c.drawCircle(cx, cy, r, p);
            c.drawLine(cx - 3.2f * d, cy, cx + 3.2f * d, cy, p);
        }

        private void drawMute(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f * d);
            c.drawCircle(cx, h / 2f, 4.8f * d, p);
            c.drawLine(cx - 3.2f * d, h / 2f, cx + 3.2f * d, h / 2f, p);
        }

        private void drawVibrate(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * d);
            c.drawRoundRect(cx - 2.2f * d, h*0.22f, cx + 2.2f * d, h*0.78f, 1*d, 1*d, p);
            c.drawLine(cx - 4.5f * d, h*0.35f, cx - 4.5f * d, h*0.65f, p);
            c.drawLine(cx + 4.5f * d, h*0.35f, cx + 4.5f * d, h*0.65f, p);
        }

        private void drawHotspot(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f * d);
            float cy = h * 0.65f;
            c.drawCircle(cx, cy, 1.6f * d, p);
            c.drawArc(new RectF(cx - 4.5f*d, cy - 4.5f*d, cx + 4.5f*d, cy + 4.5f*d), -150, 120, false, p);
            c.drawArc(new RectF(cx - 7.5f*d, cy - 7.5f*d, cx + 7.5f*d, cy + 7.5f*d), -150, 120, false, p);
        }

        private void drawDataSaver(Canvas c, float cx, float h, float d) {
            p.setColor(tint);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * d);
            float cy = h / 2f;
            float r = 5f * d;
            c.drawCircle(cx, cy, r, p);
            c.drawLine(cx, cy - 2.8f*d, cx, cy + 2.8f*d, p);
            c.drawLine(cx - 2.8f*d, cy, cx + 2.8f*d, cy, p);
        }
    }


    private static class ChargingBoltView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int boltColor = Color.rgb(255, 214, 10);

        ChargingBoltView(Context c) { super(c); }

        void setTint(int c) { invalidate(); }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            float d = getResources().getDisplayMetrics().density;
            setMeasuredDimension((int)(9 * d), (int)(13 * d));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            try {
                float d = getResources().getDisplayMetrics().density;
                float w = getWidth(), h = getHeight();
                Path bolt = new Path();
                float cx = w / 2f;
                float cy = h / 2f;
                float s = Math.min(w, h) * 0.55f;
                bolt.moveTo(cx + s * 0.15f, cy - s);
                bolt.lineTo(cx - s * 0.45f, cy + s * 0.10f);
                bolt.lineTo(cx - s * 0.02f, cy + s * 0.10f);
                bolt.lineTo(cx - s * 0.18f, cy + s);
                bolt.lineTo(cx + s * 0.50f, cy - s * 0.15f);
                bolt.lineTo(cx + s * 0.05f, cy - s * 0.15f);
                bolt.close();
                p.setStyle(Paint.Style.FILL);
                p.setColor(boltColor);
                canvas.drawPath(bolt, p);
            } catch (Throwable ignored) {}
        }
    }

    private static class BatteryCustomView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String style;
        private int level = 100;
        private int tint = Color.WHITE;
        private boolean drawInsidePercent = false;
        private int insideTextSizeSp = 9;
        private boolean charging = false;
        private boolean animCharging = true;
        private float fillAnim = 0f;
        private final Handler animHandler = new Handler(Looper.getMainLooper());
        private final Runnable animRunnable = new Runnable() {
            @Override
            public void run() {
                fillAnim += 0.018f;
                if (fillAnim > 1f) fillAnim = 0f;
                invalidate();
                if (charging && animCharging) animHandler.postDelayed(this, 30);
            }
        };

        BatteryCustomView(Context c, String style) {
            super(c);
            this.style = style;
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        void setLevel(int lv) { level = lv; invalidate(); }
        void setCharging(boolean ch, boolean bolt, boolean anim) {
            boolean was = charging;
            charging = ch;
            animCharging = anim;
            if (charging && animCharging && !was) {
                fillAnim = 0f;
                animHandler.removeCallbacks(animRunnable);
                animHandler.post(animRunnable);
            } else if (!charging) {
                animHandler.removeCallbacks(animRunnable);
                fillAnim = 0f;
            }
            invalidate();
        }
        void setTint(int c) { tint = c; invalidate(); }
        void setInsidePercent(boolean draw, int textSizeSp) {
            this.drawInsidePercent = draw;
            this.insideTextSizeSp = textSizeSp;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            try {
                float d = getResources().getDisplayMetrics().density;
                float w = getWidth(), h = getHeight();
                int fillColor = charging ? Color.rgb(34, 197, 94) : (level <= 20 ? Color.rgb(220, 35, 45) : tint);
                float baseFrac = Math.max(0f, Math.min(1f, level / 100f));
                float frac = baseFrac;
                if (charging && animCharging) {
                    frac = baseFrac + (1f - baseFrac) * fillAnim;
                    frac = Math.max(0f, Math.min(1f, frac));
                }

                if ("circle".equals(style)) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(2f * d);
                    p.setColor(tint);
                    canvas.drawCircle(w/2f, h/2f, Math.min(w, h)/2f - 1.5f*d, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(fillColor);
                    canvas.drawCircle(w/2f, h/2f, (Math.min(w, h)/2f - 3f*d) * frac, p);

                } else if ("oneui".equals(style)) {
                    float radius = (h - 4*d) / 2f;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(2.0f * d);
                    p.setColor(tint);
                    canvas.drawRoundRect(1*d, 2*d, w - 1.5f*d, h - 2*d, radius, radius, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(fillColor);
                    float innerL = 3.5f*d, innerR = w - 4.5f*d;
                    float fillW = (innerR - innerL) * frac;
                    if (fillW > 1.5f*d) {
                        canvas.drawRoundRect(innerL, 4.5f*d, innerL + fillW, h - 4.5f*d, radius, radius, p);
                    }

                } else if ("ios15".equals(style)) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.8f * d);
                    p.setColor(tint);
                    canvas.drawRoundRect(1*d, 2.5f*d, w - 5*d, h - 2.5f*d, 3.5f*d, 3.5f*d, p);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawRoundRect(w - 4*d, 6*d, w - 1*d, h - 6*d, 1*d, 1*d, p);
                    float maxW = (w - 5*d) - 6*d;
                    float fillW = maxW * frac;
                    p.setColor(fillColor);
                    canvas.drawRoundRect(4*d, 5*d, 4*d + fillW, h - 5*d, 2f*d, 2f*d, p);

                } else if ("ios16".equals(style)) {
                    // iOS 16: horizontal memanjang, kapsul tipis, nub kecil di kanan
                    float capR = (h - 5.6f*d) / 2f;
                    float left = 1.0f*d;
                    float right = w - 5.0f*d;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.7f * d);
                    p.setColor(tint);
                    canvas.drawRoundRect(left, 2.8f*d, right, h - 2.8f*d, capR, capR, p);
                    // nub kanan proporsional kecil
                    p.setStyle(Paint.Style.FILL);
                    float nubTop = h * 0.38f;
                    float nubBottom = h * 0.62f;
                    canvas.drawRoundRect(right, nubTop, w - 0.8f*d, nubBottom, 1.2f*d, 1.2f*d, p);
                    // isi baterai
                    float innerLeft = left + 2.6f*d;
                    float innerRight = right - 2.6f*d;
                    float fillW = Math.max(0f, innerRight - innerLeft) * frac;
                    if (fillW > 1.2f*d) {
                        canvas.drawRoundRect(innerLeft, 4.8f*d, innerLeft + fillW, h - 4.8f*d,
                                Math.max(1f, capR - 1.6f*d), Math.max(1f, capR - 1.6f*d), p);
                    }

                } else if ("origami".equals(style)) {
                    float capR = (h - 4.4f*d) / 2f;
                    // bentuk kapsul dengan takik/fold di bagian atas
                    Path out = new Path();
                    out.moveTo(w * 0.20f, 2.4f*d);
                    out.quadTo(w * 0.32f, 1.6f*d, w * 0.42f, 3.0f*d);
                    out.quadTo(w * 0.50f, 1.8f*d, w * 0.60f, 3.0f*d);
                    out.quadTo(w * 0.72f, 1.6f*d, w * 0.82f, 2.4f*d);
                    out.quadTo(w - 1.5f*d, 2.4f*d, w - 1.5f*d, h * 0.5f);
                    out.quadTo(w - 1.5f*d, h - 2.2f*d, w * 0.80f, h - 2.2f*d);
                    out.lineTo(w * 0.20f, h - 2.2f*d);
                    out.quadTo(1.5f*d, h - 2.2f*d, 1.5f*d, h * 0.5f);
                    out.quadTo(1.5f*d, 2.4f*d, w * 0.20f, 2.4f*d);
                    out.close();
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.9f * d);
                    p.setColor(tint);
                    canvas.drawPath(out, p);
                    // isi fold
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(fillColor);
                    float inL = 4.2f*d, inR = w - 4.2f*d;
                    float fw = Math.max(0f, (inR - inL)) * frac;
                    if (fw > 1.5f*d) {
                        canvas.save();
                        canvas.clipPath(out);
                        canvas.drawRoundRect(inL, 4.6f*d, inL + fw, h - 4.4f*d, capR, capR, p);
                        canvas.restore();
                    }

                } else if ("smiley".equals(style)) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.8f * d);
                    p.setColor(charging ? fillColor : tint);
                    canvas.drawRoundRect(1*d, 3*d, w - 5*d, h - 3*d, 3.5f*d, 3.5f*d, p);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawRoundRect(w - 4*d, 6.5f*d, w - 1*d, h - 6.5f*d, 1*d, 1*d, p);
                    // isi baterai
                    float smileyFill = Math.max(0f, (w - 6*d) * frac);
                    if (smileyFill > 1.5f * d) {
                        p.setColor(fillColor);
                        canvas.drawRoundRect(2.5f*d, 4.5f*d, 2.5f*d + smileyFill, h - 4.5f*d,
                                2.5f*d, 2.5f*d, p);
                    }
                    p.setColor(charging ? fillColor : tint);
                    float eyeY = h * 0.42f;
                    canvas.drawCircle(w * 0.32f, eyeY, 1.4f*d, p);
                    canvas.drawCircle(w * 0.58f, eyeY, 1.4f*d, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.5f * d);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    RectF smileRect = new RectF(w*0.30f, h*0.38f, w*0.60f, h*0.68f);
                    canvas.drawArc(smileRect, 20, 140, false, p);

                } else if ("inverter".equals(style)) {
                    int outlineColor = charging ? fillColor : tint;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.8f * d);
                    p.setColor(outlineColor);
                    canvas.drawRoundRect(1*d, 4*d, w - 1*d, h - 1*d, 3*d, 3*d, p);
                    canvas.drawRoundRect(4.5f*d, 1.8f*d, 8*d, 4*d, 1*d, 1*d, p);
                    canvas.drawRoundRect(w - 8*d, 1.8f*d, w - 4.5f*d, 4*d, 1*d, 1*d, p);
                    float cy = (4*d + h - 1*d) / 2f;
                    float px = w * 0.28f;
                    canvas.drawLine(px - 2.2f*d, cy, px + 2.2f*d, cy, p);
                    canvas.drawLine(px, cy - 2.2f*d, px, cy + 2.2f*d, p);
                    float mx = w * 0.72f;
                    canvas.drawLine(mx - 2.2f*d, cy, mx + 2.2f*d, cy, p);
                    // isi baterai
                    float invFill = Math.max(0f, (w - 4*d) * frac);
                    if (invFill > 1.5f*d) {
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(fillColor);
                        canvas.drawRoundRect(2.5f*d, 5.5f*d, 2.5f*d + invFill, h - 2.5f*d,
                                2f*d, 2f*d, p);
                    }

                } else if ("faintui".equals(style)) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.8f * d);
                    p.setColor(tint);
                    canvas.drawRoundRect(1*d, 3*d, w - 5*d, h - 3*d, 3*d, 3*d, p);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawRoundRect(w - 4*d, 6.5f*d, w - 1*d, h - 6.5f*d, 1*d, 1*d, p);
                    float left = 4*d;
                    float right = (w - 5*d) - 4*d;
                    float barW = (right - left) / 4.2f;
                    for (int i = 0; i < 4; i++) {
                        float bx = left + i * (barW + 1*d);
                        boolean on = (i + 1) <= Math.ceil(frac * 4);
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(1.2f * d);
                        p.setColor(on ? fillColor : ((tint & 0x00FFFFFF) | 0x55000000));
                        canvas.drawRoundRect(bx, 5.2f*d, bx + barW * 0.75f, h - 5.2f*d, 0.8f*d, 0.8f*d, p);
                    }

                } else if ("heart".equals(style)) {
                    Path heart = new Path();
                    float cx = w / 2f;
                    float topY = h * 0.28f;
                    heart.moveTo(cx, h * 0.92f);
                    heart.cubicTo(cx - w*0.55f, h*0.55f, cx - w*0.35f, topY - h*0.15f, cx, topY + h*0.08f);
                    heart.cubicTo(cx + w*0.35f, topY - h*0.15f, cx + w*0.55f, h*0.55f, cx, h * 0.92f);
                    heart.close();

                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.8f * d);
                    p.setColor(tint);
                    canvas.drawPath(heart, p);

                    canvas.save();
                    canvas.clipRect(0, h - (h * frac), w, h);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(fillColor);
                    canvas.drawPath(heart, p);
                    canvas.restore();

                } else {
                    // iOS 16 Horizontal (eks Stock ROM)
                    float radius = (h - 5.6f*d) / 2f;
                    float left = 1.0f*d, right = w - 5.0f*d;
                    int outlineColor = charging ? fillColor : tint;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.7f * d);
                    p.setColor(outlineColor);
                    canvas.drawRoundRect(left, 2.8f*d, right, h - 2.8f*d, radius, radius, p);
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawRoundRect(right, h * 0.38f, w - 0.8f*d, h * 0.62f, 1.2f*d, 1.2f*d, p);
                    float inL = left + 2.6f*d, inR = right - 2.6f*d;
                    float fw = Math.max(0f, inR - inL) * frac;
                    if (fw > 1.2f*d) {
                        p.setColor(fillColor);
                        canvas.drawRoundRect(inL, 4.8f*d, inL + fw, h - 4.8f*d,
                                Math.max(1f, radius - 1.6f*d), Math.max(1f, radius - 1.6f*d), p);
                    }
                }

                if (drawInsidePercent && !"stock17".equals(style)) {
                    String txt = level + "%";
                    float ts = insideTextSizeSp * d;
                    textPaint.setTextSize(ts);
                    float maxW = w * 0.72f;
                    float mw = textPaint.measureText(txt);
                    if (mw > maxW && mw > 0) {
                        ts = ts * (maxW / mw);
                        textPaint.setTextSize(ts);
                    }
                    Paint.FontMetrics fm = textPaint.getFontMetrics();
                    float baseline = h / 2f - (fm.ascent + fm.descent) / 2f;

                    textPaint.setStyle(Paint.Style.STROKE);
                    textPaint.setStrokeWidth(Math.max(1f, 1.6f * d));
                    textPaint.setColor(Color.parseColor("#AA000000"));
                    canvas.drawText(txt, w / 2f, baseline, textPaint);

                    textPaint.setStyle(Paint.Style.FILL);
                    textPaint.setColor(tint);
                    canvas.drawText(txt, w / 2f, baseline, textPaint);
                }
            } catch (Throwable ignored) {}
        }
    }
}
