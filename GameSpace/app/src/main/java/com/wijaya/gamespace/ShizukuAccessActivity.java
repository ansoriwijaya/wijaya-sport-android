package com.wijaya.gamespace;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import rikka.shizuku.Shizuku;

/** User-controlled Shizuku connection and permission screen. No privileged command is run here. */
public class ShizukuAccessActivity extends Activity {
    private static final int REQUEST_CODE = 3202;
    private static final int BG = Color.rgb(5,12,23);
    private static final int SURFACE = Color.rgb(14,27,43);
    private static final int CYAN = Color.rgb(70,225,244);
    private static final int WHITE = Color.rgb(239,247,255);
    private static final int MUTED = Color.rgb(146,171,194);
    private TextView status, permission, action, diagnostic;
    private ShizukuBridge bridge;
    private final Shizuku.OnRequestPermissionResultListener permissionListener = (requestCode, grantResult) -> {
        if (requestCode != REQUEST_CODE) return;
        refresh();
        Toast.makeText(this, grantResult == PackageManager.PERMISSION_GRANTED
                ? "Izin Shizuku diberikan." : "Izin Shizuku tidak diberikan.", Toast.LENGTH_LONG).show();
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Shizuku.addRequestPermissionResultListener(permissionListener);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20),dp(24),dp(20),dp(24));
        root.setBackgroundColor(BG);
        TextView title = label("SHIZUKU ACCESS",25,WHITE,true);
        root.addView(title, match());
        TextView intro = label("Hubungkan layanan Shizuku dan berikan izin secara sadar. Halaman ini tidak menjalankan perintah sistem secara otomatis.",12,MUTED,false);
        intro.setPadding(0,dp(8),0,dp(18));
        root.addView(intro,match());
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15),dp(15),dp(15),dp(15));
        card.setBackground(round(SURFACE,16));
        root.addView(card,match());
        card.addView(label("STATUS LAYANAN",10,CYAN,true),match());
        status=label("Memeriksa Shizuku…",15,WHITE,true);
        LinearLayout.LayoutParams sp=match();sp.topMargin=dp(7);card.addView(status,sp);
        permission=label("Status izin: belum diperiksa",12,MUTED,false);
        LinearLayout.LayoutParams pp=match();pp.topMargin=dp(9);card.addView(permission,pp);
        action=button("MINTA IZIN SHIZUKU");
        LinearLayout.LayoutParams ap=match();ap.topMargin=dp(15);card.addView(action,ap);
        action.setOnClickListener(v -> requestAccess());
        TextView inspect=button("UJI JEMBATAN SHIZUKU");
        LinearLayout.LayoutParams ip=match();ip.topMargin=dp(10);card.addView(inspect,ip);
        diagnostic=label("Belum ada pemeriksaan. Berikan izin Shizuku, lalu tekan tombol uji.",10,MUTED,false);
        diagnostic.setPadding(dp(10),dp(10),dp(10),dp(10));
        diagnostic.setBackground(round(BG,10));
        diagnostic.setTextIsSelectable(true);
        LinearLayout.LayoutParams diagp=match();diagp.topMargin=dp(10);card.addView(diagnostic,diagp);
        inspect.setOnClickListener(v -> runDiagnostics());
        TextView note=label("Pemeriksaan ini hanya membaca identitas shell serta daftar bantuan GameManager pada perangkat. Tidak mengubah mode game, tidak menghentikan aplikasi, dan tidak mengklaim menaikkan FPS. Dukungan perintah berbeda menurut versi Android dan firmware Samsung.",11,MUTED,false);
        note.setPadding(0,dp(18),0,0);note.setLineSpacing(dp(3),1f);root.addView(note,match());
        TextView refresh=button("PERIKSA ULANG STATUS");
        LinearLayout.LayoutParams rp=match();rp.topMargin=dp(16);root.addView(refresh,rp);refresh.setOnClickListener(v->refresh());
        setContentView(root);
        refresh();
    }

    private void requestAccess() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this,"Shizuku belum berjalan. Jalankan layanan Shizuku lalu coba lagi.",Toast.LENGTH_LONG).show();
            refresh(); return;
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this,"Akses Shizuku sudah diberikan.",Toast.LENGTH_SHORT).show();
            refresh(); return;
        }
        try { Shizuku.requestPermission(REQUEST_CODE); }
        catch (SecurityException e) { Toast.makeText(this,"Permintaan izin tidak dapat dibuka. Periksa Shizuku dan versi aplikasinya.",Toast.LENGTH_LONG).show(); }
    }

    private void runDiagnostics() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            requestAccess();
            return;
        }
        diagnostic.setText("Menghubungkan UserService Shizuku…");
        if (bridge != null) bridge.close();
        bridge = new ShizukuBridge(this, new ShizukuBridge.Callback() {
            @Override public void onConnected() {
                runOnUiThread(() -> diagnostic.setText("Jembatan terhubung. Membaca kemampuan GameManager…"));
            }
            @Override public void onDisconnected() {
                runOnUiThread(() -> diagnostic.setText("Layanan Shizuku terputus. Jalankan kembali Shizuku lalu ulangi."));
            }
            @Override public void onResult(String result) {
                runOnUiThread(() -> diagnostic.setText(result));
            }
        });
        bridge.connect();
    }

    private void refresh() {
        boolean running;
        try { running = Shizuku.pingBinder(); } catch (Exception e) { running=false; }
        status.setText(running ? "● Shizuku Running" : "○ Shizuku belum berjalan");
        status.setTextColor(running ? CYAN : Color.rgb(255,184,110));
        boolean granted=false;
        if(running) try { granted=Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED; } catch(Exception ignored) {}
        permission.setText(granted ? "Izin aplikasi: DIBERIKAN" : "Izin aplikasi: BELUM DIBERIKAN");
        permission.setTextColor(granted ? CYAN : MUTED);
        action.setText(granted ? "IZIN SUDAH AKTIF" : "MINTA IZIN SHIZUKU");
        action.setEnabled(running && !granted);
        action.setAlpha(action.isEnabled()?1f:.55f);
    }

    @Override protected void onResume(){super.onResume();if(status!=null)refresh();}
    @Override protected void onDestroy(){if(bridge!=null)bridge.close();Shizuku.removeRequestPermissionResultListener(permissionListener);super.onDestroy();}
    private TextView label(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private TextView button(String value){TextView t=label(value,12,Color.rgb(3,24,34),true);t.setGravity(Gravity.CENTER);t.setBackground(round(CYAN,11));t.setPadding(dp(10),dp(12),dp(10),dp(12));return t;}
    private android.graphics.drawable.GradientDrawable round(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
}

// Build trigger: Shizuku activity is included in the current branch revision.
