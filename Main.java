package local.v200;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;

public final class Main extends Activity {
    private Dash dash;
    private DashService service;
    private boolean bound;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable watch=new Runnable(){
        public void run(){
            if(service!=null)service.updateSelection(dash);
            ui.postDelayed(this,100);
        }
    };
    private final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName name,IBinder binder){
            service=((DashService.LocalBinder)binder).service();
            service.attach(dash);
        }
        public void onServiceDisconnected(ComponentName name){service=null;}
    };
    protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        dash=new Dash(this);
        dash.onResetFuel=()->{
            if(service!=null)service.resetTrip();
            else android.widget.Toast.makeText(this,"Dashboard reconnecting. Try again.",android.widget.Toast.LENGTH_SHORT).show();
        };
        setContentView(dash);
    }
    public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus)getWindow().getDecorView().setSystemUiVisibility(5894);
    }
    @Override protected void onStart(){
        super.onStart();
        Intent intent=new Intent(this,DashService.class);
        startForegroundService(intent);
        bound=bindService(intent,connection,BIND_AUTO_CREATE);
        watch.run();
    }
    @Override public void onBackPressed(){
        if(dash.editor.selecting()){dash.editor.finishSelection();return;}
        if(dash.editor.active()){dash.editor.end(false);return;}
        super.onBackPressed();
    }
    @Override protected void onStop(){
        ui.removeCallbacks(watch);
        if(service!=null)service.detach(dash);
        service=null;
        if(bound){unbindService(connection);bound=false;}
        super.onStop();
    }
}
