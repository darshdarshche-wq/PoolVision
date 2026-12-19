package com.poolvision.trainer;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import static com.poolvision.trainer.Engine.*;

/** A visible, manually calibrated overlay. No screen capture, injection, or concealed behavior. */
public final class OverlayService extends Service {
    private static final int EDIT_FLAGS=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
    private static final int LOCK_FLAGS=EDIT_FLAGS|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
    private WindowManager wm;
    private OverlayCanvas surface;
    private LinearLayout panel;
    private WindowManager.LayoutParams overlayParams,panelParams;
    private TextView message;
    private Button lockButton;
    private boolean locked;
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onCreate(){
        super.onCreate();
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("pool_live","PoolVision Live",NotificationManager.IMPORTANCE_LOW));
        Intent stop=new Intent(this,OverlayService.class).setAction("stop");
        PendingIntent stopIntent=PendingIntent.getService(this,10,stop,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification note=new Notification.Builder(this,"pool_live")
            .setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("PoolVision Live")
            .setContentText("مساعد تدريب مرئي — يمكن إيقافه في أي وقت").setOngoing(true)
            .addAction(new Notification.Action.Builder(null,"إيقاف",stopIntent).build()).build();
        startForeground(41,note);
        if(!Settings.canDrawOverlays(this)){stopSelf();return;}
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        try{createWindows();}catch(RuntimeException e){stopSelf();}
    }
    @Override public int onStartCommand(Intent i,int flags,int id){if(i!=null&&"stop".equals(i.getAction()))stopSelf();return START_NOT_STICKY;}
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private WindowManager.LayoutParams params(int width,int height,int flags){
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.START;
        return p;
    }
    private Button button(String name,Runnable action){
        Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setTextSize(15);b.setPadding(dp(5),0,dp(5),0);
        b.setMinWidth(dp(52));b.setMinimumWidth(dp(52));b.setMinimumHeight(dp(44));b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff25594c));
        b.setOnClickListener(v->action.run());return b;
    }
    private void createWindows(){
        surface=new OverlayCanvas();
        overlayParams=params(-1,-1,EDIT_FLAGS);
        wm.addView(surface,overlayParams);
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(5),dp(2),dp(5),dp(2));panel.setBackgroundColor(0xee122a25);
        message=new TextView(this);message.setTextColor(Color.WHITE);message.setTextSize(16);message.setPadding(dp(6),dp(3),dp(6),dp(3));panel.addView(message);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);panel.addView(row);
        row.addView(button("ضبط",()->edit(Mode.CALIBRATE)));
        row.addView(button("⚪",()->edit(Mode.CUE)));
        row.addView(button("+ كرة",()->edit(Mode.ADD)));
        row.addView(button("امسح",()->edit(Mode.REMOVE)));
        row.addView(button("تصويب",()->edit(Mode.AIM)));
        row.addView(button("أفضل",()->{if(locked)setLocked(false);surface.best();}));
        lockButton=button("قفل",()->setLocked(!locked));row.addView(lockButton);
        row.addView(button("×",()->stopSelf()));
        panelParams=params(-2,-2,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        panelParams.x=dp(8);panelParams.y=dp(8);wm.addView(panel,panelParams);
        message.setOnTouchListener(new View.OnTouchListener(){
            float startX,startY;int oldX,oldY;
            @Override public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){startX=e.getRawX();startY=e.getRawY();oldX=panelParams.x;oldY=panelParams.y;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){panelParams.x=Math.max(0,oldX+Math.round(e.getRawX()-startX));panelParams.y=Math.max(0,oldY+Math.round(e.getRawY()-startY));wm.updateViewLayout(panel,panelParams);return true;}
                return true;
            }
        });
        say("PoolVision Live · اضغط ضبط وحدد ركني الطاولة");
    }
    private void say(String s){if(message!=null)message.setText(s);}
    private void edit(Mode mode){if(locked)setLocked(false);surface.mode=mode;surface.first=null;surface.invalidate();
        switch(mode){case CALIBRATE:say("اضغط الركن العلوي الأيسر ثم السفلي الأيمن");break;case CUE:say("اضغط وسط البيضاء");break;case ADD:say("اضغط وسط كل كرة موجودة على الطاولة");break;case REMOVE:say("اضغط الكرة المراد حذفها");break;case AIM:say("اسحب اتجاه التصويب؛ ثم اضغط قفل");break;}
    }
    private void setLocked(boolean value){
        locked=value;overlayParams.flags=locked?LOCK_FLAGS:EDIT_FLAGS;
        // Android requires an untrusted non-touchable overlay to remain under its allowed obscuring opacity.
        overlayParams.alpha=locked?.72f:1f;
        wm.updateViewLayout(surface,overlayParams);lockButton.setText(locked?"فك القفل":"قفل");
        say(locked?"PoolVision Live · خطوط ثابتة، اللمس للتطبيق الخلفي":"PoolVision Live · تعديل الخطوط");surface.invalidate();
    }
    @Override public void onDestroy(){
        if(wm!=null){if(panel!=null)try{wm.removeView(panel);}catch(RuntimeException ignored){}if(surface!=null)try{wm.removeView(surface);}catch(RuntimeException ignored){}}
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
    private enum Mode{CALIBRATE,CUE,ADD,REMOVE,AIM}
    private final class OverlayCanvas extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF table=null;PointF first=null;Mode mode=Mode.CALIBRATE;ArrayList<Ball> balls=new ArrayList<>();
        double angle=0;int nextId=1;int lastW,lastH;
        OverlayCanvas(){super(OverlayService.this);setBackgroundColor(Color.TRANSPARENT);}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);if(lastW>0&&(w!=lastW||h!=lastH)){table=null;balls.clear();first=null;mode=Mode.CALIBRATE;say("تغيّر حجم الشاشة — اضبط الطاولة من جديد");}lastW=w;lastH=h;}
        Ball cue(){for(Ball b:balls)if(b.id==0)return b;return null;}
        V local(float x,float y){return new V((x-table.left)*W/table.width(),(y-table.top)*H/table.height());}
        float sx(double x){return table.left+(float)(x/W*table.width());}
        float sy(double y){return table.top+(float)(y/H*table.height());}
        Ball nearest(V p){Ball nearest=null;double best=32;for(Ball b:balls){double dist=p.sub(b.p).length();if(dist<best){nearest=b;best=dist;}}return nearest;}
        void best(){
            java.util.List<Shot> opts=shots(balls);Ball white=cue();
            if(white==null||opts.isEmpty()){say("حدد البيضاء والكرات أولًا، أو لا يوجد مسار مؤكد");return;}
            Shot s=opts.get(0);V d=s.ghost().sub(white.p);angle=Math.atan2(d.y(),d.x());mode=Mode.AIM;say(s.bank()==null?"أفضل تسديدة مباشرة — اضغط قفل":"أفضل تسديدة ارتداد — اضغط قفل");invalidate();
        }
        void line(Canvas c,V a,V b,int color,float width){paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(0xd0001715);paint.setStrokeWidth(dp(width+3));c.drawLine(sx(a.x()),sy(a.y()),sx(b.x()),sy(b.y()),paint);paint.setColor(color);paint.setStrokeWidth(dp(width));c.drawLine(sx(a.x()),sy(a.y()),sx(b.x()),sy(b.y()),paint);}
        void path(Canvas c,Ray r,int color,float width){if(r==null)return;for(int i=1;i<r.points().size();i++)line(c,r.points().get(i-1),r.points().get(i),color,width);}
        void ring(Canvas c,V q,int color,float radius){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2.5f));paint.setColor(color);c.drawCircle(sx(q.x()),sy(q.y()),radius,paint);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            if(table==null){if(first!=null){paint.setStyle(Paint.Style.STROKE);paint.setColor(0xff83f9cb);paint.setStrokeWidth(dp(3));c.drawCircle(first.x,first.y,dp(10),paint);}return;}
            if(!locked){paint.setStyle(Paint.Style.STROKE);paint.setColor(0x8892ffdf);paint.setStrokeWidth(dp(2));c.drawRect(table,paint);}
            Prediction pr=predict(balls,angle,3);
            if(pr!=null){path(c,pr.cue(),0xffffffff,4);path(c,pr.target(),0xffffda54,5);path(c,pr.after(),0xff5fffd4,4);
                if(pr.cue().hit()!=null){V q=pr.cue().points().get(pr.cue().points().size()-1);ring(c,q,0xff5fffd4,(float)(R*table.width()/W+dp(3)));}}
            if(!locked)for(Ball b:balls){ring(c,b.p,b.id==0?0xffffffff:0xffffda54,(float)(R*table.width()/W+dp(2)));}
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(locked)return false;int action=e.getAction();float x=e.getX(),y=e.getY();
            if(action==MotionEvent.ACTION_DOWN){
                if(mode==Mode.CALIBRATE){
                    if(first==null){first=new PointF(x,y);say("اضغط الركن السفلي الأيمن");}
                    else{float left=Math.min(x,first.x),top=Math.min(y,first.y),right=Math.max(x,first.x),bottom=Math.max(y,first.y);
                        if(right-left<dp(160)||bottom-top<dp(70)){first=null;say("المساحة صغيرة — حدد الركنين مجددًا");invalidate();return true;}
                        table=new RectF(left,top,right,bottom);first=null;balls.clear();mode=Mode.CUE;say("اضغط منتصف الكرة البيضاء");}
                    invalidate();return true;
                }
                if(table==null){edit(Mode.CALIBRATE);return true;}
                if(!table.contains(x,y))return true;
                V p=local(x,y);p=new V(Math.max(R,Math.min(W-R,p.x())),Math.max(R,Math.min(H-R,p.y())));
                if(mode==Mode.CUE){balls.removeIf(b->b.id==0);balls.add(new Ball(0,p,0xffffffff));mode=Mode.ADD;say("حدد الكرات الأخرى ثم تصويب أو أفضل");}
                else if(mode==Mode.ADD){Ball b=nearest(p);if(b==null)balls.add(new Ball(nextId++,p,0xffffda54));}
                else if(mode==Mode.REMOVE){Ball b=nearest(p);if(b!=null)balls.remove(b);}
                else if(mode==Mode.AIM)aim(x,y);
                invalidate();return true;
            }
            if(action==MotionEvent.ACTION_MOVE&&mode==Mode.AIM&&table!=null){aim(x,y);invalidate();}
            return true;
        }
        private void aim(float x,float y){Ball white=cue();if(white==null)return;V q=local(x,y).sub(white.p);if(q.length()>R)angle=Math.atan2(q.y(),q.x());}
    }
}
