package com.glow.light;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class GlowService extends Service {
    private WindowManager wm;
    private EdgeView edge;
    private LinearLayout box;
    private BulbView bulb;
    private LinearLayout panel;
    private SeekBar seek;
    private WindowManager.LayoutParams edgeLp, boxLp;
    private int level = 60; // 1..100
    private SharedPreferences sp;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        sp = getSharedPreferences("glow", MODE_PRIVATE);
        level = sp.getInt("level", 60);
        startAsForeground();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        addEdge();
        addBulb();
        apply();
    }

    private void startAsForeground() {
        String ch = "glow";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(ch, "Glow Light", NotificationManager.IMPORTANCE_LOW));
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, ch)
                .setContentTitle("Glow Light chalu hai")
                .setContentText("Tap karke app kholo")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentIntent(pi).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void addEdge() {
        edge = new EdgeView(this);
        edgeLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        wm.addView(edge, edgeLp);
    }

    private void addBulb() {
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        bulb = new BulbView(this);
        box.addView(bulb, new LinearLayout.LayoutParams(dp(64), dp(64)));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawableBg(panel);
        seek = new SeekBar(this);
        seek.setMax(99);
        seek.setProgress(level - 1);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { level = p + 1; apply(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) { sp.edit().putInt("level", level).apply(); }
        });
        panel.addView(seek, new LinearLayout.LayoutParams(dp(200), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView off = new TextView(this);
        off.setText("✖ Band karo");
        off.setTextColor(Color.WHITE);
        off.setGravity(Gravity.CENTER);
        off.setPadding(0, dp(6), 0, dp(4));
        off.setOnClickListener(v -> stopSelf());
        panel.addView(off);
        panel.setVisibility(View.GONE);
        box.addView(panel);

        boxLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        boxLp.gravity = Gravity.TOP | Gravity.START;
        boxLp.x = dp(20);
        boxLp.y = dp(120);
        wm.addView(box, boxLp);

        bulb.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy; float tx, ty; boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = boxLp.x; sy = boxLp.y; tx = e.getRawX(); ty = e.getRawY(); moved = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - tx, dy = e.getRawY() - ty;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) moved = true;
                        if (moved) { boxLp.x = (int) (sx + dx); boxLp.y = (int) (sy + dy); wm.updateViewLayout(box, boxLp); }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            panel.setVisibility(panel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                            wm.updateViewLayout(box, boxLp);
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void GradientDrawableBg(View v) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(Color.argb(200, 20, 20, 20));
        g.setCornerRadius(dp(16));
        v.setBackground(g);
    }

    private void apply() {
        bulb.invalidate();
        edge.invalidate();
        // Phone ki asli brightness
        if (Settings.System.canWrite(this)) {
            try {
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS,
                        Math.max(1, level * 255 / 100));
            } catch (Exception ignored) {}
        }
        // Fallback: overlay window ki brightness
        edgeLp.screenBrightness = Math.max(0.01f, level / 100f);
        try { wm.updateViewLayout(edge, edgeLp); } catch (Exception ignored) {}
    }

    @Override
    public void onDestroy() {
        try { wm.removeView(edge); } catch (Exception ignored) {}
        try { wm.removeView(box); } catch (Exception ignored) {}
        super.onDestroy();
    }

    // ---- Chamakta hua bulb ----
    private class BulbView extends View {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        BulbView(Context c) { super(c); setLayerType(LAYER_TYPE_SOFTWARE, null); }
        @Override protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = getWidth() / 2f;
            float a = level / 100f;
            p.setShader(new RadialGradient(cx, cy, r,
                    new int[]{Color.argb((int) (255 * a), 255, 220, 80), Color.argb((int) (140 * a), 255, 190, 0), Color.TRANSPARENT},
                    new float[]{0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, r, p);
            p.setShader(null);
            p.setColor(Color.argb(235, 255, 200, 0));
            c.drawCircle(cx, cy, r * 0.5f, p);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(r * 0.62f);
            c.drawText("💡", cx, cy + r * 0.2f, p);
        }
    }

    // ---- Poori screen ke kinaron pe glow ----
    private class EdgeView extends View {
        Paint p = new Paint();
        EdgeView(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float t = dp(10) + dp(40) * (level / 100f);
            int a = (int) (230 * (level / 100f));
            int col = Color.argb(a, 255, 210, 60), none = Color.argb(0, 255, 210, 60);
            p.setShader(new LinearGradient(0, 0, 0, t, col, none, Shader.TileMode.CLAMP)); c.drawRect(0, 0, w, t, p);
            p.setShader(new LinearGradient(0, h, 0, h - t, col, none, Shader.TileMode.CLAMP)); c.drawRect(0, h - t, w, h, p);
            p.setShader(new LinearGradient(0, 0, t, 0, col, none, Shader.TileMode.CLAMP)); c.drawRect(0, 0, t, h, p);
            p.setShader(new LinearGradient(w, 0, w - t, 0, col, none, Shader.TileMode.CLAMP)); c.drawRect(w - t, 0, w, h, p);
        }
    }
}
