package com.wijaya.gamespace;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.PlaybackParams;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class VoiceFxActivity extends Activity {
    private final int bg = Color.rgb(5, 13, 24);
    private final int surface = Color.rgb(14, 29, 46);
    private final int cyan = Color.rgb(64, 225, 245);
    private final int white = Color.rgb(238, 247, 255);
    private final int muted = Color.rgb(148, 174, 197);

    private TextView status;
    private TextView recordButton;
    private TextView playbackStatus;
    private MediaRecorder recorder;
    private MediaPlayer player;
    private File recordingFile;
    private Uri savedUri;
    private boolean recording;
    private float selectedPitch = 1.0f;
    private float selectedSpeed = 1.0f;
    private String selectedName = "ORIGINAL";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window window = getWindow();
        window.setStatusBarColor(bg);
        window.setNavigationBarColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        root.setBackgroundColor(bg);

        TextView back = button("←  KEMBALI", surface, cyan);
        root.addView(back, new LinearLayout.LayoutParams(-1, dp(42)));
        back.setOnClickListener(v -> finish());
        space(root, 23);

        TextView eyebrow = text("WIJAYA / AUDIO LAB", 10, cyan, true);
        eyebrow.setLetterSpacing(.12f);
        root.addView(eyebrow, match());
        space(root, 8);
        root.addView(text("VOICE FX STUDIO", 27, white, true), match());
        TextView intro = text("Rekam suaramu lalu dengarkan dengan karakter suara berbeda.", 12, muted, false);
        intro.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams introLp = match();
        introLp.topMargin = dp(6);
        root.addView(intro, introLp);

        space(root, 22);
        LinearLayout recorderCard = card();
        recorderCard.setPadding(dp(17), dp(18), dp(17), dp(18));
        root.addView(recorderCard, match());
        recorderCard.addView(text("VOICE RECORDER", 11, cyan, true), match());
        status = text("Belum ada rekaman. Tekan tombol rekam untuk mulai.", 12, muted, false);
        status.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams sl = match();
        sl.topMargin = dp(12);
        recorderCard.addView(status, sl);

        recordButton = button("●  MULAI REKAM", cyan, Color.rgb(3, 24, 35));
        LinearLayout.LayoutParams rb = match();
        rb.topMargin = dp(17);
        recorderCard.addView(recordButton, rb);
        recordButton.setOnClickListener(v -> toggleRecording());

        space(root, 19);
        root.addView(text("PILIH KARAKTER SUARA", 12, white, true), match());
        TextView help = text("Efek diterapkan ketika audio diputar di Voice FX Studio.", 10, muted, false);
        LinearLayout.LayoutParams hl = match();
        hl.topMargin = dp(4);
        root.addView(help, hl);
        space(root, 10);

        LinearLayout effects = card();
        effects.setPadding(dp(14), dp(13), dp(14), dp(13));
        root.addView(effects, match());
        addEffect(effects, "DEEP VOICE", "Nada lebih rendah dan lebih berat", .78f, .92f);
        divider(effects);
        addEffect(effects, "HIGH VOICE", "Nada lebih tinggi", 1.28f, 1.06f);
        divider(effects);
        addEffect(effects, "CHIPMUNK", "Nada tinggi dan tempo lebih cepat", 1.55f, 1.18f);
        divider(effects);
        addEffect(effects, "ORIGINAL", "Putar tanpa perubahan", 1.0f, 1.0f);

        space(root, 17);
        playbackStatus = text("Status: menunggu file rekaman.", 11, muted, false);
        root.addView(playbackStatus, match());
        TextView play = button("▶  PUTAR DENGAN EFEK TERPILIH", surface, cyan);
        LinearLayout.LayoutParams pl = match();
        pl.topMargin = dp(11);
        root.addView(play, pl);
        play.setOnClickListener(v -> playRecording());

        TextView saveInfo = text(
            "CATATAN: Rekaman disimpan ke folder Music/WijayaGameSpaceX bila penyimpanan media tersedia. Fitur ini tidak menggantikan mikrofon game dan tidak mengirim efek langsung ke voice chat.",
            10, muted, false
        );
        saveInfo.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams ni = match();
        ni.topMargin = dp(20);
        root.addView(saveInfo, ni);

        setContentView(root);
    }

    private void toggleRecording() {
        if (recording) stopRecording();
        else {
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 4401);
            } else startRecording();
        }
    }

    private void startRecording() {
        try {
            stopPlayer();
            File dir = getExternalFilesDir(Environment.DIRECTORY_MUSIC);
            if (dir == null) dir = getFilesDir();
            if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Folder rekaman tidak tersedia.");
            recordingFile = new File(dir, "voicefx_" + System.currentTimeMillis() + ".m4a");
            if (Build.VERSION.SDK_INT >= 31) recorder = new MediaRecorder(this);
            else recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioEncodingBitRate(128000);
            recorder.setAudioSamplingRate(44100);
            recorder.setOutputFile(recordingFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            recording = true;
            recordButton.setText("■  SELESAIKAN REKAMAN");
            recordButton.setBackground(round(Color.rgb(100, 39, 51), 13));
            status.setText("Sedang merekam… berbicaralah dengan jelas.");
            status.setTextColor(cyan);
            playbackStatus.setText("Rekaman sedang berlangsung.");
        } catch (Exception e) {
            releaseRecorder();
            recording = false;
            status.setText("Tidak dapat memulai rekaman: " + e.getMessage());
            status.setTextColor(Color.rgb(255, 170, 170));
        }
    }

    private void stopRecording() {
        if (recorder == null) return;
        try {
            recorder.stop();
            recording = false;
            releaseRecorder();
            savedUri = saveToMusic(recordingFile);
            String where = savedUri != null ? "Tersimpan di Music/WijayaGameSpaceX." : "Tersimpan di penyimpanan aplikasi.";
            status.setText("Rekaman selesai. " + where);
            status.setTextColor(green());
            recordButton.setText("●  REKAM ULANG");
            recordButton.setBackground(round(cyan, 13));
            playbackStatus.setText("File siap diputar dengan efek: " + selectedName + ".");
        } catch (RuntimeException e) {
            recording = false;
            releaseRecorder();
            status.setText("Rekaman terlalu singkat atau gagal diselesaikan. Coba rekam beberapa detik.");
            status.setTextColor(Color.rgb(255, 170, 170));
            recordButton.setText("●  COBA REKAM LAGI");
            recordButton.setBackground(round(cyan, 13));
        }
    }

    private Uri saveToMusic(File source) {
        if (source == null || !source.exists()) return null;
        if (Build.VERSION.SDK_INT < 29) return null;
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            ContentValues values = new ContentValues();
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, "WijayaVoiceFX_" + stamp + ".m4a");
            values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4");
            values.put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/WijayaGameSpaceX");
            values.put(MediaStore.Audio.Media.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return null;
            try (FileInputStream input = new FileInputStream(source);
                 OutputStream output = getContentResolver().openOutputStream(uri)) {
                if (output == null) throw new IllegalStateException("Tidak dapat menulis file audio.");
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.Audio.Media.IS_PENDING, 0);
            getContentResolver().update(uri, done, null, null);
            return uri;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void addEffect(LinearLayout parent, String name, String description, float pitch, float speed) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, new LinearLayout.LayoutParams(-1, dp(55)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));
        copy.addView(text(name, 12, white, true), match());
        TextView detail = text(description, 9, muted, false);
        LinearLayout.LayoutParams dl = match();
        dl.topMargin = dp(3);
        copy.addView(detail, dl);
        TextView select = button("PILIH", surface, cyan);
        row.addView(select, new LinearLayout.LayoutParams(dp(62), dp(34)));
        select.setOnClickListener(v -> {
            selectedPitch = pitch;
            selectedSpeed = speed;
            selectedName = name;
            playbackStatus.setText("Efek dipilih: " + name + ". Tekan Putar untuk mendengarkan.");
            playbackStatus.setTextColor(cyan);
        });
    }

    private void playRecording() {
        if (recordingFile == null || !recordingFile.exists()) {
            playbackStatus.setText("Belum ada file. Rekam suara terlebih dahulu.");
            return;
        }
        try {
            stopPlayer();
            player = new MediaPlayer();
            player.setDataSource(recordingFile.getAbsolutePath());
            player.setOnPreparedListener(mp -> {
                try {
                    PlaybackParams params = new PlaybackParams();
                    params.setPitch(selectedPitch);
                    params.setSpeed(selectedSpeed);
                    mp.setPlaybackParams(params);
                    mp.start();
                    playbackStatus.setText("Memutar efek " + selectedName + "…");
                    playbackStatus.setTextColor(cyan);
                } catch (Exception e) {
                    playbackStatus.setText("Efek audio tidak dapat diterapkan pada perangkat ini.");
                }
            });
            player.setOnCompletionListener(mp -> {
                playbackStatus.setText("Selesai memutar " + selectedName + ".");
                stopPlayer();
            });
            player.setOnErrorListener((mp, what, extra) -> {
                playbackStatus.setText("Gagal memutar rekaman.");
                stopPlayer();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            playbackStatus.setText("Tidak dapat membuka file rekaman.");
            stopPlayer();
        }
    }

    private void stopPlayer() {
        if (player != null) {
            try { if (player.isPlaying()) player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
    }

    private void releaseRecorder() {
        if (recorder != null) {
            try { recorder.reset(); } catch (Exception ignored) { }
            try { recorder.release(); } catch (Exception ignored) { }
            recorder = null;
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == 4401) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startRecording();
            else status.setText("Izin mikrofon belum diberikan.");
        }
    }

    @Override protected void onDestroy() {
        if (recording) {
            try { recorder.stop(); } catch (Exception ignored) { }
            recording = false;
        }
        releaseRecorder();
        stopPlayer();
        super.onDestroy();
    }

    private LinearLayout card() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable shape = round(surface, 17);
        layout.setBackground(shape);
        return layout;
    }

    private TextView button(String value, int fill, int foreground) {
        TextView t = text(value, 11, foreground, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(fill, 13));
        return t;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return t;
    }

    private void divider(LinearLayout parent) {
        android.view.View line = new android.view.View(this);
        line.setBackgroundColor(Color.rgb(38, 57, 75));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(4);
        parent.addView(line, lp);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int green() { return Color.rgb(92, 226, 177); }
    private LinearLayout.LayoutParams match() { return new LinearLayout.LayoutParams(-1, -2); }
    private void space(LinearLayout parent, int h) {
        parent.addView(new android.view.View(this), new LinearLayout.LayoutParams(1, dp(h)));
    }
    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + .5f); }
}
