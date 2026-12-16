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
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

public class OverlayService extends Service {
    private static final String CHANNEL="wgs3_overlay", STOP="com.wijaya.gamespace.STOP_OVERLAY";
    private static final int ID=7301;
    private static final int PANEL=Color.rgb(13,28,45), PANEL2=Color.rgb(23,44,63), CYAN=Color.rgb(70,225,244), WHITE=Color.rgb(239,247,255), MUTED=Color.rgb(146,171,194);
    private WindowManager wm;private TextView bubble;private LinearLayout panel;private View rootView;private WindowManager.LayoutParams bubbleParams,panelParams;
    private TextView metrics,timer,focusButton,profileLabel;private boolean muted,timerRunning;private long timerStart,timerAccum;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable ticker=new Runnable(){public void run(){updateMetrics();if(panel!=null)handler.postDelayed(this,5000);}};
    private final Runnable clock=new Runnable(){public void run(){if(timer!=null)timer.setText(formatTime(elapsed()));if(timerRunning)handler.postDelayed(this,1000);}};

    @Override public void onCreate(){super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);restoreTimer();}
    @Override public int onStartCommand(Intent intent,int flags,int startId){if(intent!=null&&STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}showNotification();if(bubble==null)showBubble();
        getSharedPreferences("game_space",MODE_PRIVATE).edit().putBoolean("overlay_running",true).apply();return START_STICKY;}
    private void showNotification(){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);NotificationChannel ch=new NotificationChannel(CHANNEL,"Wijaya Game Space X",NotificationManager.IMPORTANCE_LOW);ch.setDescription("Panel gaming yang aktif.");nm.createNotificationChannel(ch);
        PendingIntent open=PendingIntent.getActivity(this,7301,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,7302,new Intent(this,OverlayService.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Wijaya Game Space aktif").setContentText("Ketuk gelembung WX untuk panel gaming.").setContentIntent(open).setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Matikan",stop).build();
        if(Build.VERSION.SDK_INT>=34)startForeground(ID,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(ID,n);}
    private void showBubble(){bubble=new TextView(this);bubble.setText("WX");bubble.setTextSize(13);bubble.setTextColor(Color.rgb(3,24,35));bubble.setTypeface(Typeface.create("sans-serif-black",1));bubble.setGravity(Gravity.CENTER);bubble.setBackground(circle());
        int sw=getResources().getDisplayMetrics().widthPixels;bubbleParams=new WindowManager.LayoutParams(dp(56),dp(56),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        bubbleParams.gravity=Gravity.TOP|Gravity.START;android.content.SharedPreferences bubblePrefs=getSharedPreferences("wgs3_overlay",MODE_PRIVATE);bubbleParams.x=Math.max(0,Math.min(Math.max(0,sw-dp(56)),bubblePrefs.getInt("x",Math.max(dp(8),sw-dp(72)))));int screenHeight=getResources().getDisplayMetrics().heightPixels;bubbleParams.y=Math.max(dp(25),Math.min(Math.max(dp(25),screenHeight-dp(80)),bubblePrefs.getInt("y",dp(245))));
        bubble.setOnTouchListener(new View.OnTouchListener(){float x,y;int sx,sy;boolean moved;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0){x=e.getRawX();y=e.getRawY();sx=bubbleParams.x;sy=bubbleParams.y;moved=false;return true;}
            if(e.getAction()==2){float dx=e.getRawX()-x,dy=e.getRawY()-y;if(Math.abs(dx)>dp(5)||Math.abs(dy)>dp(5))moved=true;if(moved){int maxX=Math.max(0,getResources().getDisplayMetrics().widthPixels-dp(56));int maxY=Math.max(dp(25),getResources().getDisplayMetrics().heightPixels-dp(80));bubbleParams.x=Math.max(0,Math.min(maxX,sx+(int)dx));bubbleParams.y=Math.max(dp(25),Math.min(maxY,sy+(int)dy));try{wm.updateViewLayout(bubble,bubbleParams);}catch(Exception ignored){}}return true;}
            if(e.getAction()==1){if(!moved)togglePanel();else getSharedPreferences("wgs3_overlay",MODE_PRIVATE).edit().putInt("x",bubbleParams.x).putInt("y",bubbleParams.y).apply();return true;}return true;}});
        try{wm.addView(bubble,bubbleParams);}catch(Exception e){bubble=null;stopSelf();}}
    private void togglePanel(){if(panel==null)showPanel();else hidePanel();}
    private void showPanel(){ScrollView scroll=new ScrollView(this);panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(13),dp(12),dp(13),dp(13));panel.setBackground(round(PANEL,18));panel.setElevation(dp(12));scroll.addView(panel);rootView=scroll;
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);panel.addView(head,new LinearLayout.LayoutParams(-1,dp(31)));TextView brand=label("WIJAYA GAME SPACE 3.1",11,CYAN,true);head.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView close=small("×",PANEL2,WHITE);head.addView(close,new LinearLayout.LayoutParams(dp(31),dp(29)));close.setOnClickListener(v->hidePanel());
        panel.addView(label("LIVE GAMING CONTROL",8,MUTED,true),new LinearLayout.LayoutParams(-1,-2));
        timer=label(formatTime(elapsed()),26,WHITE,true);timer.setGravity(Gravity.CENTER);timer.setTypeface(Typeface.create("monospace",Typeface.BOLD));LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,dp(43));tp.topMargin=dp(7);panel.addView(timer,tp);
        LinearLayout clockRow=new LinearLayout(this);clockRow.setOrientation(0);LinearLayout.LayoutParams cr=new LinearLayout.LayoutParams(-1,dp(34));panel.addView(clockRow,cr);addButton(clockRow,timerRunning?"JEDA":"MULAI",()->toggleTimer());addButton(clockRow,"RESET",()->resetTimer());
        metrics=label("Memuat status perangkat…",9,MUTED,false);metrics.setGravity(Gravity.CENTER);metrics.setPadding(dp(2),dp(6),dp(2),dp(5));panel.addView(metrics,new LinearLayout.LayoutParams(-1,-2));updateMetrics();

        section("PROFIL SESI");profileLabel=label(profileName(),9,CYAN,true);profileLabel.setGravity(Gravity.CENTER);panel.addView(profileLabel,new LinearLayout.LayoutParams(-1,dp(25)));
        LinearLayout pr=new LinearLayout(this);pr.setOrientation(0);LinearLayout.LayoutParams prl=new LinearLayout.LayoutParams(-1,dp(36));panel.addView(pr,prl);addButton(pr,"KOMPETITIF",()->applyProfile("competitive"));addButton(pr,"SEIMBANG",()->applyProfile("balanced"));addButton(pr,"HEMAT",()->applyProfile("saving"));

        section("KONTROL CEPAT");LinearLayout row=new LinearLayout(this);row.setOrientation(0);panel.addView(row,new LinearLayout.LayoutParams(-1,dp(37)));
        focusButton=small(focusName(),PANEL2,CYAN);row.addView(focusButton,new LinearLayout.LayoutParams(0,-1,1));focusButton.setOnClickListener(v->toggleFocus());
        TextView voice=small("VOICE FX",PANEL2,WHITE);LinearLayout.LayoutParams vl=new LinearLayout.LayoutParams(0,-1,1);vl.leftMargin=dp(6);row.addView(voice,vl);voice.setOnClickListener(v->openActivity(VoiceFxActivity.class));
        LinearLayout vol=new LinearLayout(this);vol.setOrientation(0);LinearLayout.LayoutParams volp=new LinearLayout.LayoutParams(-1,dp(37));volp.topMargin=dp(6);panel.addView(vol,volp);
        addButton(vol,"VOL −",()->volume(AudioManager.ADJUST_LOWER));addButton(vol,muted?"UNMUTE":"MUTE",this::toggleMute);addButton(vol,"VOL +",()->volume(AudioManager.ADJUST_RAISE));

        section("KECERAHAN LAYAR");SeekBar seek=new SeekBar(this);seek.setMax(100);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(CYAN));seek.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(34));panel.addView(seek,sp);
        if(Settings.System.canWrite(this)){try{seek.setProgress(Math.round(Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,150)*100f/255f));}catch(Exception ignored){seek.setProgress(55);}}else seek.setProgress(55);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int p,boolean from){if(!from)return;if(!Settings.System.canWrite(OverlayService.this)){openSettings(Settings.ACTION_MANAGE_WRITE_SETTINGS);return;}setBrightness(p);}});

        LinearLayout tools=new LinearLayout(this);tools.setOrientation(0);LinearLayout.LayoutParams toolp=new LinearLayout.LayoutParams(-1,dp(37));toolp.topMargin=dp(6);panel.addView(tools,toolp);
        addButton(tools,ScreenRecordService.isRecording()?"STOP REKAM":"REKAM LAYAR",()->openActivity(ScreenRecordActivity.class));
        addButton(tools,"APLIKASI",()->openSettings(Settings.ACTION_APPLICATION_SETTINGS));
        addButton(tools,"BATERAI",()->openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(0);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(36));bl.topMargin=dp(7);panel.addView(bottom,bl);
        addButton(bottom,"BERANDA",()->openActivity(MainActivity.class));addButton(bottom,"SEMBUNYIKAN",this::hidePanel);
        TextView stop=small("MATIKAN PANEL",Color.rgb(90,35,50),Color.rgb(255,190,199));LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,dp(34));st.topMargin=dp(6);panel.addView(stop,st);stop.setOnClickListener(v->stopSelf());

        int sw=getResources().getDisplayMetrics().widthPixels,sh=getResources().getDisplayMetrics().heightPixels;int panelWidth=Math.max(dp(220),Math.min(dp(302),sw-dp(20)));int panelHeight=Math.max(dp(300),Math.min(dp(580),sh-dp(50)));panelParams=new WindowManager.LayoutParams(panelWidth,panelHeight,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        panelParams.gravity=Gravity.TOP|Gravity.START;int bx=bubbleParams==null?sw-dp(70):bubbleParams.x,by=bubbleParams==null?dp(245):bubbleParams.y;
        panelParams.x=Math.max(dp(4),Math.min(Math.max(dp(4),sw-panelWidth-dp(4)),bx+dp(56)-panelWidth));panelParams.y=Math.min(Math.max(dp(25),by+dp(60)),Math.max(dp(25),sh-panelHeight-dp(25)));
        try{wm.addView(scroll,panelParams);handler.removeCallbacks(ticker);handler.post(ticker);if(timerRunning)handler.post(clock);}catch(Exception e){panel=null;rootView=null;}}
    private void section(String s){TextView t=label(s,8,CYAN,true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(9);lp.bottomMargin=dp(3);panel.addView(t,lp);}
    private void applyProfile(String p){getSharedPreferences("wgs3",MODE_PRIVATE).edit().putString("profile",p).apply();int value="competitive".equals(p)?82:("saving".equals(p)?35:60);if(Settings.System.canWrite(this))setBrightness(value);if("competitive".equals(p))setFocus(true);else if("saving".equals(p))setFocus(false);if(profileLabel!=null)profileLabel.setText(profileName());Toast.makeText(this,"Profil sesi disetel.",Toast.LENGTH_SHORT).show();}
    private String profileName(){String p=getSharedPreferences("wgs3",MODE_PRIVATE).getString("profile","balanced");return "competitive".equals(p)?"KOMPETITIF":("saving".equals(p)?"HEMAT":"SEIMBANG");}
    private void toggleFocus(){setFocus(!getSharedPreferences("wgs3",MODE_PRIVATE).getBoolean("focus_active",false));}
    private void setFocus(boolean on){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(!nm.isNotificationPolicyAccessGranted()){openSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);return;}
        android.content.SharedPreferences p=getSharedPreferences("wgs3",MODE_PRIVATE);try{boolean was=p.getBoolean("focus_active",false);if(on&&!was){p.edit().putInt("previous_filter",nm.getCurrentInterruptionFilter()).apply();nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);p.edit().putBoolean("focus_active",true).apply();}
        else if(!on&&was){nm.setInterruptionFilter(p.getInt("previous_filter",NotificationManager.INTERRUPTION_FILTER_ALL));p.edit().putBoolean("focus_active",false).apply();}}catch(SecurityException ignored){}
        if(focusButton!=null)focusButton.setText(focusName());}
    private String focusName(){return getSharedPreferences("wgs3",MODE_PRIVATE).getBoolean("focus_active",false)?"FOCUS ON":"FOCUS SHIELD";}
    private void setBrightness(int p){try{Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,Math.max(8,Math.min(255,Math.round(p*2.55f))));}catch(Exception ignored){}}
    private void updateMetrics(){if(metrics==null)return;Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=-1,temp=-1;if(b!=null){int raw=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,100);if(raw>=0&&scale>0)level=Math.round(raw*100f/scale);temp=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);}
        ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);metrics.setText("RAM "+String.format(Locale.US,"%.1f GB",m.availMem/1073741824f)+"  •  BAT "+(level<0?"--":level+"%")+"  •  SUHU BATERAI "+(temp<0?"--":String.format(Locale.US,"%.1f°C",temp/10f)));}
    private void addButton(LinearLayout row,String text,Runnable action){TextView b=small(text,PANEL2,WHITE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(row.getChildCount()>0)lp.leftMargin=dp(5);row.addView(b,lp);b.setOnClickListener(v->action.run());}
    private TextView small(String s,int bg,int fg){TextView t=label(s,8,fg,true);t.setGravity(Gravity.CENTER);t.setBackground(round(bg,9));return t;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));return t;}
    private void volume(int direction){((AudioManager)getSystemService(AUDIO_SERVICE)).adjustStreamVolume(AudioManager.STREAM_MUSIC,direction,0);muted=false;}
    private void toggleMute(){((AudioManager)getSystemService(AUDIO_SERVICE)).adjustStreamVolume(AudioManager.STREAM_MUSIC,muted?AudioManager.ADJUST_UNMUTE:AudioManager.ADJUST_MUTE,0);muted=!muted;}
    private void openActivity(Class<?> c){try{startActivity(new Intent(this,c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception ignored){}}
    private void openSettings(String action){try{startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){Toast.makeText(this,"Pengaturan tidak tersedia.",Toast.LENGTH_SHORT).show();}}
    private void toggleTimer(){if(timerRunning){timerAccum+=System.currentTimeMillis()-timerStart;timerRunning=false;handler.removeCallbacks(clock);}else{timerStart=System.currentTimeMillis();timerRunning=true;handler.removeCallbacks(clock);handler.post(clock);}persistTimer();if(timer!=null)timer.setText(formatTime(elapsed()));}
    private void resetTimer(){timerRunning=false;timerStart=0;timerAccum=0;handler.removeCallbacks(clock);persistTimer();if(timer!=null)timer.setText("00:00");}
    private void restoreTimer(){android.content.SharedPreferences p=getSharedPreferences("wgs3",MODE_PRIVATE);timerAccum=Math.max(0,p.getLong("timer_accum",0));timerRunning=p.getBoolean("timer_running",false);timerStart=p.getLong("timer_started_at",0);if(timerRunning&&timerStart<=0){timerRunning=false;timerStart=0;}if(!timerRunning)timerStart=0;}\n    private void persistTimer(){getSharedPreferences("wgs3",MODE_PRIVATE).edit().putLong("timer_accum",timerAccum).putBoolean("timer_running",timerRunning).putLong("timer_started_at",timerRunning?timerStart:0).apply();}\n    private long elapsed(){return timerAccum+(timerRunning?Math.max(0,System.currentTimeMillis()-timerStart):0);}
    private String formatTime(long ms){long s=Math.max(0,ms/1000),h=s/3600,m=(s%3600)/60,r=s%60;return h>0?String.format(Locale.US,"%02d:%02d:%02d",h,m,r):String.format(Locale.US,"%02d:%02d",m,r);}
    private GradientDrawable round(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private GradientDrawable circle(){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(130,242,255),CYAN,Color.rgb(36,151,201)});d.setShape(GradientDrawable.OVAL);d.setStroke(dp(2),Color.rgb(235,253,255));return d;}
    private void hidePanel(){handler.removeCallbacks(ticker);if(rootView!=null){try{wm.removeView(rootView);}catch(Exception ignored){}}panel=null;rootView=null;metrics=null;timer=null;focusButton=null;profileLabel=null;}
    private int dp(float v){return(int)(v*getResources().getDisplayMetrics().density+.5f);}
    private void removeViews(){hidePanel();if(bubble!=null){try{wm.removeView(bubble);}catch(Exception ignored){}bubble=null;}}
    @Override public void onDestroy(){persistTimer();removeViews();handler.removeCallbacksAndMessages(null);getSharedPreferences("game_space",MODE_PRIVATE).edit().putBoolean("overlay_running",false).apply();stopForeground(true);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}