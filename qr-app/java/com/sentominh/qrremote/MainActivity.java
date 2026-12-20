package com.sentominh.qrremote;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(Color.parseColor("#101214"));

        TextView tv = new TextView(this);
        tv.setText("Phone Remote QR\n\n"
                + "The QR code is shown at the top-right of the Projectivy home screen.\n"
                + "Scan it with your phone camera to open the web remote.\n\n"
                + RemoteConfig.REMOTE_URL + "\n\n"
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
