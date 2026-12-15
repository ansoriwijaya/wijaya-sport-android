package com.wijaya.gamespace;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int REQUEST_OVERLAY = 4101;
    private static final int REQUEST_NOTIFICATIONS = 4102;

    private TextView permissionStatus;
    private TextView serviceStatus;
    private boolean pendingOverlayPermission;

    private final int bg = Color.rgb(7, 17, 29);
    private final int surface = Color.rgb(15, 31, 48);
    private final int surface2 = Color.rgb(20, 42, 62);
    private final int cyan = Color.rgb(80, 223, 247);
    private final int white = Color.rgb(239, 248, 255);
    private final int muted = Color.rgb(150, 174, 194);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(bg);
        window.setNavigationBarColor(bg);
        window.getDecorView().setSystemUiVisibility(0);
        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(26), dp(22), dp(28));
        root.setBackgroundColor(bg);
        scroll.addView(root);

        TextView brand = text("W I J A Y A   /   G A M I N G   T O O L S", 11, cyan, true);
        brand.setLetterSpacing(0.08f);
        root.addView(brand, matchWrap());
        addSpace(root, 15);

        TextView title = text("GAME SPACE", 31, white, true);
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        root.addView(title, matchWrap());

        TextView subtitle = text("Panel gaming melayang untuk Android", 14, muted, false);
        root.addView(subtitle, matchWrap());
        addSpace(root, 24);

        LinearLayout hero = card(surface2, 22);
        root.addView(hero, matchWrap());
        hero.setPadding(dp(18), dp(20), dp(18), dp(20));

        TextView eyebrow = text("FLOATING CONTROL PANEL", 10, cyan, true);
        eyebrow.setLetterSpacing(0.09f);
        hero.addView(eyebrow, matchWrap());
        addSpace(hero, 10);

        TextView heroTitle = text("Kontrol cepat\ndi atas game.", 25, white, true);
        heroTitle.setLineSpacing(dp(2), 1f);
        hero.addView(heroTitle, matchWrap());

        TextView heroBody = text(
            "Aktifkan gelembung kecil, lalu buka panel tanpa harus keluar dari permainan.",
            13, muted, false
        );
        heroBody.setLineSpacing(dp(4), 1f);
        hero.addView(heroBody, matchWrap());
        addSpace(hero, 18);

        permissionStatus = text("Memeriksa izin overlay…", 12, muted, true);
        hero.addView(permissionStatus, matchWrap());
        serviceStatus = text("Panel belum aktif", 12, muted, false);
        hero.addView(serviceStatus, matchWrap());
        addSpace(hero, 16);

        TextView start = actionButton("AKTIFKAN FLOATING PANEL", cyan, Color.rgb(5, 24, 35));
        hero.addView(start, new LinearLayout.LayoutParams(-1, dp(54)));
        start.setOnClickListener(v -> activateOverlay());

        TextView stop = actionButton("MATIKAN PANEL", Color.rgb(37, 59, 76), white);
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(-1, dp(48));
        stopLp.topMargin = dp(10);
        hero.addView(stop, stopLp);
        stop.setOnClickListener(v -> stopOverlay());

        addSpace(root, 22);

        TextView toolsTitle = text("FITUR DI DALAM PANEL", 12, white, true);
        toolsTitle.setLetterSpacing(0.06f);
        root.addView(toolsTitle, matchWrap());
        addSpace(root, 10);

        LinearLayout tools = card(surface, 18);
        tools.setPadding(dp(16), dp(14), dp(16), dp(14));
        root.addView(tools, matchWrap());
        addToolRow(tools, "01", "Kontrol volume", "Naik, turun, dan mute audio game");
        addDivider(tools);
        addToolRow(tools, "02", "Stopwatch sesi", "Catat durasi bermain langsung dari panel");
        addDivider(tools);
        addToolRow(tools, "03", "Gelembung draggable", "Geser ke sisi layar dan sembunyikan panel");

        addSpace(root, 22);
        TextView howTitle = text("CARA MENGGUNAKAN", 12, white, true);
        howTitle.setLetterSpacing(0.06f);
        root.addView(howTitle, matchWrap());
        addSpace(root, 10);

        LinearLayout how = card(surface, 18);
        how.setPadding(dp(16), dp(15), dp(16), dp(15));
        root.addView(how, matchWrap());
        addStep(how, "1", "Izinkan tampil di atas aplikasi lain saat diminta.");
        addStep(how, "2", "Tekan Aktifkan Floating Panel.");
        addStep(how, "3", "Buka game favoritmu. Gelembung WG tetap berada di atas layar.");
        addStep(how, "4", "Ketuk gelembung untuk membuka panel. Tekan Matikan untuk menutupnya.");

        addSpace(root, 18);
        TextView note = text(
            "CATATAN JUJUR\nAplikasi ini menyediakan kontrol overlay, bukan overclock. " +
            "Aplikasi biasa tidak dapat menjamin kenaikan FPS, membersihkan RAM game lain, " +
            "atau memperbaiki ping. Sebagian game dapat membatasi overlay.",
            12, muted, false
        );
        note.setLineSpacing(dp(4), 1f);
        root.addView(note, matchWrap());

        TextView version = text("WIJAYA GAME SPACE  •  V1.0.0", 10, muted, true);
        version.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams versionLp = matchWrap();
        versionLp.topMargin = dp(28);
        root.addView(version, versionLp);

        setContentView(scroll);
        refreshStatus();
    }

    private void activateOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            pendingOverlayPermission = true;
            Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
            );
            startActivityForResult(intent, REQUEST_OVERLAY);
            return;
        }

        if (Build.VERSION.SDK_INT >= 33
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
            return;
        }
        startOverlayService();
    }

    private void startOverlayService() {
        if (!Settings.canDrawOverlays(this)) {
            refreshStatus();
            return;
        }
        Intent intent = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        refreshStatus();
    }

    private void stopOverlay() {
        stopService(new Intent(this, OverlayService.class));
        getSharedPreferences("game_space", MODE_PRIVATE)
            .edit().putBoolean("overlay_running", false).apply();
        refreshStatus();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OVERLAY) {
            pendingOverlayPermission = false;
            refreshStatus();
            if (Settings.canDrawOverlays(this)) {
                startOverlayService();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) {
            startOverlayService();
        }
    }

    private void refreshStatus() {
        if (permissionStatus == null) return;
        boolean allowed = Settings.canDrawOverlays(this);
        permissionStatus.setText(allowed ? "●  IZIN OVERLAY SUDAH AKTIF" : "○  IZIN OVERLAY BELUM AKTIF");
        permissionStatus.setTextColor(allowed ? cyan : Color.rgb(255, 190, 105));
        boolean running = getSharedPreferences("game_space", MODE_PRIVATE)
            .getBoolean("overlay_running", false);
        serviceStatus.setText(running ? "●  Floating panel sedang berjalan" : "Panel belum aktif");
        serviceStatus.setTextColor(running ? cyan : muted);
    }

    private void addToolRow(LinearLayout parent, String number, String heading, String detail) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(row, matchWrap());

        TextView num = text(number, 11, cyan, true);
        num.setGravity(Gravity.CENTER);
        GradientDrawable badge = rounded(Color.rgb(27, 69, 88), 10);
        num.setBackground(badge);
        row.addView(num, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(12), 0, 0, 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));
        copy.addView(text(heading, 14, white, true), matchWrap());
        TextView detailText = text(detail, 11, muted, false);
        LinearLayout.LayoutParams detailLp = matchWrap();
        detailLp.topMargin = dp(3);
        copy.addView(detailText, detailLp);
    }

    private void addStep(LinearLayout parent, String number, String copy) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.bottomMargin = dp(12);
        parent.addView(row, lp);
        TextView n = text(number, 12, cyan, true);
        row.addView(n, new LinearLayout.LayoutParams(dp(24), -2));
        TextView t = text(copy, 12, white, false);
        t.setLineSpacing(dp(2), 1f);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    private void addDivider(LinearLayout parent) {
        View line = new View(this);
        line.setBackgroundColor(Color.rgb(39, 59, 76));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        parent.addView(line, lp);
    }

    private TextView actionButton(String label, int fill, int foreground) {
        TextView view = text(label, 13, foreground, true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(rounded(fill, 15));
        view.setLetterSpacing(0.04f);
        return view;
    }

    private LinearLayout card(int color, int radius) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(rounded(color, radius));
        return layout;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setFontFeatureSettings("kern");
        if (bold) view.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void addSpace(LinearLayout parent, int height) {
        View spacer = new View(this);
        parent.addView(spacer, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
