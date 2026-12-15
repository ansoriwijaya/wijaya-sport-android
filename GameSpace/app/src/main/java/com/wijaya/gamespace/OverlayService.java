package com.wijaya.gamespace;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class OverlayService extends Service {
    private static final String CHANNEL = "wijaya_game_space_x";
    private static final int NOTIFICATION_ID = 7320;
    private static final String ACTION_STOP = "com.wijaya.gamespace.STOP_X_PANEL";

    private final int cyan = Color.rgb(64, 225, 245);
    private final int white = Color.rgb(238, 247, 255);
    private final int muted = Color.rgb(151, 177, 200);
    private final int panelColor = Color.rgb(9, 22, 37);
    private final Handler handler = new Handler(Looper.getMainLooper());

    private WindowManager windowManager;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams panelParams;
    private TextView bubble;
    private LinearLayout panel;
    private TextView timerText;
    private TextView timerButton;
    private TextView metricsText;
    private TextView focusButton;
    private boolean timerRunning;
    private boolean mutedState;
    private long timerStarted;
    private long timerAccumulated;

    private final Runnable timerTicker = new Runnable() {
        @Override public void run() {
            if (timerText != null) timerText.setText(formatTime(elapsed()));
            if (timerRunning) handler.postDelayed(this, 1000L);
        }
    };

    private final Runnable metricsTicker = new Runnable() {
        @Override public void run() {
            updateMetrics();
            if (panel != null) handler.postDelayed(this, 5000L);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        showForegroundNotification();
        if (bubble == null) showBubble();
        getSharedPreferences("game_space", MODE_PRIVATE).edit().putBoolean("overlay_running", true).apply();
        return START_STICKY;
    }

    private void showForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Wijaya Game Space X", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Panel gaming yang sedang aktif.");
            channel.setShowBadge(false);
            manager.createNotificationChannel(channel);
        }
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(this, 1, open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stop = new Intent(this, OverlayService.class).setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 2, stop,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        Notification notification = builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Wijaya Game Space X aktif")
            .setContentText("Gaming overlay dan pemantauan perangkat berjalan.")
            .setContentIntent(openPending)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Matikan panel", stopPending)
            .build();
        startForeground(NOTIFICATION_ID, notification);
    }

    private void showBubble() {
        bubble = new TextView(this);
        bubble.setText("WX");
        bubble.setTextSize(13);
        bubble.setTextColor(Color.rgb(3, 24, 35));
        bubble.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(circle());
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        bubbleParams = new WindowManager.LayoutParams(dp(58), dp(58),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = Math.max(dp(8), screenWidth - dp(72));
        bubbleParams.y = dp(250);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            boolean moved;
            @Override public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = event.getRawX(); downY = event.getRawY();
                    startX = bubbleParams.x; startY = bubbleParams.y; moved = false;
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    float dx = event.getRawX() - downX;
                    float dy = event.getRawY() - downY;
                    if (Math.abs(dx) > dp(5) || Math.abs(dy) > dp(5)) moved = true;
                    if (moved) {
                        bubbleParams.x = Math.max(0, startX + (int) dx);
                        bubbleParams.y = Math.max(dp(25), startY + (int) dy);
                        try { windowManager.updateViewLayout(bubble, bubbleParams); }
                        catch (Exception ignored) { }
                    }
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (!moved) togglePanel();
                    return true;
                }
                return true;
            }
        });
        try { windowManager.addView(bubble, bubbleParams); }
        catch (Exception e) { bubble = null; stopSelf(); }
    }

    private void togglePanel() {
        if (panel == null) showPanel();
        else hidePanel();
    }

    private void showPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(13), dp(14), dp(13));
        panel.setBackground(round(panelColor, 20));
        panel.setElevation(dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(header, new LinearLayout.LayoutParams(-1, dp(33)));
        TextView brand = label("WIJAYA GAME SPACE X", 12, cyan, true);
        brand.setLetterSpacing(.04f);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = small("×", Color.rgb(37, 61, 80), white);
        header.addView(close, new LinearLayout.LayoutParams(dp(33), dp(30)));
        close.setOnClickListener(v -> hidePanel());

        TextView sub = label("LIVE GAMING CONTROL  •  ACTIVE", 8, muted, true);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(3);
        panel.addView(sub, sl);

        timerText = label(formatTime(elapsed()), 27, white, true);
        timerText.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        timerText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, dp(48));
        tl.topMargin = dp(8);
        panel.addView(timerText, tl);

        metricsText = label("Membaca status perangkat…", 9, muted, false);
        metricsText.setGravity(Gravity.CENTER);
        metricsText.setPadding(dp(3), dp(6), dp(3), dp(6));
        panel.addView(metricsText, new LinearLayout.LayoutParams(-1, -2));
        updateMetrics();

        LinearLayout volume = new LinearLayout(this);
        volume.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-1, dp(40));
        vl.topMargin = dp(7);
        panel.addView(volume, vl);
        addWeighted(volume, "VOL −", () -> adjustVolume(AudioManager.ADJUST_LOWER));
        addWeighted(volume, mutedState ? "UNMUTE" : "MUTE", this::toggleMute);
        addWeighted(volume, "VOL +", () -> adjustVolume(AudioManager.ADJUST_RAISE));

        LinearLayout timer = new LinearLayout(this);
        timer.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams timerLp = new LinearLayout.LayoutParams(-1, dp(40));
        timerLp.topMargin = dp(7);
        panel.addView(timer, timerLp);
        timerButton = small(timerRunning ? "JEDA" : "MULAI", Color.rgb(23, 80, 99), cyan);
        timer.addView(timerButton, new LinearLayout.LayoutParams(0, -1, 1f));
        timerButton.setOnClickListener(v -> toggleTimer());
        TextView reset = small("RESET", Color.rgb(34, 56, 76), white);
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(0, -1, 1f);
        resetLp.leftMargin = dp(7);
        timer.addView(reset, resetLp);
        reset.setOnClickListener(v -> resetTimer());

        LinearLayout last = new LinearLayout(this);
        last.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lastLp = new LinearLayout.LayoutParams(-1, dp(40));
        lastLp.topMargin = dp(7);
        panel.addView(last, lastLp);
        focusButton = small(focusLabel(), Color.rgb(26, 57, 70), cyan);
        last.addView(focusButton, new LinearLayout.LayoutParams(0, -1, 1f));
        focusButton.setOnClickListener(v -> toggleFocus());
        TextView hide = small("SEMBUNYI", Color.rgb(34, 56, 76), white);
        LinearLayout.LayoutParams hideLp = new LinearLayout.LayoutParams(0, -1, 1f);
        hideLp.leftMargin = dp(7);
        last.addView(hide, hideLp);
        hide.setOnClickListener(v -> hidePanel());

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bottomLp = new LinearLayout.LayoutParams(-1, dp(37));
        bottomLp.topMargin = dp(7);
        panel.addView(bottom, bottomLp);
        TextView home = small("GAME SPACE X", Color.rgb(20, 42, 61), muted);
        bottom.addView(home, new LinearLayout.LayoutParams(0, -1, 1f));
        home.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });
        TextView stop = small("MATIKAN PANEL", Color.rgb(88, 38, 54), Color.rgb(255, 190, 199));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, -1, 1f);
        stopLp.leftMargin = dp(7);
        bottom.addView(stop, stopLp);
        stop.setOnClickListener(v -> stopSelf());

        panelParams = new WindowManager.LayoutParams(dp(294), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.START;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        int bx = bubbleParams != null ? bubbleParams.x : Math.max(dp(8), sw - dp(72));
        int by = bubbleParams != null ? bubbleParams.y : dp(250);
        panelParams.x = Math.max(dp(5), Math.min(sw - dp(300), bx - dp(226)));
        panelParams.y = Math.min(Math.max(dp(30), by + dp(62)), Math.max(dp(30), sh - dp(330)));
        try {
            windowManager.addView(panel, panelParams);
            handler.removeCallbacks(metricsTicker);
            handler.post(metricsTicker);
            if (timerRunning) handler.post(timerTicker);
        } catch (Exception e) { panel = null; }
    }

    private void updateMetrics() {
        if (metricsText == null) return;
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = -1, temp = -1;
        if (battery != null) {
            int raw = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            level = scale > 0 ? Math.round(raw * 100f / scale) : raw;
            temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        }
        ActivityManager.MemoryInfo mem = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mem);
        long mb = mem.availMem / (1024L * 1024L);
        String tempText = temp >= 0 ? String.format(Locale.US, "%.1f°C", temp / 10f) : "--";
        metricsText.setText("RAM tersedia  " + mb + " MB    •    Baterai  "
            + (level >= 0 ? level + "%" : "--") + "    •    Suhu baterai  " + tempText);
    }

    private void toggleFocus() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (!manager.isNotificationPolicyAccessGranted()) {
            Intent settings = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(settings);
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
                manager.setInterruptionFilter(prefs.getInt("previous_filter", NotificationManager.INTERRUPTION_FILTER_ALL));
                prefs.edit().putBoolean("focus_active", false).apply();
            }
        } catch (SecurityException ignored) { }
        if (focusButton != null) focusButton.setText(focusLabel());
    }

    private String focusLabel() {
        boolean active = getSharedPreferences("gamespace_x", MODE_PRIVATE).getBoolean("focus_active", false);
        return active ? "FOKUS ON" : "FOKUS MODE";
    }

    private void hidePanel() {
        handler.removeCallbacks(metricsTicker);
        if (panel != null) {
            try { windowManager.removeView(panel); } catch (Exception ignored) { }
            panel = null;
            timerText = null;
            timerButton = null;
            metricsText = null;
            focusButton = null;
        }
    }

    private void addWeighted(LinearLayout row, String value, Runnable action) {
        TextView b = small(value, Color.rgb(24, 46, 66), white);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        if (row.getChildCount() > 0) lp.leftMargin = dp(6);
        row.addView(b, lp);
        b.setOnClickListener(v -> action.run());
    }

    private TextView small(String value, int fill, int fg) {
        TextView t = label(value, 9, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(fill, 10));
        return t;
    }

    private TextView label(String value, int size, int fg, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(fg);
        if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return t;
    }

    private void adjustVolume(int direction) {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
        if (mutedState) mutedState = false;
    }

    private void toggleMute() {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            mutedState ? AudioManager.ADJUST_UNMUTE : AudioManager.ADJUST_MUTE, 0);
        mutedState = !mutedState;
    }

    private void toggleTimer() {
        if (timerRunning) {
            timerAccumulated += SystemClock.elapsedRealtime() - timerStarted;
            timerRunning = false;
            handler.removeCallbacks(timerTicker);
            if (timerButton != null) timerButton.setText("MULAI");
            if (timerText != null) timerText.setText(formatTime(elapsed()));
        } else {
            timerStarted = SystemClock.elapsedRealtime();
            timerRunning = true;
            if (timerButton != null) timerButton.setText("JEDA");
            handler.removeCallbacks(timerTicker);
            handler.post(timerTicker);
        }
    }

    private void resetTimer() {
        timerRunning = false;
        timerStarted = 0;
        timerAccumulated = 0;
        handler.removeCallbacks(timerTicker);
        if (timerButton != null) timerButton.setText("MULAI");
        if (timerText != null) timerText.setText("00:00");
    }

    private long elapsed() {
        return timerAccumulated + (timerRunning ? SystemClock.elapsedRealtime() - timerStarted : 0);
    }

    private String formatTime(long millis) {
        long total = millis / 1000L;
        long hours = total / 3600L;
        long minutes = (total % 3600L) / 60L;
        long seconds = total % 60L;
        if (hours > 0) return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds);
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private GradientDrawable circle() {
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(130, 242, 255), cyan, Color.rgb(36, 151, 201)});
        d.setShape(GradientDrawable.OVAL);
        d.setStroke(dp(2), Color.rgb(234, 253, 255));
        return d;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }

    private void removeViews() {
        hidePanel();
        if (bubble != null) {
            try { windowManager.removeView(bubble); } catch (Exception ignored) { }
            bubble = null;
        }
    }

    @Override public void onDestroy() {
        removeViews();
        handler.removeCallbacksAndMessages(null);
        getSharedPreferences("game_space", MODE_PRIVATE).edit().putBoolean("overlay_running", false).apply();
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
