package com.wijaya.gamespace;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

public class ScreenRecordActivity extends Activity {
    private static final int REQUEST_CAPTURE=7302;
    @Override protected void onCreate(Bundle state){super.onCreate(state);
        if(ScreenRecordService.isRecording()){stopService(new Intent(this,ScreenRecordService.class).setAction(ScreenRecordService.ACTION_STOP));Toast.makeText(this,"Permintaan berhenti merekam dikirim.",Toast.LENGTH_SHORT).show();finish();return;}
        MediaProjectionManager manager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        if(manager==null){Toast.makeText(this,"Perekaman layar tidak tersedia.",Toast.LENGTH_LONG).show();finish();return;}
        startActivityForResult(manager.createScreenCaptureIntent(),REQUEST_CAPTURE);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=REQUEST_CAPTURE)return;
        if(result==RESULT_OK&&data!=null){Intent service=new Intent(this,ScreenRecordService.class).putExtra(ScreenRecordService.EXTRA_RESULT_CODE,result).putExtra(ScreenRecordService.EXTRA_RESULT_DATA,data);
            try{if(Build.VERSION.SDK_INT>=26)startForegroundService(service);else startService(service);Toast.makeText(this,"Rekaman layar dimulai. Hentikan dari notifikasi.",Toast.LENGTH_LONG).show();}
            catch(Exception e){Toast.makeText(this,"Tidak dapat memulai rekaman.",Toast.LENGTH_LONG).show();}}
        else Toast.makeText(this,"Izin perekaman dibatalkan.",Toast.LENGTH_SHORT).show();finish();}
}