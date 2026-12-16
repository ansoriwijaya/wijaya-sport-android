package com.wijaya.gamespace;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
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
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int BG=Color.rgb(5,12,23), SURFACE=Color.rgb(14,27,43), SURFACE2=Color.rgb(20,40,59);
    private static final int CYAN=Color.rgb(70,225,244), WHITE=Color.rgb(239,247,255), MUTED=Color.rgb(146,171,194);
    private LinearLayout gameList;
    private TextView batteryValue,tempValue,ramValue,overlayValue,profileValue,brightnessLabel;
    private SeekBar brightnessBar;
    private String searchQuery="",pendingLaunch;
    private boolean showFavoritesOnly,pendingOverlay;

    @Override protected void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);buildUi();}
    @Override protected void onResume(){super.onResume();refreshStats();refreshStatus();refreshBrightness();if(gameList!=null)renderGames();
        if(pendingOverlay&&Settings.canDrawOverlays(this)){pendingOverlay=false;startOverlay();}
        if(pendingLaunch!=null){String p=pendingLaunch;pendingLaunch=null;if(Settings.canDrawOverlays(this))startOverlay();launchPackage(p);}}

    private void buildUi(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(20),dp(18),dp(28));scroll.addView(root);
        TextView eyebrow=text("W I J A Y A   /   G A M I N G   S Y S T E M",9,CYAN,true);eyebrow.setLetterSpacing(.13f);root.addView(eyebrow,match());
        TextView title=text("GAME SPACE",31,WHITE,true);title.setTypeface(Typeface.create("sans-serif-black",Typeface.NORMAL));LinearLayout.LayoutParams tl=match();tl.topMargin=dp(4);root.addView(title,tl);
        root.addView(text("X  •  VERSI 3.1.0  /  GAMING COMPANION",10,MUTED,true),match());

        space(root,16);LinearLayout stats=new LinearLayout(this);stats.setOrientation(0);root.addView(stats,match());
        batteryValue=stat(stats,"BATERAI","--");tempValue=stat(stats,"SUHU BATERAI","--");ramValue=stat(stats,"RAM BEBAS","--");

        space(root,14);LinearLayout hero=card(SURFACE2,19);hero.setPadding(dp(16),dp(16),dp(16),dp(15));root.addView(hero,match());
        hero.addView(text("GAMING COMMAND CENTER",9,CYAN,true),match());space(hero,7);
        hero.addView(text("Siapkan sesi bermainmu.",20,WHITE,true),match());
        TextView desc=text("Pustaka game, panel mengambang, profil sesi, fokus, pemantauan, dan alat rekam.",11,MUTED,false);desc.setLineSpacing(dp(3),1f);
        LinearLayout.LayoutParams dlp=match();dlp.topMargin=dp(4);hero.addView(desc,dlp);
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(0);LinearLayout.LayoutParams al=match();al.topMargin=dp(13);hero.addView(actions,al);
        TextView start=button("AKTIFKAN PANEL",CYAN,Color.rgb(3,24,34));actions.addView(start,new LinearLayout.LayoutParams(0,dp(44),1));start.setOnClickListener(v->requestOverlay());
        TextView stop=button("MATIKAN",Color.rgb(48,62,79),WHITE);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(0,dp(44),1);sl.leftMargin=dp(7);actions.addView(stop,sl);
        stop.setOnClickListener(v->{stopService(new Intent(this,OverlayService.class));refreshStatus();toast("Panel dimatikan.");});
        overlayValue=text("Panel belum aktif",10,MUTED,false);LinearLayout.LayoutParams ol=match();ol.topMargin=dp(8);hero.addView(overlayValue,ol);

        section(root,"PROFIL SESI","Mengatur fokus dan kecerahan, bukan overclock CPU/GPU.");
        LinearLayout profiles=card(SURFACE,16);profiles.setPadding(dp(12),dp(12),dp(12),dp(12));root.addView(profiles,match());
        profileValue=text("Profil aktif: SEIMBANG",10,CYAN,true);profiles.addView(profileValue,match());
        LinearLayout pr=new LinearLayout(this);pr.setOrientation(0);LinearLayout.LayoutParams prl=match();prl.topMargin=dp(9);profiles.addView(pr,prl);
        profileButton(pr,"KOMPETITIF","competitive");profileButton(pr,"SEIMBANG","balanced");profileButton(pr,"HEMAT","saving");
        TextView profileNote=text("Kompetitif mengaktifkan Focus Shield dan menaikkan kecerahan jika izin tersedia. Hemat menurunkan kecerahan layar.",9,MUTED,false);
        profileNote.setLineSpacing(dp(3),1f);LinearLayout.LayoutParams pnl=match();pnl.topMargin=dp(8);profiles.addView(profileNote,pnl);

        section(root,"PUSTAKA GAME","Cari, favoritkan, lihat info, dan jalankan aplikasi yang terpasang.");
        LinearLayout library=card(SURFACE,17);library.setPadding(dp(12),dp(12),dp(12),dp(14));root.addView(library,match());
        EditText search=new EditText(this);search.setSingleLine(true);search.setTextColor(WHITE);search.setHintTextColor(MUTED);search.setHint("Cari game atau aplikasi…");
        search.setTextSize(12);search.setPadding(dp(11),0,dp(11),0);search.setBackground(round(SURFACE2,10));library.addView(search,new LinearLayout.LayoutParams(-1,dp(41)));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){searchQuery=s==null?"":s.toString().trim().toLowerCase(Locale.ROOT);renderGames();} public void afterTextChanged(Editable e){}});
        LinearLayout libHead=new LinearLayout(this);libHead.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams lhp=match();lhp.topMargin=dp(9);library.addView(libHead,lhp);
        TextView scope=text("SEMUA GAME & APLIKASI",9,CYAN,true);libHead.addView(scope,new LinearLayout.LayoutParams(0,-2,1));
        TextView toggle=button("FAVORIT SAJA",SURFACE2,WHITE);libHead.addView(toggle,new LinearLayout.LayoutParams(dp(128),dp(33)));
        toggle.setOnClickListener(v->{showFavoritesOnly=!showFavoritesOnly;toggle.setText(showFavoritesOnly?"SEMUA APLIKASI":"FAVORIT SAJA");scope.setText(showFavoritesOnly?"FAVORIT TERSIMPAN":"SEMUA GAME & APLIKASI");renderGames();});
        gameList=new LinearLayout(this);gameList.setOrientation(1);LinearLayout.LayoutParams gl=match();gl.topMargin=dp(3);library.addView(gameList,gl);

        section(root,"AKSES LANJUTAN","Hubungkan Shizuku untuk fitur tambahan yang didukung perangkat.");
        LinearLayout shizukuCard=card(SURFACE,16);shizukuCard.setPadding(dp(12),dp(10),dp(12),dp(10));root.addView(shizukuCard,match());
        tool(shizukuCard,"SHIZUKU ACCESS","Status layanan dan persetujuan akses khusus","BUKA",()->startActivity(new Intent(this,ShizukuAccessActivity.class)));

        section(root,"KONTROL GAMING","Fitur yang berjalan melalui akses resmi Android.");
        LinearLayout controls=card(SURFACE,16);controls.setPadding(dp(12),dp(10),dp(12),dp(10));root.addView(controls,match());
        tool(controls,"FOCUS SHIELD","Mode Jangan Ganggu ketika bermain","ATUR",this::toggleFocus);
        separator(controls);
        tool(controls,"VOICE FX STUDIO","Rekam suara dan pratinjau efek Deep / High / Chipmunk","BUKA",()->startActivity(new Intent(this,VoiceFxActivity.class)));
        separator(controls);
        tool(controls,"REKAM LAYAR","Rekam video gameplay setelah izin sistem disetujui","REKAM",()->startActivity(new Intent(this,ScreenRecordActivity.class)));

        section(root,"DISPLAY & PERANGKAT","Kontrol layar dan pintasan pengaturan sistem.");
        LinearLayout display=card(SURFACE,16);display.setPadding(dp(13),dp(12),dp(13),dp(12));root.addView(display,match());
        LinearLayout dh=new LinearLayout(this);dh.setGravity(Gravity.CENTER_VERTICAL);display.addView(dh,match());
        dh.addView(text("KECERAHAN LAYAR",9,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        brightnessLabel=text("--%",10,CYAN,true);dh.addView(brightnessLabel,wrap());
        brightnessBar=new SeekBar(this);brightnessBar.setMax(100);brightnessBar.setProgressTintList(android.content.res.ColorStateList.valueOf(CYAN));brightnessBar.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));
        LinearLayout.LayoutParams bsl=match();bsl.topMargin=dp(3);display.addView(brightnessBar,bsl);
        brightnessBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int p,boolean from){if(brightnessLabel!=null)brightnessLabel.setText(p+"%");if(from){if(Settings.System.canWrite(MainActivity.this))setBrightness(p);else requestWriteSettings();}}});
        TextView permission=button("IZIN KONTROL KECERAHAN",SURFACE2,CYAN);LinearLayout.LayoutParams pl=match();pl.topMargin=dp(7);display.addView(permission,pl);permission.setOnClickListener(v->requestWriteSettings());
        LinearLayout quick=card(SURFACE,16);quick.setPadding(dp(12),dp(8),dp(12),dp(8));LinearLayout.LayoutParams ql=match();ql.topMargin=dp(9);root.addView(quick,ql);
        tool(quick,"KELOLA APLIKASI","Buka halaman pengelolaan aplikasi Android","BUKA",()->safeSettings(Settings.ACTION_APPLICATION_SETTINGS));
        separator(quick);tool(quick,"PENGATURAN BATERAI","Periksa pemakaian daya dan mode hemat","BUKA",()->safeSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        separator(quick);tool(quick,"KONEKSI INTERNET","Pintasan Wi-Fi dan jaringan sistem","BUKA",this::openInternet);

        space(root,17);TextView disclaimer=text("BATASAN ANDROID\nTidak ada overclock CPU/GPU, perubahan batas suhu, pembuka FPS, atau penghentian paksa aplikasi lain. Pengelolaan aplikasi dilakukan melalui Pengaturan Android. Voice FX memproses rekaman lokal, bukan mikrofon virtual untuk voice chat. Perekam layar V3 menyimpan video tanpa audio game.",9,MUTED,false);
        disclaimer.setLineSpacing(dp(3),1f);root.addView(disclaimer,match());
        TextView footer=text("WIJAYA GAME SPACE X  •  3.1.0",9,MUTED,true);footer.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fl=match();fl.topMargin=dp(20);root.addView(footer,fl);
        if(Build.VERSION.SDK_INT>=30){scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(0,bars.top,0,bars.bottom);return insets;});}
        setContentView(scroll);renderGames();refreshStats();refreshStatus();refreshBrightness();
    }

    private void profileButton(LinearLayout row,String label,String key){TextView b=button(label,SURFACE2,WHITE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(38),1);if(row.getChildCount()>0)lp.leftMargin=dp(5);row.addView(b,lp);b.setOnClickListener(v->applyProfile(key));}
    private void applyProfile(String key){
        getSharedPreferences("wgs3",MODE_PRIVATE).edit().putString("profile",key).apply();
        int brightness="competitive".equals(key)?82:("saving".equals(key)?35:60);
        if(Settings.System.canWrite(this))setBrightness(brightness);
        else toast("Profil tersimpan, tetapi kecerahan belum berubah karena izin belum aktif.");
        boolean needsFocus=!"balanced".equals(key);
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(needsFocus&&!nm.isNotificationPolicyAccessGranted()){
            safeSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            toast("Aktifkan akses Jangan Ganggu, lalu pilih profil lagi untuk menerapkannya.");
        } else if("competitive".equals(key))setFocus(true);
        else setFocus(false);
        refreshStatus();
    }

    private void renderGames(){
        if(gameList==null)return;gameList.removeAllViews();
        Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> results=getPackageManager().queryIntentActivities(q,0);
        ArrayList<ResolveInfo> apps=new ArrayList<>();
        for(ResolveInfo ri:results){if(ri.activityInfo==null||getPackageName().equals(ri.activityInfo.packageName))continue;
            ApplicationInfo ai=ri.activityInfo.applicationInfo;if((ai.flags&ApplicationInfo.FLAG_SYSTEM)!=0)continue;apps.add(ri);}
        Comparator<ResolveInfo> byName=(a,b)->Collator.getInstance(new Locale("id","ID")).compare(String.valueOf(a.loadLabel(getPackageManager())),String.valueOf(b.loadLabel(getPackageManager())));
        Collections.sort(apps,byName);List<ResolveInfo> src=apps;
        Set<String> favourites=new HashSet<>(getSharedPreferences("wgs3",MODE_PRIVATE).getStringSet("favourites",Collections.emptySet()));
        ArrayList<ResolveInfo> visible=new ArrayList<>();
        for(ResolveInfo ri:src){String name=String.valueOf(ri.loadLabel(getPackageManager())).toLowerCase(Locale.ROOT),pkg=ri.activityInfo.packageName.toLowerCase(Locale.ROOT);
            if(showFavoritesOnly&&!favourites.contains(ri.activityInfo.packageName))continue;
            if(searchQuery.isEmpty()||name.contains(searchQuery)||pkg.contains(searchQuery))visible.add(ri);}
        if(!showFavoritesOnly&&visible.isEmpty()){gameList.addView(text("Belum ada aplikasi yang cocok. Coba kata kunci lain atau periksa aplikasi yang terpasang.",9,MUTED,false),match());return;}
        Collections.sort(visible,(a,b)->{boolean af=favourites.contains(a.activityInfo.packageName),bf=favourites.contains(b.activityInfo.packageName);return af!=bf?(af?-1:1):byName.compare(a,b);});
        if(visible.isEmpty()){gameList.addView(text("Tidak ada aplikasi yang cocok.",10,MUTED,false),match());return;}
        int n=0;for(ResolveInfo ri:visible){if(n++>=40)break;addGame(ri,favourites.contains(ri.activityInfo.packageName));}
        if(visible.size()>40)gameList.addView(text("Menampilkan 40 dari "+visible.size()+" aplikasi.",9,MUTED,false),match());
    }

    private void addGame(ResolveInfo ri,boolean favourite){
        String pkg=ri.activityInfo.packageName;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams rlp=match();rlp.topMargin=dp(9);gameList.addView(row,rlp);
        ImageView icon=new ImageView(this);try{icon.setImageDrawable(ri.loadIcon(getPackageManager()));}catch(Exception ignored){}row.addView(icon,new LinearLayout.LayoutParams(dp(37),dp(37)));
        LinearLayout copy=new LinearLayout(this);copy.setOrientation(1);copy.setPadding(dp(8),0,dp(3),0);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        TextView name=text(String.valueOf(ri.loadLabel(getPackageManager())),11,WHITE,true);name.setMaxLines(1);copy.addView(name,match());
        TextView small=text(pkg,8,MUTED,false);small.setSingleLine(true);copy.addView(small,match());
        TextView fav=button(favourite?"★":"☆",SURFACE2,favourite?CYAN:MUTED);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(dp(34),dp(33));fp.leftMargin=dp(2);row.addView(fav,fp);
        fav.setOnClickListener(v->{Set<String>s=new HashSet<>(getSharedPreferences("wgs3",MODE_PRIVATE).getStringSet("favourites",Collections.emptySet()));if(s.contains(pkg))s.remove(pkg);else s.add(pkg);getSharedPreferences("wgs3",MODE_PRIVATE).edit().putStringSet("favourites",s).apply();renderGames();});
        TextView info=button("INFO",SURFACE2,MUTED);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(40),dp(33));ip.leftMargin=dp(3);row.addView(info,ip);info.setOnClickListener(v->appInfo(pkg));
        TextView launch=button("MAIN",Color.rgb(24,82,100),CYAN);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(51),dp(33));lp.leftMargin=dp(3);row.addView(launch,lp);launch.setOnClickListener(v->requestLaunch(pkg));
    }

    private void requestLaunch(String pkg){if(!Settings.canDrawOverlays(this)){pendingLaunch=pkg;requestOverlayPermission();}else{startOverlay();launchPackage(pkg);}}
    private void launchPackage(String pkg){try{Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)startActivity(i);else appInfo(pkg);}catch(Exception e){toast("Game tidak dapat dibuka.");}}
    private void requestOverlay(){if(!Settings.canDrawOverlays(this)){pendingOverlay=true;requestOverlayPermission();}else startOverlay();}
    private void requestOverlayPermission(){try{startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())),301);}catch(Exception e){toast("Aktifkan izin Tampil di atas aplikasi di Pengaturan Android.");}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==301&&Settings.canDrawOverlays(this)){
        if(pendingOverlay){pendingOverlay=false;startOverlay();}if(pendingLaunch!=null){String p=pendingLaunch;pendingLaunch=null;startOverlay();launchPackage(p);}}}
    private void startOverlay(){if(!Settings.canDrawOverlays(this))return;try{Intent i=new Intent(this,OverlayService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);refreshStatus();}catch(Exception e){toast("Panel belum bisa dimulai. Periksa izin overlay.");}}
    private void toggleFocus(){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(!nm.isNotificationPolicyAccessGranted()){safeSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);return;}
        boolean active=getSharedPreferences("wgs3",MODE_PRIVATE).getBoolean("focus_active",false);setFocus(!active);}
    private void setFocus(boolean enable){
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(!nm.isNotificationPolicyAccessGranted()){safeSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);toast("Izinkan akses Jangan Ganggu terlebih dahulu.");return;}
        android.content.SharedPreferences p=getSharedPreferences("wgs3",MODE_PRIVATE);
        try{boolean old=p.getBoolean("focus_active",false);if(enable&&!old){p.edit().putInt("previous_filter",nm.getCurrentInterruptionFilter()).apply();nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);p.edit().putBoolean("focus_active",true).apply();}
        else if(!enable&&old){nm.setInterruptionFilter(p.getInt("previous_filter",NotificationManager.INTERRUPTION_FILTER_ALL));p.edit().putBoolean("focus_active",false).apply();}}
        catch(SecurityException e){toast("Izin Jangan Ganggu tidak tersedia.");}refreshStatus();}
    private void requestWriteSettings(){try{startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception e){toast("Aktifkan izin ubah pengaturan sistem.");}}
    private void setBrightness(int percent){if(!Settings.System.canWrite(this))return;try{int value=Math.max(8,Math.min(255,Math.round(percent*2.55f)));
        Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,value);}
        catch(Exception e){toast("Kecerahan tidak dapat diubah.");}}
    private void refreshBrightness(){if(brightnessBar==null)return;if(!Settings.System.canWrite(this)){brightnessLabel.setText("IZIN");return;}try{int value=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,150);int p=Math.max(0,Math.min(100,Math.round(value*100f/255f)));brightnessBar.setProgress(p);brightnessLabel.setText(p+"%");}catch(Exception e){brightnessLabel.setText("--%");}}
    private void refreshStats(){Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=-1,temp=-1;if(b!=null){int raw=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,100);if(raw>=0&&scale>0)level=Math.round(raw*100f/scale);temp=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);}
        ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);if(batteryValue!=null)batteryValue.setText(level<0?"--":level+"%");
        if(tempValue!=null)tempValue.setText(temp<0?"--":String.format(Locale.US,"%.1f°C",temp/10f));if(ramValue!=null)ramValue.setText(String.format(Locale.US,"%.1f GB",m.availMem/1073741824f));}
    private void refreshStatus(){if(overlayValue!=null){boolean on=getSharedPreferences("game_space",MODE_PRIVATE).getBoolean("overlay_running",false);overlayValue.setText(on?"● Panel aktif — ketuk gelembung WX saat bermain.":"Panel belum aktif");overlayValue.setTextColor(on?Color.rgb(95,229,177):MUTED);}
        if(profileValue!=null){String p=getSharedPreferences("wgs3",MODE_PRIVATE).getString("profile","balanced");profileValue.setText("Profil aktif: "+("competitive".equals(p)?"KOMPETITIF":("saving".equals(p)?"HEMAT":"SEIMBANG")));}}
    private void appInfo(String pkg){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg)));}catch(Exception e){toast("Info aplikasi tidak tersedia.");}}
    private void openInternet(){try{if(Build.VERSION.SDK_INT>=29)startActivity(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY));else startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));}catch(Exception e){safeSettings(Settings.ACTION_WIFI_SETTINGS);}}
    private void safeSettings(String action){try{startActivity(new Intent(action));}catch(Exception e){try{startActivity(new Intent(Settings.ACTION_SETTINGS));}catch(Exception ignored){toast("Pengaturan tidak tersedia.");}}}

    private void tool(LinearLayout parent,String title,String subtitle,String action,Runnable run){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);parent.addView(row,new LinearLayout.LayoutParams(-1,dp(59)));
        LinearLayout c=new LinearLayout(this);c.setOrientation(1);row.addView(c,new LinearLayout.LayoutParams(0,-2,1));c.addView(text(title,10,WHITE,true),match());TextView d=text(subtitle,8,MUTED,false);d.setMaxLines(2);LinearLayout.LayoutParams dl=match();dl.topMargin=dp(2);c.addView(d,dl);
        TextView b=button(action,SURFACE2,CYAN);row.addView(b,new LinearLayout.LayoutParams(dp(62),dp(34)));b.setOnClickListener(v->run.run());row.setOnClickListener(v->run.run());}
    private TextView stat(LinearLayout row,String label,String value){LinearLayout c=card(SURFACE,13);c.setPadding(dp(8),dp(9),dp(6),dp(8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(72),1);if(row.getChildCount()>0)lp.leftMargin=dp(5);row.addView(c,lp);
        c.addView(text(label,7,MUTED,true),match());TextView v=text(value,17,WHITE,true);LinearLayout.LayoutParams vl=match();vl.topMargin=dp(6);c.addView(v,vl);return v;}
    private void section(LinearLayout root,String t,String d){space(root,18);root.addView(text(t,11,CYAN,true),match());TextView s=text(d,9,MUTED,false);LinearLayout.LayoutParams lp=match();lp.topMargin=dp(3);root.addView(s,lp);space(root,7);}
    private LinearLayout card(int color,int radius){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setBackground(round(color,radius));return c;}
    private TextView button(String value,int fill,int fg){TextView t=text(value,9,fg,true);t.setGravity(Gravity.CENTER);t.setBackground(round(fill,10));return t;}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));return t;}
    private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private void separator(LinearLayout p){android.view.View v=new android.view.View(this);v.setBackgroundColor(Color.rgb(37,54,71));p.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}private LinearLayout.LayoutParams wrap(){return new LinearLayout.LayoutParams(-2,-2);}
    private void space(LinearLayout p,int h){p.addView(new android.view.View(this),new LinearLayout.LayoutParams(1,dp(h)));}private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}