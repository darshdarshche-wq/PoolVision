package com.poolvision.trainer;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static com.poolvision.trainer.Engine.*;

public class MainActivity extends Activity {
    private Table table;
    private TextView status;
    private Button move;
    private int selection=0;
    private boolean requestingOverlay;
    private java.util.List<Shot> options=new ArrayList<>();
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(14,29,37));root.setPadding(dp(12),dp(6),dp(12),dp(6));
        status=new TextView(this);status.setTextColor(Color.WHITE);status.setTextSize(20);status.setGravity(Gravity.CENTER);root.addView(status);
        table=new Table();root.addView(table,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER);root.addView(bar,new LinearLayout.LayoutParams(-1,dp(54)));
        button(bar,"LIVE",()->startOverlay());
        button(bar,"أفضل تسديدة",()->{options=shots(table.balls);selection=0;choose();});
        button(bar,"بديل",()->{if(!options.isEmpty()){selection=(selection+1)%options.size();choose();}});
        move=button(bar,"تحريك الكرات",()->{table.edit=!table.edit;move.setText(table.edit?"تصويب":"تحريك الكرات");table.invalidate();});
        button(bar,"اضرب",()->table.fire());
        button(bar,"إعادة",()->{table.reset();options.clear();});
        setContentView(root);table.reset();
    }
    private void startOverlay(){
        new android.app.AlertDialog.Builder(this).setTitle("PoolVision Live")
            .setMessage("مساعد تصويب شفاف ومرئي. استخدمه فقط في التدريب والتطبيقات التي تسمح بالمساعدة. يتم ضبط مكان الترابيزة والكرات والزاوية يدويًا. لا يقرأ الشاشة ولا يتحكم في تطبيق آخر.")
            .setPositiveButton("تشغيل", (d,w)->{
                if(!Settings.canDrawOverlays(this)){
                    requestingOverlay=true;
                    Intent intent=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));
                    startActivity(intent);
                }else launchOverlay();
            }).setNegativeButton("إلغاء",null).show();
    }
    private void launchOverlay(){
        if(!Settings.canDrawOverlays(this))return;
        startForegroundService(new Intent(this,OverlayService.class));
        moveTaskToBack(true);
    }
    @Override protected void onResume(){super.onResume();if(requestingOverlay){requestingOverlay=false;if(Settings.canDrawOverlays(this))launchOverlay();}}
    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private Button button(LinearLayout b,String s,Runnable action){Button x=new Button(this);x.setText(s);x.setTextSize(17);x.setAllCaps(false);x.setTextColor(0xffe8fff2);x.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff245b50));b.addView(x,new LinearLayout.LayoutParams(0,-1,1));x.setOnClickListener(v->action.run());return x;}
    private void choose(){if(table.running)return;if(options.isEmpty()){status.setText("لا توجد تسديدة هندسية واضحة");return;}Shot s=options.get(selection);Ball cue=table.cue();if(cue==null)return;V d=s.ghost().sub(cue.p);table.angle=Math.atan2(d.y(),d.x());table.edit=false;move.setText("تحريك الكرات");table.invalidate();status.setText((s.bank()==null?"تسديدة مباشرة":"تسديدة على الحافة")+"  •  "+(selection+1)+" / "+options.size());}
    class Table extends View{
        final ArrayList<Ball> balls=new ArrayList<>();final Paint p=new Paint(3);
        double angle=0;boolean edit=false,running=false;Ball drag;float scale=1,ox,oy;long prev;
        Table(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        Ball cue(){for(Ball b:balls)if(b.id==0&&!b.sunk)return b;return null;}
        void reset(){running=false;edit=false;balls.clear();balls.add(new Ball(0,new V(230,240),0xfff7f9ee));int[] colors={0xffffc74a,0xff5cd1e9,0xffef6b79,0xffab93ff,0xff56d3a0,0xffff9753,0xffe9e5cb};double[][] xy={{490,125},{630,340},{745,170},{430,330},{795,380},{690,95},{535,245}};for(int i=0;i<xy.length;i++)balls.add(new Ball(i+1,new V(xy[i][0],xy[i][1]),colors[i]));angle=0;status.setText("اسحب إصبعك لتوجيه التصويب");if(move!=null)move.setText("تحريك الكرات");invalidate();}
        void fire(){Ball c=cue();if(c==null||running)return;options.clear();c.v=new V(Math.cos(angle)*900,Math.sin(angle)*900);running=true;prev=System.nanoTime();postInvalidateOnAnimation();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);
            if(running){long now=System.nanoTime();double dt=Math.min(.035,(now-prev)/1e9);prev=now;for(int i=0;i<4;i++)step(balls,dt/4);running=balls.stream().anyMatch(b->b.v.length()>4);if(running)postInvalidateOnAnimation();else {Ball cb=cue();if(cb==null){for(Ball b:balls)if(b.id==0){b.sunk=false;b.p=new V(240,240);b.v=new V(0,0);break;}}status.setText("اختر التسديدة التالية");}}
            scale=(float)Math.min(getWidth()/(W+54),getHeight()/(H+54));ox=(getWidth()-(float)W*scale)/2;oy=(getHeight()-(float)H*scale)/2;
            c.save();c.translate(ox,oy);c.scale(scale,scale);
            fill(c,-25,-25,(float)W+25,(float)H+25,0xffb17b49);fill(c,-12,-12,(float)W+12,(float)H+12,0xff172f34);fill(c,0,0,(float)W,(float)H,0xff205e59);
            for(V pocket:POCKETS)circle(c,pocket,23,0xff091419,false,0);
            if(!running&&!edit){Prediction f=predict(balls,angle,3);if(f!=null){path(c,f.cue(),0xfff5fff8,7);path(c,f.target(),0xffffd865,9);path(c,f.after(),0xff76f3dc,6);if(f.cue().hit()!=null){V q=f.cue().points().get(f.cue().points().size()-1);circle(c,q,15,0xff76f3dc,true,4);}}}
            for(Ball b:balls)if(!b.sunk){circle(c,b.p,13,0xff132b2d,false,0);circle(c,b.p,11,b.color,false,0);circle(c,b.p.add(new V(-3,-4)),3,0x9fffffff,false,0);}
            c.restore();
        }
        void fill(Canvas c,float x,float y,float r,float b,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawRoundRect(x,y,r,b,12,12,p);}
        void circle(Canvas c,V v,float r,int color,boolean stroke,float width){p.setStyle(stroke?Paint.Style.STROKE:Paint.Style.FILL);p.setStrokeWidth(width);p.setColor(color);c.drawCircle((float)v.x(),(float)v.y(),r,p);p.setStyle(Paint.Style.FILL);}
        void path(Canvas c,Ray r,int color,float width){if(r==null)return;p.setStrokeCap(Paint.Cap.ROUND);for(int i=1;i<r.points().size();i++){V a=r.points().get(i-1),b=r.points().get(i);p.setColor(0xff10302e);p.setStrokeWidth(width+5);c.drawLine((float)a.x(),(float)a.y(),(float)b.x(),(float)b.y(),p);p.setColor(color);p.setStrokeWidth(width);c.drawLine((float)a.x(),(float)a.y(),(float)b.x(),(float)b.y(),p);}}
        @Override public boolean onTouchEvent(android.view.MotionEvent event){if(running)return true;V point=new V((event.getX()-ox)/scale,(event.getY()-oy)/scale);if(event.getAction()==MotionEvent.ACTION_DOWN||event.getAction()==MotionEvent.ACTION_MOVE){
            if(edit){if(event.getAction()==MotionEvent.ACTION_DOWN){drag=null;double best=30;for(Ball b:balls)if(!b.sunk&&b.p.sub(point).length()<best){best=b.p.sub(point).length();drag=b;}}
                if(drag!=null){V q=new V(Math.max(R,Math.min(W-R,point.x())),Math.max(R,Math.min(H-R,point.y())));boolean valid=true;for(Ball b:balls)if(b!=drag&&!b.sunk&&b.p.sub(q).length()<2*R)valid=false;if(valid){drag.p=q;options.clear();}}status.setText("حرّك الكرة إلى المكان المطلوب");
            }else{Ball white=cue();if(white!=null){V d=point.sub(white.p);if(d.length()>R){angle=Math.atan2(d.y(),d.x());options.clear();}}status.setText("الأبيض: البيضاء • الأصفر: الهدف • الفيروزي: بعد التصادم");}
            invalidate();return true;}if(event.getAction()==MotionEvent.ACTION_UP||event.getAction()==MotionEvent.ACTION_CANCEL){drag=null;return true;}return true;}
    }
}
