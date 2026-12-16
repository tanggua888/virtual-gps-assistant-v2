package com.example.virtualgps;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.location.Location;
import android.location.LocationManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import android.view.View;
import android.graphics.Color;
import android.content.Context;
import android.provider.Settings;
import android.app.AppOpsManager;
import android.os.Process;
import java.util.Locale;

public class MainActivity extends Activity {
    private LocationManager lm;
    private WebView map;
    private EditText latBox, lonBox, accuracyBox, speedBox, bearingBox;
    private TextView status;
    private Button startButton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;
    private double lat = 39.9042, lon = 116.4074;
    private float accuracy = 5f, speed = 0f, bearing = 0f;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!running) return;
            pushLocation();
            handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        lm = (LocationManager)getSystemService(LOCATION_SERVICE);
        buildUi();
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(12, 8, 12, 8);
        page.setBackgroundColor(Color.WHITE);

        TextView heading = new TextView(this);
        heading.setText("虚拟 GPS 助手 2.0");
        heading.setTextSize(21);
        heading.setTextColor(Color.BLACK);
        heading.setPadding(4, 4, 4, 8);
        page.addView(heading);

        status = new TextView(this);
        status.setText("状态：未启动。请先在开发者选项中选择本应用。");
        status.setTextColor(Color.DKGRAY);
        status.setPadding(4, 4, 4, 8);
        page.addView(status);

        map = new WebView(this);
        map.getSettings().setJavaScriptEnabled(true);
        map.getSettings().setDomStorageEnabled(true);
        map.setWebChromeClient(new WebChromeClient());
        map.setWebViewClient(new WebViewClient());
        map.addJavascriptInterface(new MapBridge(), "AndroidMap");
        page.addView(map, new LinearLayout.LayoutParams(-1, 0, 1f));
        map.loadUrl("file:///android_asset/map.html");

        LinearLayout coords = new LinearLayout(this);
        coords.setOrientation(LinearLayout.HORIZONTAL);
        latBox = field("纬度", "39.9042");
        lonBox = field("经度", "116.4074");
        coords.addView(latBox, new LinearLayout.LayoutParams(0, -2, 1));
        coords.addView(lonBox, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(coords);

        LinearLayout params = new LinearLayout(this);
        params.setOrientation(LinearLayout.HORIZONTAL);
        accuracyBox = field("精度(m)", "5");
        speedBox = field("速度(m/s)", "0");
        bearingBox = field("方向(°)", "0");
        params.addView(accuracyBox, new LinearLayout.LayoutParams(0, -2, 1));
        params.addView(speedBox, new LinearLayout.LayoutParams(0, -2, 1));
        params.addView(bearingBox, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(params);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button choose = new Button(this);
        choose.setText("应用坐标");
        choose.setOnClickListener(v -> readFields());
        actions.addView(choose, new LinearLayout.LayoutParams(0, -2, 1));
        startButton = new Button(this);
        startButton.setText("开始模拟");
        startButton.setOnClickListener(v -> toggleSimulation());
        actions.addView(startButton, new LinearLayout.LayoutParams(0, -2, 1));
        Button settings = new Button(this);
        settings.setText("开发者设置");
        settings.setOnClickListener(v -> {
            try { startActivity(new android.content.Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
            catch (Exception e) { startActivity(new android.content.Intent(Settings.ACTION_SETTINGS)); }
        });
        actions.addView(settings, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(actions);

        TextView note = new TextView(this);
        note.setText("仅用于自有或获授权设备的软件测试。模拟位置带有系统标记，第三方应用可能拒绝使用。地图需要网络。");
        note.setTextSize(11);
        note.setTextColor(Color.GRAY);
        page.addView(note);

        setContentView(page);
    }

    private EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setText(value);
        e.setTextSize(13);
        e.setHint(hint);
        e.setInputType(8194 | 4096);
        return e;
    }

    private void readFields() {
        try {
            lat = Double.parseDouble(latBox.getText().toString().trim());
            lon = Double.parseDouble(lonBox.getText().toString().trim());
            accuracy = Float.parseFloat(accuracyBox.getText().toString().trim());
            speed = Float.parseFloat(speedBox.getText().toString().trim());
            bearing = Float.parseFloat(bearingBox.getText().toString().trim());
            if (lat < -90 || lat > 90 || lon < -180 || lon > 180 || accuracy <= 0 || speed < 0) throw new Exception();
            if (running) pushLocation();
            status.setText(String.format(Locale.US, "坐标已应用：%.6f, %.6f", lat, lon));
            map.evaluateJavascript("setPin(" + lat + "," + lon + ")", null);
        } catch (Exception ex) {
            status.setText("输入无效：请检查经纬度、精度和速度。");
        }
    }

    private boolean mockAllowed() {
        try {
            AppOpsManager ops = (AppOpsManager)getSystemService(Context.APP_OPS_SERVICE);
            int mode = ops.checkOpNoThrow("android:mock_location", Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) { return false; }
    }

    private void toggleSimulation() {
        if (running) {
            stopSimulation();
            return;
        }
        readFields();
        if (!mockAllowed()) {
            status.setText("尚未获得模拟位置授权。请到开发者选项→选择模拟位置信息应用→虚拟 GPS 助手。");
            return;
        }
        try {
            try { lm.removeTestProvider(LocationManager.GPS_PROVIDER); } catch (Exception ignored) {}
            lm.addTestProvider(LocationManager.GPS_PROVIDER, false, false, false, false, true, true, true, 1, 1);
            lm.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true);
            running = true;
            startButton.setText("停止模拟");
            pushLocation();
            handler.postDelayed(ticker, 1000);
            status.setText("模拟运行中：GPS 测试坐标每秒更新。");
        } catch (SecurityException e) {
            status.setText("系统拒绝模拟位置授权。请重新检查开发者选项中的模拟位置应用。");
            running = false;
        } catch (Exception e) {
            status.setText("启动失败：" + e.getClass().getSimpleName() + " / " + e.getMessage());
            running = false;
        }
    }

    private void pushLocation() {
        try {
            Location loc = new Location(LocationManager.GPS_PROVIDER);
            loc.setLatitude(lat);
            loc.setLongitude(lon);
            loc.setAccuracy(accuracy);
            loc.setTime(System.currentTimeMillis());
            loc.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
            loc.setSpeed(speed);
            loc.setBearing(bearing);
            loc.setAltitude(0);
            lm.setTestProviderLocation(LocationManager.GPS_PROVIDER, loc);
        } catch (Exception e) {
            status.setText("更新失败：" + e.getClass().getSimpleName() + " / " + e.getMessage());
            stopSimulation();
        }
    }

    private void stopSimulation() {
        handler.removeCallbacks(ticker);
        running = false;
        startButton.setText("开始模拟");
        try {
            lm.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false);
            lm.removeTestProvider(LocationManager.GPS_PROVIDER);
        } catch (Exception ignored) {}
        status.setText("模拟已停止。");
    }

    private class MapBridge {
        @JavascriptInterface public void selectPoint(double a, double b) {
            runOnUiThread(() -> {
                lat = a; lon = b;
                latBox.setText(String.format(Locale.US, "%.6f", a));
                lonBox.setText(String.format(Locale.US, "%.6f", b));
                status.setText(String.format(Locale.US, "地图选点：%.6f, %.6f", a, b));
            });
        }
    }

    @Override protected void onDestroy() {
        stopSimulation();
        if (map != null) map.destroy();
        super.onDestroy();
    }
}
