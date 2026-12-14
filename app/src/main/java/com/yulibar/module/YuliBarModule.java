package com.yulibar.module;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.net.TrafficStats;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.bluetooth.BluetoothAdapter;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public final class YuliBarModule extends XposedModule {

    private static final String TAG = "YULI_BAR_DUAL";
    private static final int SYSTEM_ICONS_ID = 0x7f0b0958;

    @Override
    public void onPackageReady(
            XposedModuleInterface.PackageReadyParam param) {
        super.onPackageReady(param);

        if (!"com.android.systemui".equals(param.getPackageName())) return;

        try {
            Class<?> cls = param.getClassLoader().loadClass(
                "com.android.systemui.statusbar.phone.PhoneStatusBarView"
            );

            java.lang.reflect.Method method =
                cls.getDeclaredMethod("onAttachedToWindow");

            hook(method).intercept(chain -> {
                Object result = chain.proceed();

                try {
                    install((View) chain.getThisObject());
                } catch (Throwable t) {
                    android.util.Log.e(TAG, "Install failed", t);
                }

                return result;
            });

            android.util.Log.i(TAG, "Hook installed");
        } catch (Throwable t) {
            android.util.Log.e(TAG, "Hook failed", t);
        }
    }

    private void install(View bar) {
        int id = bar.getResources().getIdentifier(
            "system_icons", "id", "com.android.systemui"
        );
        if (id == 0) id = SYSTEM_ICONS_ID;

        View target = bar.findViewById(id);
        if (!(target instanceof LinearLayout)) return;

        LinearLayout icons = (LinearLayout) target;
        if (icons.findViewWithTag(TAG) != null) return;

        // Pertahankan StatusIconContainer untuk notifikasi.
        if (icons.getChildCount() > 1) {
            icons.getChildAt(1).setVisibility(View.GONE);
        }

        DualBarView dual = new DualBarView(bar.getContext());
        dual.setTag(TAG);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            );
        lp.gravity = Gravity.CENTER_VERTICAL;
        icons.addView(dual, lp);

        android.util.Log.i(TAG, "Dual bar attached");
    }

    private static int dp(Context c, float value) {
        return (int) (value *
            c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class DualBarView extends LinearLayout {
        private final TextView batteryText;
        private final TextView speedText;
        private final Handler handler = new Handler(Looper.getMainLooper());

        private long lastRx;
        private long lastTx;

        private final Runnable speedUpdater = new Runnable() {
            @Override
            public void run() {
                long rx = TrafficStats.getTotalRxBytes();
                long tx = TrafficStats.getTotalTxBytes();

                if (lastRx > 0 && lastTx > 0) {
                    long rate = Math.max(0,
                        (rx - lastRx + tx - lastTx));

                    speedText.setText(formatSpeed(rate));
                }

                lastRx = rx;
                lastTx = tx;
                handler.postDelayed(this, 1000);
            }
        };

        DualBarView(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
            setPadding(dp(context, 5), 0, dp(context, 7), 0);
            setClipChildren(false);
            setClipToPadding(false);

            LinearLayout top = new LinearLayout(context);
            top.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);

            BatteryIcon battery = new BatteryIcon(context);
            top.addView(battery, new LayoutParams(
                dp(context, 29), dp(context, 19)));

            batteryText = text(context, "11%", 17, true);
            LayoutParams bp = new LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            bp.leftMargin = dp(context, 5);
            top.addView(batteryText, bp);

            LinearLayout bottom = new LinearLayout(context);
            bottom.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);

            speedText = text(context, "0KB/s", 13, false);
            bottom.addView(speedText);

            addGap(context, bottom, 5);
            bottom.addView(text(context, "↑↓", 17, true));

            addGap(context, bottom, 5);
            bottom.addView(text(context, "ᛒ", 21, true));

            addGap(context, bottom, 4);
            bottom.addView(new SignalIcon(context),
                new LayoutParams(dp(context, 25), dp(context, 19)));

            addGap(context, bottom, 5);
            bottom.addView(new WifiIcon(context),
                new LayoutParams(dp(context, 25), dp(context, 19)));

            addView(top, new LayoutParams(
                LayoutParams.MATCH_PARENT, dp(context, 23)));
            addView(bottom, new LayoutParams(
                LayoutParams.MATCH_PARENT, dp(context, 22)));

            Intent batteryState = context.registerReceiver(
                null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

            if (batteryState != null) {
                int level = batteryState.getIntExtra("level", 0);
                int scale = batteryState.getIntExtra("scale", 100);
                if (scale > 0) level = level * 100 / scale;
                batteryText.setText(level + "%");
            }

            handler.post(speedUpdater);
        }

        private TextView text(Context c, String value,
                              int size, boolean bold) {
            TextView v = new TextView(c);
            v.setText(value);
            v.setTextColor(Color.BLACK);
            v.setTextSize(size);
            v.setGravity(Gravity.CENTER);
            if (bold) v.setTypeface(null, Typeface.BOLD);
            v.setIncludeFontPadding(false);
            return v;
        }

        private void addGap(Context c, LinearLayout row, int width) {
            View gap = new View(c);
            row.addView(gap, new LayoutParams(dp(c, width), 1));
        }

        private String formatSpeed(long bytes) {
            if (bytes >= 1024 * 1024)
                return String.format(java.util.Locale.US,
                    "%.1fMB/s", bytes / 1048576.0);
            if (bytes >= 1024)
                return String.format(java.util.Locale.US,
                    "%.0fKB/s", bytes / 1024.0);
            return bytes + "B/s";
        }
    }

    private static class BatteryIcon extends View {
        private final Paint p = new Paint(3);

        BatteryIcon(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth();
            float h = getHeight();

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.2f * d);
            p.setColor(Color.BLACK);
            canvas.drawRoundRect(1*d, 2*d, w-5*d, h-2*d,
                4*d, 4*d, p);

            p.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(w-4*d, 6*d, w-1*d, h-6*d,
                1*d, 1*d, p);

            p.setColor(Color.rgb(220, 35, 45));
            canvas.drawRoundRect(4*d, 5*d, 7*d, h-5*d,
                1*d, 1*d, p);
        }
    }

    private static class SignalIcon extends View {
        private final Paint p = new Paint(3);

        SignalIcon(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float d = getResources().getDisplayMetrics().density;
            p.setColor(Color.BLACK);
            p.setStyle(Paint.Style.FILL);

            for (int i = 0; i < 4; i++) {
                float left = (2 + i * 5) * d;
                float height = (5 + i * 4) * d;
                canvas.drawRoundRect(left, getHeight()-height,
                    left+3*d, getHeight()-1*d, 1*d, 1*d, p);
            }
        }
    }

    private static class WifiIcon extends View {
        private final Paint p = new Paint(3);

        WifiIcon(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float d = getResources().getDisplayMetrics().density;
            float cx = getWidth()/2f;
            float cy = getHeight()*0.42f;

            p.setColor(Color.BLACK);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.7f*d);
            p.setStrokeCap(Paint.Cap.ROUND);

            for (int i = 1; i <= 3; i++) {
                float r = i*5*d;
                RectF rect = new RectF(cx-r, cy-r,
                    cx+r, cy+r);
                canvas.drawArc(rect, 225, 90, false, p);
            }

            p.setStyle(Paint.Style.FILL);
            canvas.drawCircle(cx, getHeight()-3*d, 2*d, p);
        }
    }
}
