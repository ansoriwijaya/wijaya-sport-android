package com.wijaya.gamespace;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(5, 13, 24);
    private final int surface = Color.rgb(14, 29, 46);
    private final int surface2 = Color.rgb(20, 43, 64);
    private final int cyan = Color.rgb(64, 225, 245);
    private final int white = Color.rgb(238, 247, 255);
    private final int muted = Color.rgb(148, 174, 197);
    private final int green = Color.rgb(91, 228, 177);

    private LinearLayout gameList;
    private TextView statBattery;
    private TextView statTemp;
    private TextView statRam;
    private TextView focusButton;
    private TextView overlayStatus;
    private SeekBar brightnessBar;
    private TextView brightnessValue;
    private boolean showAllApps = false;
    private boolean ignoreBrightnessCallback = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.setStatusBarColor(bg);
        w.setNavigationBarColor(bg);
        w.getDecorView().setSystemUiVisibility(0);
        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDeviceStats();
        refreshFocusButton();
        refreshOverlayStatus();
        refreshBrightness();
        if (gameList != null) renderGames();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(22), dp(20), dp(30));
        root.setBackgroundColor(bg);
        scroll.addView(root);

        TextView eyebrow = text("W I J A Y A   /   X   E D I T I O N", 10, cyan, true);
        eyebrow.setLetterSpacing(.12f);
        root.addView(eyebrow, match());
        space(root, 9);

        TextView title = text("GAME SPACE X", 30, white, true);
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        root.addView(title, match());
        root.addView(text("Gaming command center  •  Android", 13, muted, false), match());
        space(root, 18);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(stats, match());
        statBattery = statCard(stats, "BATERAI", "--", "daya");
        statTemp = statCard(stats, "SUHU", "--", "baterai");
        statRam = statCard(stats, "RAM TERSEDIA", "--", "sistem");

        space(root, 18);
        LinearLayout hero = card(surface2, 20);
        hero.setPadding(dp(17), dp(18), dp(17), dp(18));
        root.addView(hero, match());
        TextView heroTag = text("GAMING SESSION CONTROL", 10, cyan, true);
        heroTag.setLetterSpacing(.08f);
        hero.addView(heroTag, match());
        space(hero, 7);
        hero.addView(text("Persiapkan. Fokus. Main.", 21, white, true), match());
        TextView heroBody = text(
            "Kelola game, kurangi gangguan, dan buka panel gaming kapan saja.",
            12, muted, false
        );
        heroBody.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams bodyLp = match();
        bodyLp.topMargin = dp(5);
        hero.addView(heroBody, bodyLp);
        space(hero, 14);

        LinearLayout heroButtons = new LinearLayout(this);
        heroButtons.setOrientation(LinearLayout.HORIZONTAL);
        hero.addView(heroButtons, match());
        TextView startOverlay = button("AKTIFKAN PANEL", cyan, Color.rgb(4, 25, 35));
        heroButtons.addView(startOverlay, new LinearLayout.LayoutParams(0, dp(48), 1f));
        startOverlay.setOnClickListener(v -> activateOverlay());
        TextView stopOverlay = button("MATIKAN", Color.rgb(41, 61, 80), white);
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        stopLp.leftMargin = dp(8);
        heroButtons.addView(stopOverlay, stopLp);
        stopOverlay.setOnClickListener(v -> stopOverlay());
        overlayStatus = text("Panel belum aktif", 11, muted, false);
        LinearLayout.LayoutParams osLp = match();
        osLp.topMargin = dp(10);
        hero.addView(overlayStatus, osLp);

        sectionTitle(root, "GAME LIBRARY", "Game yang terpasang di perangkat");
        LinearLayout library = card(surface, 18);
        library.setPadding(dp(14), dp(14), dp(14), dp(14));
        root.addView(library, match());
        LinearLayout libraryHeader = new LinearLayout(this);
        libraryHeader.setGravity(Gravity.CENTER_VERTICAL);
        library.addView(libraryHeader, match());
        TextView libraryLabel = text("APLIKASI SIAP DIMAINKAN", 10, cyan, true);
        libraryLabel.setLetterSpacing(.04f);
        libraryHeader.addView(libraryLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView refresh = button("↻", surface2, white);
        libraryHeader.addView(refresh, new LinearLayout.LayoutParams(dp(38), dp(34)));
        refresh.setOnClickListener(v -> renderGames());
        TextView toggleApps = text("Tampilkan semua aplikasi", 11, muted, true);
        LinearLayout.LayoutParams toggleLp = match();
        toggleLp.topMargin = dp(10);
        library.addView(toggleApps, toggleLp);
        toggleApps.setOnClickListener(v -> {
            showAllApps = !showAllApps;
            toggleApps.setText(showAllApps ? "Tampilkan kategori game saja" : "Tampilkan semua aplikasi");
            renderGames();
        });
        gameList = new LinearLayout(this);
        gameList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams glp = match();
        glp.topMargin = dp(8);
        library.addView(gameList, glp);

        sectionTitle(root, "MODE KOMPETITIF", "Persiapan yang bekerja melalui izin Android");
        LinearLayout focus = card(surface, 18);
        focus.setPadding(dp(15), dp(15), dp(15), dp(15));
        root.addView(focus, match());
        LinearLayout focusHead = new LinearLayout(this);
        focusHead.setGravity(Gravity.CENTER_VERTICAL);
        focus.addView(focusHead, match());
        LinearLayout focusCopy = new LinearLayout(this);
        focusCopy.setOrientation(LinearLayout.VERTICAL);
        focusHead.addView(focusCopy, new LinearLayout.LayoutParams(0, -2, 1f));
        focusCopy.addView(text("FOCUS SHIELD", 14, white, true), match());
        focusCopy.addView(text("Heningkan notifikasi selama sesi bermain", 11, muted, false), match());
        focusButton = button("AKTIFKAN FOKUS", surface2, cyan);
        focusHead.addView(focusButton, new LinearLayout.LayoutParams(dp(142), dp(42)));
        focusButton.setOnClickListener(v -> toggleFocusMode());
        space(focus, 9);
        TextView focusNote = text(
            "Memerlukan akses Jangan Ganggu. Mode ini dapat dipulihkan ke pengaturan sebelumnya dari tombol yang sama.",
            10, muted, false
        );
        focusNote.setLineSpacing(dp(3), 1f);
        focus.addView(focusNote, match());

        sectionTitle(root, "DISPLAY TUNING", "Kontrol kecerahan layar");
        LinearLayout display = card(surface, 18);
        display.setPadding(dp(15), dp(14), dp(15), dp(14));
        root.addView(display, match());
        LinearLayout displayHead = new LinearLayout(this);
        displayHead.setGravity(Gravity.CENTER_VERTICAL);
        display.addView(displayHead, match());
        displayHead.addView(text("Kecerahan layar", 13, white, true), new LinearLayout.LayoutParams(0, -2, 1f));
        brightnessValue = text("--%", 13, cyan, true);
        displayHead.addView(brightnessValue, wrap());
        brightnessBar = new SeekBar(this);
        brightnessBar.setMax(100);
        brightnessBar.setProgressTintList(android.content.res.ColorStateList.valueOf(cyan));
        brightnessBar.setThumbTintList(android.content.res.ColorStateList.valueOf(white));
        LinearLayout.LayoutParams seekLp = match();
        seekLp.topMargin = dp(7);
        display.addView(brightnessBar, seekLp);
        brightnessBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                brightnessValue.setText(progress + "%");
                if (fromUser && !ignoreBrightnessCallback && Settings.System.canWrite(MainActivity.this)) {
                    int level = Math.max(5, Math.min(255, Math.round(progress * 2.55f)));
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, level);
                }
            }
        });
        TextView brightnessPermission = button("IZINKAN KONTROL KECERAHAN", surface2, cyan);
        LinearLayout.LayoutParams bp = match();
        bp.topMargin = dp(8);
        display.addView(brightnessPermission, bp);
        brightnessPermission.setOnClickListener(v -> requestBrightnessPermission());

        sectionTitle(root, "VOICE FX STUDIO", "Eksperimen efek suara dari rekaman");
        LinearLayout voice = card(surface, 18);
        voice.setPadding(dp(15), dp(15), dp(15), dp(15));
        root.addView(voice, match());
        voice.addView(text("VOICE LAB", 15, white, true), match());
        TextView voiceBody = text(
            "Rekam suara, lalu dengarkan versi Deep, High, atau Chipmunk. Hasilnya diproses di aplikasi dan bukan mikrofon virtual untuk voice chat game.",
            11, muted, false
        );
        voiceBody.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams vb = match();
        vb.topMargin = dp(5);
        voice.addView(voiceBody, vb);
        TextView openVoice = button("BUKA VOICE FX STUDIO", cyan, Color.rgb(4, 25, 35));
        LinearLayout.LayoutParams ov = match();
        ov.topMargin = dp(12);
        voice.addView(openVoice, ov);
        openVoice.setOnClickListener(v -> startActivity(new Intent(this, VoiceFxActivity.class)));

        sectionTitle(root, "TOOLS & DEVICE CARE", "Pintasan ke pengaturan resmi perangkat");
        LinearLayout tools = card(surface, 18);
        tools.setPadding(dp(13), dp(12), dp(13), dp(12));
        root.addView(tools, match());
        addTool(tools, "Kelola aplikasi", "Lihat info aplikasi dan hentikan manual dari halaman sistem", "BUKA", () ->
            startActivity(new Intent(Settings.ACTION_APPLICATION_SETTINGS)));
        line(tools);
        addTool(tools, "Pengaturan baterai", "Periksa pemakaian daya dan aplikasi boros", "BUKA", () ->
            openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS));
        line(tools);
        addTool(tools, "Info perangkat", "Buka informasi perangkat dan status sistem", "BUKA", () ->
            openSettings(Settings.ACTION_DEVICE_INFO_SETTINGS, Settings.ACTION_SETTINGS));

        space(root, 18);
        TextView honesty = text(
            "CATATAN TEKNIS\nGame Space X tidak melakukan overclock atau memalsukan FPS. Android tidak memberi APK biasa hak untuk mematikan paksa aplikasi lain. Voice FX saat ini bekerja pada rekaman di studio, bukan sebagai mikrofon virtual di game. Data suhu berasal dari sensor baterai yang dilaporkan sistem.",
            10, muted, false
        );
        honesty.setLineSpacing(dp(4), 1f);
        root.addView(honesty, match());

        TextView version = text("WIJAYA GAME SPACE X  •  V2.0.0", 10, muted, true);
        version.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams versionLp = match();
        versionLp.topMargin = dp(24);
        root.addView(version, versionLp);

        setContentView(scroll);
        renderGames();
        refreshDeviceStats();
        refreshFocusButton();
        refreshOverlayStatus();
        refreshBrightness();
    }

    private void renderGames() {
        if (gameList == null) return;
        gameList.removeAllViews();
        Intent query = new Intent(Intent.ACTION_MAIN, null);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = getPackageManager().queryIntentActivities(query, 0);
        ArrayList<ResolveInfo> userApps = new ArrayList<>();
        ArrayList<ResolveInfo> games = new ArrayList<>();
        for (ResolveInfo info : found) {
            if (info.activityInfo == null || info.activityInfo.packageName.equals(getPackageName())) continue;
            ApplicationInfo app = info.activityInfo.applicationInfo;
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0) userApps.add(info);
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && app.category == ApplicationInfo.CATEGORY_GAME) {
                games.add(info);
            }
        }
        Comparator<ResolveInfo> byName = (a, b) -> Collator.getInstance(new Locale("id", "ID"))
            .compare(String.valueOf(a.loadLabel(getPackageManager())), String.valueOf(b.loadLabel(getPackageManager())));
        Collections.sort(userApps, byName);
        Collections.sort(games, byName);

        List<ResolveInfo> shown = showAllApps || games.isEmpty() ? userApps : games;
        if (shown.isEmpty()) {
            gameList.addView(text("Belum ada aplikasi yang bisa ditampilkan.", 11, muted, false), match());
            return;
        }

        if (games.isEmpty() && !showAllApps) {
            TextView note = text("Kategori game tidak terdeteksi otomatis. Berikut aplikasi pengguna yang bisa dibuka.", 10, muted, false);
            note.setLineSpacing(dp(2), 1f);
            gameList.addView(note, match());
        }

        int count = 0;
        for (ResolveInfo info : shown) {
            if (count >= 30) break;
            addGameRow(info);
            count++;
        }
        if (shown.size() > 30) {
            TextView more = text("Menampilkan 30 dari " + shown.size() + " aplikasi.", 10, muted, false);
            LinearLayout.LayoutParams mp = match();
            mp.topMargin = dp(6);
            gameList.addView(more, mp);
        }
    }

    private void addGameRow(ResolveInfo info) {
        String packageName = info.activityInfo.packageName;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rp = match();
        rp.topMargin = dp(9);
        gameList.addView(row, rp);

        ImageView icon = new ImageView(this);
        try { icon.setImageDrawable(info.loadIcon(getPackageManager())); }
        catch (Exception ignored) { }
        row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(10), 0, dp(5), 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));
        copy.addView(text(String.valueOf(info.loadLabel(getPackageManager())), 12, white, true), match());
        TextView packageText = text(packageName, 8, muted, false);
        packageText.setMaxLines(1);
        packageText.setSingleLine(true);
        copy.addView(packageText, match());

        TextView infoButton = button("INFO", surface2, muted);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(45), dp(34));
        ilp.leftMargin = dp(4);
        row.addView(infoButton, ilp);
        infoButton.setOnClickListener(v -> openAppInfo(packageName));

        TextView launch = button("MAIN", Color.rgb(24, 83, 102), cyan);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(55), dp(34));
        llp.leftMargin = dp(5);
        row.addView(launch, llp);
        launch.setOnClickListener(v -> launchGame(packageName));
    }

    private void launchGame(String packageName) {
        try {
            if (Settings.canDrawOverlays(this)) startOverlayService();
            Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launch != null) startActivity(launch);
            else openAppInfo(packageName);
        } catch (Exception e) {
            openAppInfo(packageName);
        }
    }

    private void openAppInfo(String packageName) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + packageName));
        startActivity(intent);
    }

    private void activateOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(permission);
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 3001);
            return;
        }
        startOverlayService();
        refreshOverlayStatus();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 3001) {
            startOverlayService();
            refreshOverlayStatus();
        }
    }

    private void startOverlayService() {
        if (!Settings.canDrawOverlays(this)) return;
        Intent service = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service);
        else startService(service);
    }

    private void stopOverlay() {
        stopService(new Intent(this, OverlayService.class));
        refreshOverlayStatus();
    }

    private void toggleFocusMode() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (!manager.isNotificationPolicyAccessGranted()) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            return;
        }
        android.content.SharedPreferences prefs = getSharedPreferences("gamespace_x", MODE_PRIVATE);
        boolean active = prefs.getBoolean("focus_active", false);
        try {
            if (!active) {
                prefs.edit().putInt("previous_filter", manager.getCurrentInterruptionFilter())
                    .putBoolean("focus_active", true).apply();
                manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            } else {
                int previous = prefs.getInt("previous_filter", NotificationManager.INTERRUPTION_FILTER_ALL);
                manager.setInterruptionFilter(previous);
                prefs.edit().putBoolean("focus_active", false).apply();
            }
        } catch (SecurityException ignored) { }
        refreshFocusButton();
    }

    private void refreshFocusButton() {
        if (focusButton == null) return;
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        boolean allowed = manager.isNotificationPolicyAccessGranted();
        boolean active = getSharedPreferences("gamespace_x", MODE_PRIVATE).getBoolean("focus_active", false);
        focusButton.setText(active ? "FOKUS AKTIF" : (allowed ? "AKTIFKAN FOKUS" : "IZINKAN DND"));
        focusButton.setTextColor(active ? green : cyan);
        focusButton.setBackground(round(active ? Color.rgb(24, 74, 65) : surface2, 11));
    }

    private void requestBrightnessPermission() {
        if (!Settings.System.canWrite(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } else {
            refreshBrightness();
        }
    }

    private void refreshBrightness() {
        if (brightnessBar == null || brightnessValue == null) return;
        boolean allowed = Settings.System.canWrite(this);
        try {
            int raw = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
            int pct = Math.max(0, Math.min(100, Math.round(raw / 2.55f)));
            ignoreBrightnessCallback = true;
            brightnessBar.setProgress(pct);
            brightnessValue.setText(pct + "%");
            ignoreBrightnessCallback = false;
            brightnessBar.setEnabled(allowed);
        } catch (Exception ignored) { }
    }

    private void refreshDeviceStats() {
        if (statBattery == null) return;
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = -1, temp = -1;
        if (battery != null) {
            int raw = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            level = scale > 0 ? Math.round(raw * 100f / scale) : raw;
            temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        }
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(memory);
        long availableMb = memory.availMem / (1024L * 1024L);
        statBattery.setText(level >= 0 ? level + "%" : "--");
        statTemp.setText(temp >= 0 ? String.format(Locale.US, "%.1f°", temp / 10f) : "--");
        statRam.setText(availableMb + " MB");
    }

    private void refreshOverlayStatus() {
        if (overlayStatus == null) return;
        boolean active = getSharedPreferences("game_space", MODE_PRIVATE).getBoolean("overlay_running", false);
        overlayStatus.setText(active ? "●  Floating panel aktif" : "○  Floating panel belum aktif");
        overlayStatus.setTextColor(active ? green : muted);
    }

    private void openSettings(String preferred, String fallback) {
        try { startActivity(new Intent(preferred)); }
        catch (Exception e) { startActivity(new Intent(fallback)); }
    }

    private TextView statCard(LinearLayout parent, String title, String value, String caption) {
        LinearLayout item = card(surface, 14);
        item.setPadding(dp(10), dp(12), dp(10), dp(11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(86), 1f);
        if (parent.getChildCount() > 0) lp.leftMargin = dp(7);
        parent.addView(item, lp);
        TextView t = text(title, 8, muted, true);
        t.setLetterSpacing(.03f);
        item.addView(t, match());
        TextView v = text(value, 17, cyan, true);
        LinearLayout.LayoutParams vp = match();
        vp.topMargin = dp(7);
        item.addView(v, vp);
        TextView c = text(caption, 8, muted, false);
        item.addView(c, match());
        if (title.equals("BATERAI")) statBattery = v;
        if (title.equals("SUHU")) statTemp = v;
        if (title.equals("RAM TERSEDIA")) statRam = v;
        return v;
    }

    private void sectionTitle(LinearLayout root, String title, String subtitle) {
        space(root, 22);
        TextView heading = text(title, 12, white, true);
        heading.setLetterSpacing(.06f);
        root.addView(heading, match());
        TextView sub = text(subtitle, 10, muted, false);
        LinearLayout.LayoutParams lp = match();
        lp.topMargin = dp(3);
        root.addView(sub, lp);
        space(root, 9);
    }

    private void addTool(LinearLayout parent, String title, String subtitle, String action, Runnable run) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, match());
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));
        copy.addView(text(title, 12, white, true), match());
        TextView detail = text(subtitle, 9, muted, false);
        LinearLayout.LayoutParams dl = match();
        dl.topMargin = dp(3);
        copy.addView(detail, dl);
        TextView b = button(action, surface2, cyan);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(54), dp(34));
        bl.leftMargin = dp(8);
        row.addView(b, bl);
        b.setOnClickListener(v -> run.run());
    }

    private void line(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(38, 57, 75));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.topMargin = dp(11);
        lp.bottomMargin = dp(11);
        parent.addView(divider, lp);
    }

    private LinearLayout card(int color, int radius) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(round(color, radius));
        return layout;
    }

    private TextView button(String value, int fill, int foreground) {
        TextView view = text(value, 9, foreground, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(5), 0, dp(5), 0);
        view.setBackground(round(fill, 11));
        view.setLetterSpacing(.02f);
        return view;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return view;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private LinearLayout.LayoutParams match() { return new LinearLayout.LayoutParams(-1, -2); }
    private LinearLayout.LayoutParams wrap() { return new LinearLayout.LayoutParams(-2, -2); }
    private void space(LinearLayout parent, int h) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(h)));
    }
    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density + .5f); }
}
