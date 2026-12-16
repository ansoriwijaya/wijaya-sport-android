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
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int BG=Color.rgb(3,8,20), PANEL=Color.rgb(10,20,40), PANEL2=Color.rgb(15,31,58);
    private static final int CYAN=Color.rgb(0,210,255), BLUE=Color.rgb(30,105,255), PURPLE=Color.rgb(155,65,255);
    private static final int WHITE=Color.rgb(242,248,255), MUTED=Color.rgb(151,174,205), GREEN=Color.rgb(0,238,92);
    private LinearLayout gameList;
    private TextView batteryValue,tempValue,ramValue,overlayValue,profileValue;
    private ScrollView scroll;
    private View gameSection, assistantSection, toolsSection;
    private String searchQuery="",pendingLaunch;
    private boolean showFavoritesOnly,pendingOverlay;

    @Override protected void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);buildUi();}
    @Override protected void onResume(){super.onResume();refreshStats();refreshStatus();if(gameList!=null)renderGames();if(pendingOverlay&&Settings.canDrawOverlays(this)){pendingOverlay=false;startOverlay();}if(pendingLaunch!=null){String p=pendingLaunch;pendingLaunch=null;if(Settings.canDrawOverlays(this))startOverlay();launchPackage(p);}}

    private void buildUi(){
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setBackgroundColor(BG);
        scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(12),dp(16),dp(20));scroll.addView(root);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);root.addView(top,match());
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView logo=text("♛ WGS X",31,WHITE,true);logo.setTypeface(Typeface.create("sans-serif-black",Typeface.ITALIC));brand.addView(logo,match());
        TextView brandSub=text("WIJAYA GAME SPACE X",10,CYAN,true);brandSub.setLetterSpacing(.14f);brand.addView(brandSub,match());
        TextView settings=button("⚙",PANEL2,CYAN,23);top.addView(settings,new LinearLayout.LayoutParams(dp(52),dp(50)));settings.setOnClickListener(v->safeSettings(Settings.ACTION_SETTINGS));
        space(root,12);
        LinearLayout ready=new LinearLayout(this);ready.setGravity(Gravity.CENTER_VERTICAL);ready.setPadding(dp(12),dp(8),dp(14),dp(8));ready.setBackground(outline(Color.rgb(0,38,30),GREEN,30,1));root.addView(ready,wrap());
        ready.addView(text("ϟ",22,GREEN,true),wrap());TextView readyText=text("  GAMING MODE READY",12,GREEN,true);ready.addView(readyText,wrap());space(root,15);

        LinearLayout hero=card(PANEL,22);hero.setPadding(dp(16),dp(15),dp(16),dp(16));hero.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(5,30,65),Color.rgb(10,17,48),Color.rgb(38,10,75)}));root.addView(hero,match());
        LinearLayout heroHead=new LinearLayout(this);heroHead.setGravity(Gravity.CENTER_VERTICAL);hero.addView(heroHead,match());
        heroHead.addView(text("🎮  GAME CENTER",17,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        TextView manage=text("Kelola Game  ›",11,CYAN,true);heroHead.addView(manage,wrap());manage.setOnClickListener(v->jump(gameSection));
        space(hero,15);
        LinearLayout art=new LinearLayout(this);art.setGravity(Gravity.CENTER_VERTICAL);hero.addView(art,match());
        LinearLayout pitch=new LinearLayout(this);pitch.setOrientation(1);art.addView(pitch,new LinearLayout.LayoutParams(0,-2,1));
        pitch.addView(text("SIAP UNTUK",11,CYAN,true),match());
        TextView big=text("PENGALAMAN\nGAMING\nTERBAIK!",22,WHITE,true);big.setTypeface(Typeface.create("sans-serif-black",Typeface.NORMAL));big.setLineSpacing(dp(1),1f);LinearLayout.LayoutParams bp=match();bp.topMargin=dp(4);pitch.addView(big,bp);
        TextView desc=text("Semua kontrol bermain dalam satu tempat.",10,MUTED,false);desc.setLineSpacing(dp(3),1f);LinearLayout.LayoutParams descp=match();descp.topMargin=dp(8);pitch.addView(desc,descp);
        ImageView helmet=new ImageView(this);helmet.setImageResource(R.drawable.gaming_hero);helmet.setScaleType(ImageView.ScaleType.FIT_CENTER);art.addView(helmet,new LinearLayout.LayoutParams(dp(126),dp(142)));
        TextView play=button("▶   MAIN SEKARANG",CYAN,BG,14);play.setBackground(outline(Color.rgb(0,62,100),CYAN,12,2));LinearLayout.LayoutParams playp=new LinearLayout.LayoutParams(-1,dp(48));playp.topMargin=dp(14);hero.addView(play,playp);play.setOnClickListener(v->jump(gameSection));
        space(root,12);

        LinearLayout stats=new LinearLayout(this);stats.setOrientation(0);root.addView(stats,match());
        batteryValue=stat(stats,"▣","BATERAI","--",GREEN);tempValue=stat(stats,"♨","SUHU","--",Color.rgb(255,83,120));ramValue=stat(stats,"▦","RAM BEBAS","--",CYAN);
        space(root,18);
        section(root,"QUICK BOOST TOOLS","Akses cepat untuk menyiapkan sesi bermain.");
        LinearLayout quick=card(PANEL,18);quick.setPadding(dp(10),dp(10),dp(10),dp(10));root.addView(quick,match());
        LinearLayout qrow1=new LinearLayout(this);quick.addView(qrow1,match());
        quickTool(qrow1,"◎","FOCUS MODE","Kurangi gangguan",CYAN,this::toggleFocus);
        quickTool(qrow1,"✦","BERSIHKAN MEMORI","Kelola aplikasi",GREEN,()->safeSettings(Settings.ACTION_APPLICATION_SETTINGS));
        LinearLayout qrow2=new LinearLayout(this);LinearLayout.LayoutParams qr=match();qr.topMargin=dp(8);quick.addView(qrow2,qr);
        quickTool(qrow2,"▣","FLOATING PANEL","Panel saat bermain",PURPLE,this::requestOverlay);
        quickTool(qrow2,"⬡","SHIZUKU ACCESS","Akses lanjutan",Color.rgb(255,177,40),()->startActivity(new Intent(this,ShizukuAccessActivity.class)));
        
        gameSection=section(root,"GAME LIBRARY","Pilih game dari aplikasi yang terpasang di perangkat.");
        LinearLayout library=card(PANEL,18);library.setPadding(dp(12),dp(12),dp(12),dp(14));root.addView(library,match());
        EditText search=new EditText(this);search.setSingleLine(true);search.setTextColor(WHITE);search.setHintTextColor(MUTED);search.setHint("⌕  Cari game…");search.setTextSize(13);search.setPadding(dp(12),0,dp(12),0);search.setBackground(round(PANEL2,12));library.addView(search,new LinearLayout.LayoutParams(-1,dp(44)));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){searchQuery=s==null?"":s.toString().trim().toLowerCase(Locale.ROOT);renderGames();}public void afterTextChanged(Editable e){}});
        LinearLayout libHead=new LinearLayout(this);libHead.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams lhp=match();lhp.topMargin=dp(10);library.addView(libHead,lhp);
        TextView scope=text("APLIKASI TERPASANG",9,CYAN,true);libHead.addView(scope,new LinearLayout.LayoutParams(0,-2,1));
        TextView toggle=button("☆ FAVORIT",PANEL2,WHITE,9);libHead.addView(toggle,new LinearLayout.LayoutParams(dp(105),dp(34)));
        toggle.setOnClickListener(v->{showFavoritesOnly=!showFavoritesOnly;toggle.setText(showFavoritesOnly?"SEMUA GAME":"☆ FAVORIT");scope.setText(showFavoritesOnly?"FAVORIT TERSIMPAN":"APLIKASI TERPASANG");renderGames();});
        gameList=new LinearLayout(this);gameList.setOrientation(1);LinearLayout.LayoutParams gl=match();gl.topMargin=dp(5);library.addView(gameList,gl);

        assistantSection=section(root,"GAME ASSISTANT","Panel pendamping dan fitur bantuan saat bermain.");
        LinearLayout assistant=card(PANEL,18);assistant.setPadding(dp(12),dp(8),dp(12),dp(8));root.addView(assistant,match());
        tool(assistant,"FLOATING GAMING PANEL","Tampilkan kontrol mengambang di atas game","BUKA",this::requestOverlay,CYAN);
        separator(assistant);
        tool(assistant,"FOCUS SHIELD","Mode Jangan Ganggu saat bermain","ATUR",this::toggleFocus,PURPLE);
        separator(assistant);
        tool(assistant,"VOICE FX STUDIO","Pratinjau efek suara lokal","BUKA",()->startActivity(new Intent(this,VoiceFxActivity.class)),CYAN);

        toolsSection=section(root,"TOOLS & DEVICE","Pemantauan dan pintasan pengaturan perangkat.");
        LinearLayout device=card(PANEL,18);device.setPadding(dp(12),dp(8),dp(12),dp(8));root.addView(device,match());
        tool(device,"SCREEN RECORDER","Rekam layar setelah izin sistem diberikan","REKAM",()->startActivity(new Intent(this,ScreenRecordActivity.class)),CYAN);
        separator(device);
        tool(device,"KELOLA APLIKASI","Buka pengaturan aplikasi Android","BUKA",()->safeSettings(Settings.ACTION_APPLICATION_SETTINGS),GREEN);
        separator(device);
        tool(device,"PENGATURAN BATERAI","Lihat penggunaan daya perangkat","BUKA",()->safeSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS),Color.rgb(255,177,40));
        space(root,14);
        TextView note=text("CATATAN ANDROID  •  Data RAM, baterai, dan suhu dibaca dari sistem. Android tidak mengizinkan aplikasi biasa melakukan overclock CPU/GPU atau menjamin kenaikan FPS. Bersihkan Memori membuka pengelolaan aplikasi; tidak mematikan paksa aplikasi lain secara diam-diam. Voice FX belum menjadi mikrofon virtual untuk game.",9,MUTED,false);note.setLineSpacing(dp(3),1f);root.addView(note,match());
        TextView footer=text("WIJAYA GAME SPACE X  •  3.3.0",9,MUTED,true);footer.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fp=match();fp.topMargin=dp(16);root.addView(footer,fp);

        LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);nav.setPadding(dp(5),dp(7),dp(5),dp(7));nav.setBackground(round(Color.rgb(5,14,31),18));page.addView(nav,new LinearLayout.LayoutParams(-1,dp(67)));
        navItem(nav,"⌂","Beranda",()->scroll.smoothScrollTo(0,0),true);
        navItem(nav,"🎮","Game",()->jump(gameSection),false);
        navItem(nav,"◉","Assistant",()->jump(assistantSection),false);
        navItem(nav,"▣","Tools",()->jump(toolsSection),false);
        setContentView(page);renderGames();refreshStats();refreshStatus();
    }

    private void jump(View v){if(v!=null)scroll.post(()->scroll.smoothScrollTo(0,Math.max(0,v.getTop()-dp(8))));}
    private void navItem(LinearLayout row,String icon,String label,Runnable action,boolean active){LinearLayout item=new LinearLayout(this);item.setOrientation(1);item.setGravity(Gravity.CENTER);row.addView(item,new LinearLayout.LayoutParams(0,-1,1));TextView i=text(icon,22,active?CYAN:WHITE,true);item.addView(i,wrap());TextView t=text(label,10,active?CYAN:WHITE,true);item.addView(t,wrap());item.setOnClickListener(v->action.run());}
    private View section(LinearLayout root,String title,String subtitle){space(root,17);TextView t=text(title,13,CYAN,true);root.addView(t,match());TextView d=text(subtitle,9,MUTED,false);LinearLayout.LayoutParams p=match();p.topMargin=dp(3);root.addView(d,p);space(root,7);return t;}
    private void quickTool(LinearLayout row,String icon,String title,String sub,int accent,Runnable action){LinearLayout tile=new LinearLayout(this);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(8),dp(9),dp(6),dp(9));tile.setBackground(round(PANEL2,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(76),1);if(row.getChildCount()>0)p.leftMargin=dp(7);row.addView(tile,p);TextView ic=text(icon,27,accent,true);ic.setGravity(Gravity.CENTER);tile.addView(ic,new LinearLayout.LayoutParams(dp(40),dp(48)));LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(6),0,0,0);tile.addView(c,new LinearLayout.LayoutParams(0,-2,1));TextView h=text(title,9,WHITE,true);h.setMaxLines(2);c.addView(h,match());TextView d=text(sub,8,MUTED,false);d.setMaxLines(2);LinearLayout.LayoutParams dp=match();dp.topMargin=dp(3);c.addView(d,dp);tile.setOnClickListener(v->action.run());}
    private void profileDummy(){}
    private void tool(LinearLayout parent,String title,String subtitle,String action,Runnable run,int accent){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);parent.addView(row,new LinearLayout.LayoutParams(-1,dp(61)));LinearLayout c=new LinearLayout(this);c.setOrientation(1);row.addView(c,new LinearLayout.LayoutParams(0,-2,1));c.addView(text(title,10,WHITE,true),match());TextView d=text(subtitle,8,MUTED,false);d.setMaxLines(2);LinearLayout.LayoutParams dl=match();dl.topMargin=dp(2);c.addView(d,dl);TextView b=button(action,PANEL2,accent,9);row.addView(b,new LinearLayout.LayoutParams(dp(64),dp(35)));b.setOnClickListener(v->run.run());row.setOnClickListener(v->run.run());}
    private TextView stat(LinearLayout row,String icon,String label,String value,int accent){LinearLayout c=card(PANEL,13);c.setPadding(dp(8),dp(8),dp(6),dp(8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(88),1);if(row.getChildCount()>0)p.leftMargin=dp(6);row.addView(c,p);LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);c.addView(h,match());h.addView(text(icon,17,accent,true),wrap());TextView l=text(" "+label,8,MUTED,true);h.addView(l,wrap());TextView v=text(value,17,WHITE,true);LinearLayout.LayoutParams vp=match();vp.topMargin=dp(7);c.addView(v,vp);return v;}
    private void renderGames(){if(gameList==null)return;gameList.removeAllViews();Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> results=getPackageManager().queryIntentActivities(q,0);ArrayList<ResolveInfo> apps=new ArrayList<>();for(ResolveInfo ri:results){if(ri.activityInfo==null||getPackageName().equals(ri.activityInfo.packageName))continue;ApplicationInfo ai=ri.activityInfo.applicationInfo;if((ai.flags&ApplicationInfo.FLAG_SYSTEM)!=0)continue;apps.add(ri);}Comparator<ResolveInfo> byName=(a,b)->Collator.getInstance(new Locale("id","ID")).compare(String.valueOf(a.loadLabel(getPackageManager())),String.valueOf(b.loadLabel(getPackageManager())));Collections.sort(apps,byName);Set<String> favs=new HashSet<>(getSharedPreferences("wgs3",MODE_PRIVATE).getStringSet("favourites",Collections.emptySet()));ArrayList<ResolveInfo> visible=new ArrayList<>();for(ResolveInfo ri:apps){String name=String.valueOf(ri.loadLabel(getPackageManager())).toLowerCase(Locale.ROOT),pkg=ri.activityInfo.packageName.toLowerCase(Locale.ROOT);if(showFavoritesOnly&&!favs.contains(ri.activityInfo.packageName))continue;if(searchQuery.isEmpty()||name.contains(searchQuery)||pkg.contains(searchQuery))visible.add(ri);}Collections.sort(visible,(a,b)->{boolean af=favs.contains(a.activityInfo.packageName),bf=favs.contains(b.activityInfo.packageName);return af!=bf?(af?-1:1):byName.compare(a,b);});if(visible.isEmpty()){gameList.addView(text("Belum ada game/aplikasi yang cocok.",10,MUTED,false),match());return;}int n=0;for(ResolveInfo ri:visible){if(n++>=35)break;addGame(ri,favs.contains(ri.activityInfo.packageName));}}
    private void addGame(ResolveInfo ri,boolean favourite){String pkg=ri.activityInfo.packageName;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(7),dp(5),dp(5),dp(5));row.setBackground(round(PANEL2,12));LinearLayout.LayoutParams rp=match();rp.topMargin=dp(7);gameList.addView(row,rp);ImageView icon=new ImageView(this);try{icon.setImageDrawable(ri.loadIcon(getPackageManager()));}catch(Exception ignored){}row.addView(icon,new LinearLayout.LayoutParams(dp(37),dp(37)));LinearLayout copy=new LinearLayout(this);copy.setOrientation(1);copy.setPadding(dp(8),0,dp(3),0);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));TextView name=text(String.valueOf(ri.loadLabel(getPackageManager())),10,WHITE,true);name.setMaxLines(1);copy.addView(name,match());TextView pkgText=text(pkg,7,MUTED,false);pkgText.setSingleLine(true);copy.addView(pkgText,match());TextView fav=button(favourite?"★":"☆",PANEL, favourite?CYAN:MUTED,12);row.addView(fav,new LinearLayout.LayoutParams(dp(32),dp(32)));fav.setOnClickListener(v->{Set<String>s=new HashSet<>(getSharedPreferences("wgs3",MODE_PRIVATE).getStringSet("favourites",Collections.emptySet()));if(s.contains(pkg))s.remove(pkg);else s.add(pkg);getSharedPreferences("wgs3",MODE_PRIVATE).edit().putStringSet("favourites",s).apply();renderGames();});TextView launch=button("MAIN",Color.rgb(0,80,117),CYAN,9);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(48),dp(32));lp.leftMargin=dp(5);row.addView(launch,lp);launch.setOnClickListener(v->requestLaunch(pkg));}
    private void requestLaunch(String pkg){if(!Settings.canDrawOverlays(this)){pendingLaunch=pkg;requestOverlayPermission();}else{startOverlay();launchPackage(pkg);}}
    private void launchPackage(String pkg){try{Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)startActivity(i);else appInfo(pkg);}catch(Exception e){toast("Game tidak dapat dibuka.");}}
    private void requestOverlay(){if(!Settings.canDrawOverlays(this)){pendingOverlay=true;requestOverlayPermission();}else startOverlay();}
    private void requestOverlayPermission(){try{startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())),301);}catch(Exception e){toast("Aktifkan izin Tampil di atas aplikasi.");}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==301&&Settings.canDrawOverlays(this)){if(pendingOverlay){pendingOverlay=false;startOverlay();}if(pendingLaunch!=null){String p=pendingLaunch;pendingLaunch=null;startOverlay();launchPackage(p);}}}
    private void startOverlay(){if(!Settings.canDrawOverlays(this))return;try{Intent i=new Intent(this,OverlayService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);refreshStatus();}catch(Exception e){toast("Panel belum bisa dimulai. Periksa izin overlay.");}}
    private void toggleFocus(){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(!nm.isNotificationPolicyAccessGranted()){safeSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);return;}boolean active=getSharedPreferences("wgs3",MODE_PRIVATE).getBoolean("focus_active",false);setFocus(!active);}
    private void setFocus(boolean enable){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(!nm.isNotificationPolicyAccessGranted()){safeSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);toast("Izinkan akses Jangan Ganggu terlebih dahulu.");return;}android.content.SharedPreferences p=getSharedPreferences("wgs3",MODE_PRIVATE);try{boolean old=p.getBoolean("focus_active",false);if(enable&&!old){p.edit().putInt("previous_filter",nm.getCurrentInterruptionFilter()).apply();nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);p.edit().putBoolean("focus_active",true).apply();}else if(!enable&&old){nm.setInterruptionFilter(p.getInt("previous_filter",NotificationManager.INTERRUPTION_FILTER_ALL));p.edit().putBoolean("focus_active",false).apply();}}catch(SecurityException e){toast("Izin Jangan Ganggu tidak tersedia.");}refreshStatus();}
    private void refreshStats(){Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=-1,temp=-1;if(b!=null){int raw=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,100);if(raw>=0&&scale>0)level=Math.round(raw*100f/scale);temp=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);}ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);if(batteryValue!=null)batteryValue.setText(level<0?"--":level+"%");if(tempValue!=null)tempValue.setText(temp<0?"--":String.format(Locale.US,"%.1f°C",temp/10f));if(ramValue!=null)ramValue.setText(String.format(Locale.US,"%.1f GB",m.availMem/1073741824f));}
    private void refreshStatus(){if(overlayValue!=null){boolean on=getSharedPreferences("game_space",MODE_PRIVATE).getBoolean("overlay_running",false);overlayValue.setText(on?"● Panel aktif":"Panel belum aktif");}if(profileValue!=null)profileValue.setText("Profil sesi: SEIMBANG");}
    private void appInfo(String pkg){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg)));}catch(Exception e){toast("Info aplikasi tidak tersedia.");}}
    private void safeSettings(String action){try{startActivity(new Intent(action));}catch(Exception e){try{startActivity(new Intent(Settings.ACTION_SETTINGS));}catch(Exception ignored){toast("Pengaturan tidak tersedia.");}}}
    private LinearLayout card(int color,int radius){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setBackground(round(color,radius));return c;}
    private TextView button(String value,int fill,int fg,int size){TextView t=text(value,size,fg,true);t.setGravity(Gravity.CENTER);t.setBackground(round(fill,11));return t;}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));return t;}
    private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private GradientDrawable outline(int fill,int stroke,int radius,int width){GradientDrawable d=round(fill,radius);d.setStroke(dp(width),stroke);return d;}
    private void separator(LinearLayout p){View v=new View(this);v.setBackgroundColor(Color.rgb(35,53,83));p.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}private LinearLayout.LayoutParams wrap(){return new LinearLayout.LayoutParams(-2,-2);}
    private void space(LinearLayout p,int h){p.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
