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
    private TextView infoView;
    private NetMonitor netMonitor;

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

        infoView = new TextView(this);
        infoView.setTextColor(Color.WHITE);
        infoView.setTextSize(20);
        infoView.setGravity(Gravity.CENTER);
        renderInfo();
        root.addView(infoView);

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

    private void renderInfo() {
        if (infoView == null) return;
        String url = NetInfo.remoteUrl(this);
        String where = url.isEmpty()
                ? "No network connection.\nConnect the projector to Wi-Fi (or a hotspot) and this\naddress updates automatically."
                : url;
        infoView.setText("Projector Remote (direct)\n\n"
                + "The projector runs its own phone remote web server.\n"
                + "Open this on your phone (same Wi-Fi / hotspot):\n\n"
                + where + "\n\n"
                + "The QR code at the top-right of the Projectivy home screen encodes this address\n"
                + "and follows Wi-Fi / IP changes automatically.\n"
                + "No PC or internet connection required.\n\n"
                + "If the QR does not appear, enable the accessibility service:\n"
                + "Settings > Accessibility > Phone Remote QR");
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderInfo();
        if (netMonitor == null) {
            netMonitor = new NetMonitor(this, this::renderInfo);
            netMonitor.start();
        }
    }

    @Override
    protected void onPause() {
        if (netMonitor != null) {
            netMonitor.stop();
            netMonitor = null;
        }
        super.onPause();
    }
}
