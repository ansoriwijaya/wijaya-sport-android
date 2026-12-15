package com.wijaya.gamespace;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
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

public class OverlayService extends Service {
    private static final String CHANNEL_ID = "wijaya_game_space_overlay";
    private static final int NOTIFICATION_ID = 7310;
    private static final String ACTION_STOP = "com.wijaya.gamespace.STOP_OVERLAY";

    private final int cyan = Color.rgb(80, 223, 247);
    private final int white = Color.rgb(239, 248, 255);
    private final int mutedText = Color.rgb(155, 181, 201);
    private final int panelColor = Color.rgb(13, 27, 43);

    private WindowManager windowManager;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams panelParams;
    private TextView bubble;
    private LinearLayout panel;
    private TextView timerText;
    private TextView timerButton;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean timerRunning = false;
    private long timerStartedAt = 0L;
    private long timerAccumulated = 0L;
    private boolean isMuted = false;

    private final Runnable timerTicker = new Runnable() {
        @Override
        public void run() {
            if (timerText != null) {
                timerText.setText(formatTime(currentElapsed()));
            }
            if (timerRunning) {
                handler.postDelayed(this, 1000L);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startAsForegroundService();
        if (bubble == null) showBubble();
        getSharedPreferences("game_space", MODE_PRIVATE)
            .edit().putBoolean("overlay_running", true).apply();
        return START_STICKY;
    }

    private void startAsForegroundService() {
        createNotificationChannel();
        Intent launch = new Intent(this, MainActivity.class);
        PendingIntent openApp = PendingIntent.getActivity(
            this, 1, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent stop = new Intent(this, OverlayService.class).setAction(ACTION_STOP);
        PendingIntent stopAction = PendingIntent.getService(
            this, 2, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        Notification notification = builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Wijaya Game Space aktif")
            .setContentText("Panel melayang siap digunakan di atas game.")
            .setContentIntent(openApp)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Matikan panel", stopAction)
            .build();

        startForeground(NOTIFICATION_ID, notification);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Floating Game Space", NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Notifikasi selama panel gaming melayang berjalan.");
            channel.setShowBadge(false);
            manager.createNotificationChannel(channel);
        }
    }

    private void showBubble() {
        bubble = new TextView(this);
        bubble.setText("WG");
        bubble.setTextSize(13f);
        bubble.setTextColor(Color.rgb(7, 24, 36));
        bubble.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(circleGradient());

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        bubbleParams = new WindowManager.LayoutParams(
            dp(58),
            dp(58),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        );
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = Math.max(dp(8), screenWidth - dp(72));
        bubbleParams.y = dp(280);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private int startX;
            private int startY;
            private boolean moved;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        startX = bubbleParams.x;
                        startY = bubbleParams.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (Math.abs(dx) > dp(5) || Math.abs(dy) > dp(5)) moved = true;
                        if (moved) {
                            bubbleParams.x = Math.max(0, startX + (int) dx);
                            bubbleParams.y = Math.max(dp(24), startY + (int) dy);
                            try {
                                windowManager.updateViewLayout(bubble, bubbleParams);
                            } catch (IllegalArgumentException ignored) { }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) togglePanel();
                        return true;
                }
                return true;
            }
        });

        try {
            windowManager.addView(bubble, bubbleParams);
        } catch (Exception error) {
            bubble = null;
            stopSelf();
        }
    }

    private void togglePanel() {
        if (panel == null) showPanel();
        else hidePanel();
    }

    private void showPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(14), dp(14), dp(14));
        panel.setBackground(roundRect(panelColor, 20));
        panel.setElevation(dp(12));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(header, new LinearLayout.LayoutParams(-1, dp(32)));

        TextView heading = label("WIJAYA GAME SPACE", 12, cyan, true);
        heading.setLetterSpacing(0.06f);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = smallButton("×", Color.rgb(37, 61, 80), white);
        header.addView(close, new LinearLayout.LayoutParams(dp(32), dp(30)));
        close.setOnClickListener(v -> hidePanel());

        TextView sub = label("FLOATING CONTROL  •  AKTIF", 9, mutedText, true);
        sub.setLetterSpacing(0.05f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.topMargin = dp(3);
        panel.addView(sub, subLp);

        timerText = label(formatTime(currentElapsed()), 24, white, true);
        timerText.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        timerText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(-1, dp(52));
        timeLp.topMargin = dp(10);
        panel.addView(timerText, timeLp);

        LinearLayout volumeRow = new LinearLayout(this);
        volumeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, dp(43));
        rowLp.topMargin = dp(9);
        panel.addView(volumeRow, rowLp);
        addWeightedButton(volumeRow, "VOL −", () -> adjustVolume(AudioManager.ADJUST_LOWER));
        addWeightedButton(volumeRow, isMuted ? "UNMUTE" : "MUTE", this::toggleMute);
        addWeightedButton(volumeRow, "VOL +", () -> adjustVolume(AudioManager.ADJUST_RAISE));

        LinearLayout timerRow = new LinearLayout(this);
        timerRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams timerLp = new LinearLayout.LayoutParams(-1, dp(42));
        timerLp.topMargin = dp(8);
        panel.addView(timerRow, timerLp);
        timerButton = smallButton(timerRunning ? "JEDA" : "MULAI", Color.rgb(25, 82, 101), cyan);
        timerRow.addView(timerButton, new LinearLayout.LayoutParams(0, -1, 1f));
        timerButton.setOnClickListener(v -> toggleTimer());
        TextView reset = smallButton("RESET", Color.rgb(37, 61, 80), white);
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(0, -1, 1f);
        resetLp.leftMargin = dp(7);
        timerRow.addView(reset, resetLp);
        reset.setOnClickListener(v -> resetTimer());

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bottomLp = new LinearLayout.LayoutParams(-1, dp(42));
        bottomLp.topMargin = dp(8);
        panel.addView(bottom, bottomLp);
        TextView hide = smallButton("SEMBUNYIKAN", Color.rgb(37, 61, 80), white);
        bottom.addView(hide, new LinearLayout.LayoutParams(0, -1, 1f));
        hide.setOnClickListener(v -> hidePanel());
        TextView stop = smallButton("MATIKAN", Color.rgb(91, 42, 54), Color.rgb(255, 190, 198));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, -1, 1f);
        stopLp.leftMargin = dp(7);
        bottom.addView(stop, stopLp);
        stop.setOnClickListener(v -> stopSelf());

        panelParams = new WindowManager.LayoutParams(
            dp(248),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        );
        panelParams.gravity = Gravity.TOP | Gravity.START;
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int bubbleX = bubbleParams != null ? bubbleParams.x : Math.max(dp(8), screenWidth - dp(72));
        int bubbleY = bubbleParams != null ? bubbleParams.y : dp(280);
        panelParams.x = Math.max(dp(8), bubbleX - dp(190));
        panelParams.y = Math.min(Math.max(dp(28), bubbleY + dp(64)), Math.max(dp(28), screenHeight - dp(300)));

        try {
            windowManager.addView(panel, panelParams);
            updateTimerDisplay();
        } catch (Exception error) {
            panel = null;
        }
    }

    private void hidePanel() {
        if (panel != null) {
            try {
                windowManager.removeView(panel);
            } catch (Exception ignored) { }
            panel = null;
            timerText = null;
            timerButton = null;
        }
    }

    private void addWeightedButton(LinearLayout row, String text, Runnable action) {
        TextView button = smallButton(text, Color.rgb(25, 47, 67), white);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        if (row.getChildCount() > 0) lp.leftMargin = dp(6);
        row.addView(button, lp);
        button.setOnClickListener(v -> action.run());
    }

    private TextView smallButton(String value, int fill, int foreground) {
        TextView button = label(value, 10, foreground, true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(roundRect(fill, 10));
        button.setLetterSpacing(0.02f);
        return button;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return view;
    }

    private void adjustVolume(int direction) {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
        if (isMuted) isMuted = false;
    }

    private void toggleMute() {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            isMuted ? AudioManager.ADJUST_UNMUTE : AudioManager.ADJUST_MUTE,
            0
        );
        isMuted = !isMuted;
        if (panel != null) {
            // The next panel opening will also show the current state.
            panel.invalidate();
        }
    }

    private void toggleTimer() {
        if (timerRunning) {
            timerAccumulated += SystemClock.elapsedRealtime() - timerStartedAt;
            timerRunning = false;
            if (timerButton != null) timerButton.setText("MULAI");
            handler.removeCallbacks(timerTicker);
            updateTimerDisplay();
        } else {
            timerStartedAt = SystemClock.elapsedRealtime();
            timerRunning = true;
            if (timerButton != null) timerButton.setText("JEDA");
            handler.removeCallbacks(timerTicker);
            handler.post(timerTicker);
        }
    }

    private void resetTimer() {
        timerRunning = false;
        timerStartedAt = 0L;
        timerAccumulated = 0L;
        handler.removeCallbacks(timerTicker);
        if (timerButton != null) timerButton.setText("MULAI");
        updateTimerDisplay();
    }

    private long currentElapsed() {
        return timerAccumulated + (timerRunning ? SystemClock.elapsedRealtime() - timerStartedAt : 0L);
    }

    private String formatTime(long millis) {
        long totalSeconds = millis / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        if (hours > 0) {
            return String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds);
    }

    private void updateTimerDisplay() {
        if (timerText != null) timerText.setText(formatTime(currentElapsed()));
    }

    private GradientDrawable roundRect(int fill, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private GradientDrawable circleGradient() {
        GradientDrawable shape = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(124, 239, 255), cyan, Color.rgb(36, 153, 204)}
        );
        shape.setShape(GradientDrawable.OVAL);
        shape.setStroke(dp(2), Color.rgb(230, 251, 255));
        return shape;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void removeOverlayViews() {
        hidePanel();
        if (bubble != null) {
            try {
                windowManager.removeView(bubble);
            } catch (Exception ignored) { }
            bubble = null;
        }
    }

    @Override
    public void onDestroy() {
        removeOverlayViews();
        handler.removeCallbacksAndMessages(null);
        getSharedPreferences("game_space", MODE_PRIVATE)
            .edit().putBoolean("overlay_running", false).apply();
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
