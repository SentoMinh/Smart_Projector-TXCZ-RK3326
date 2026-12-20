package com.sentominh.qrremote;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent svc = new Intent(this, RemoteKeeperService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
        RemoteServerManager.start(getApplicationContext());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(Color.parseColor("#101214"));

        TextView tv = new TextView(this);
        tv.setText("Projector Remote (direct)\n\n"
                + "The projector runs its own phone remote web server.\n"
                + "Open this on your phone (same Wi-Fi):\n\n"
                + NetInfo.remoteUrl() + "\n\n"
                + "The QR code at the top-right of the Projectivy home screen encodes this address.\n"
                + "No PC required.\n\n"
                + "If the QR does not appear, enable the accessibility service:\n"
                + "Settings > Accessibility > Phone Remote QR");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(20);
        tv.setGravity(Gravity.CENTER);
        root.addView(tv);

        Button btn = new Button(this);
        btn.setText("Accessibility settings");
        btn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(btn);

        Button btn2 = new Button(this);
        btn2.setText("Overlay permission settings");
        btn2.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        root.addView(btn2);

        setContentView(root);
    }
}
