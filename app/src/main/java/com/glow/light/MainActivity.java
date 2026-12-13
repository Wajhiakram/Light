package com.glow.light;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(60, 60, 60, 60);

        TextView t = new TextView(this);
        t.setText("💡 Glow Light");
        t.setTextSize(30);
        t.setGravity(Gravity.CENTER);
        root.addView(t);

        TextView info = new TextView(this);
        info.setText("Step 1: Overlay permission do\nStep 2: Brightness permission do\nStep 3: Light Start karo");
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, 30, 0, 30);
        root.addView(info);

        root.addView(btn("1. Overlay Permission", v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } else toast("Overlay permission already hai ✅");
        }));
        root.addView(btn("2. Brightness Permission", v -> {
            if (!Settings.System.canWrite(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } else toast("Brightness permission already hai ✅");
        }));
        root.addView(btn("3. START Light", v -> {
            if (!Settings.canDrawOverlays(this)) { toast("Pehle Overlay permission do"); return; }
            Intent i = new Intent(this, GlowService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            toast("Light chalu ✅ Home pe jao");
        }));
        root.addView(btn("STOP Light", v -> stopService(new Intent(this, GlowService.class))));
        setContentView(root);
    }

    private Button btn(String text, android.view.View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(l);
        return b;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
