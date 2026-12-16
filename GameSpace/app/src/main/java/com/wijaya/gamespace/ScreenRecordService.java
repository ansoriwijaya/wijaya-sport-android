package com.wijaya.gamespace;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;

public class ScreenRecordService extends Service {
    public static final String ACTION_STOP="com.wijaya.gamespace.STOP_RECORDING",EXTRA_RESULT_CODE="resultCode",EXTRA_RESULT_DATA="resultData";
    private static final String CHANNEL="wgs3_record",ID_NAME="Wijaya Game Space recording";private static final int ID=7303;
    private static volatile boolean recording;
    private MediaProjection projection;private MediaRecorder recorder;private VirtualDisplay virtualDisplay;private File file;private boolean stopping;
    private final Handler handler=new Handler(Looper.getMainLooper());private MediaProjection.Callback callback;
    public static boolean isRecording(){return recording;}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null&&ACTION_STOP.equals(intent.getAction())){stopCapture();return START_NOT_STICKY;}if(recording)return START_NOT_STICKY;
        showNotification();int result=intent==null?Activity.RESULT_CANCELED:intent.getIntExtra(EXTRA_RESULT_CODE,Activity.RESULT_CANCELED);Intent data=null;
        if(intent!=null){if(Build.VERSION.SDK_INT>=33)data=intent.getParcelableExtra(EXTRA_RESULT_DATA,Intent.class);else data=intent.getParcelableExtra(EXTRA_RESULT_DATA);}
        if(result!=Activity.RESULT_OK||data==null){stopSelf();return START_NOT_STICKY;}startCapture(result,data);return START_NOT_STICKY;}
    private void showNotification(){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);NotificationChannel ch=new NotificationChannel(CHANNEL,ID_NAME,NotificationManager.IMPORTANCE_LOW);ch.setDescription("Kontrol perekaman layar.");nm.createNotificationChannel(ch);
        PendingIntent stop=PendingIntent.getService(this,7304,new Intent(this,ScreenRecordService.class).setAction(ACTION_STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent open=PendingIntent.getActivity(this,7305,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.presence_video_online).setContentTitle(ID_NAME).setContentText("Tekan Hentikan saat selesai.").setContentIntent(open).setOngoing(true).addAction(android.R.drawable.ic_media_pause,"Hentikan",stop).build();
        if(Build.VERSION.SDK_INT>=29)startForeground(ID,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);else startForeground(ID,n);}
    private void startCapture(int result,Intent data){try{
        MediaProjectionManager manager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);projection=manager.getMediaProjection(result,data);if(projection==null)throw new IllegalStateException("Izin capture tidak tersedia.");
        DisplayMetrics dm=new DisplayMetrics();((WindowManager)getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);int w=Math.max(2,dm.widthPixels-(dm.widthPixels%2)),h=Math.max(2,dm.heightPixels-(dm.heightPixels%2));
        File dir=getExternalFilesDir(Environment.DIRECTORY_MOVIES);if(dir==null)dir=getFilesDir();if(!dir.exists()&&!dir.mkdirs())throw new IllegalStateException("Folder video tidak tersedia.");file=new File(dir,"wgs3_"+System.currentTimeMillis()+".mp4");
        recorder=Build.VERSION.SDK_INT>=31?new MediaRecorder(this):new MediaRecorder();recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        recorder.setVideoSize(w,h);recorder.setVideoFrameRate(30);recorder.setVideoEncodingBitRate(4000000);recorder.setOutputFile(file.getAbsolutePath());recorder.prepare();
        callback=new MediaProjection.Callback(){@Override public void onStop(){if(!stopping)stopCapture();}};projection.registerCallback(callback,handler);
        virtualDisplay=projection.createVirtualDisplay("WijayaGameSpaceScreenCapture",w,h,dm.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,recorder.getSurface(),null,handler);
        recorder.start();recording=true;
    }catch(Exception e){stopCapture();}}
    private void stopCapture(){if(stopping)return;stopping=true;recording=false;
        if(virtualDisplay!=null){try{virtualDisplay.release();}catch(Exception ignored){}virtualDisplay=null;}
        if(projection!=null){try{if(callback!=null)projection.unregisterCallback(callback);projection.stop();}catch(Exception ignored){}projection=null;}
        boolean valid=false;if(recorder!=null){try{recorder.stop();valid=true;}catch(Exception ignored){}try{recorder.reset();}catch(Exception ignored){}try{recorder.release();}catch(Exception ignored){}recorder=null;}
        if(valid&&file!=null&&file.exists())saveToGallery(file);stopForeground(true);stopSelf();}
    private void saveToGallery(File source){if(Build.VERSION.SDK_INT<29)return;try{
        ContentValues values=new ContentValues();values.put(MediaStore.Video.Media.DISPLAY_NAME,"WijayaGameSpace_"+System.currentTimeMillis()+".mp4");values.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");values.put(MediaStore.Video.Media.RELATIVE_PATH,Environment.DIRECTORY_MOVIES+"/WijayaGameSpace");values.put(MediaStore.Video.Media.IS_PENDING,1);
        android.net.Uri uri=getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);if(uri==null)return;
        try(FileInputStream in=new FileInputStream(source);OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IllegalStateException();byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}
        ContentValues done=new ContentValues();done.put(MediaStore.Video.Media.IS_PENDING,0);getContentResolver().update(uri,done,null,null);
    }catch(Exception ignored){}}
    @Override public void onDestroy(){if(!stopping)stopCapture();if(file!=null&&file.exists()&&file.length()==0)file.delete();super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}