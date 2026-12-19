package com.poolvision.trainer;
import java.util.*;
/** Independent pool-practice geometry. No dependencies on third-party games. */
public final class Engine {
    public static final double W=960,H=480,R=12,POCKET=21,EPS=1e-5;
    public record V(double x,double y) {
        V add(V b){return new V(x+b.x,y+b.y);}
        V sub(V b){return new V(x-b.x,y-b.y);}
        V scale(double s){return new V(x*s,y*s);}
        double dot(V b){return x*b.x+y*b.y;}
        double length(){return Math.hypot(x,y);}
        V unit(){double n=length();return n<EPS?new V(0,0):scale(1/n);}
    }
    public static final V[] POCKETS={new V(0,0),new V(W/2,0),new V(W,0),new V(0,H),new V(W/2,H),new V(W,H)};
    public static final class Ball {
        final int id,color; V p,v=new V(0,0); boolean sunk;
        public Ball(int id,V p,int color){this.id=id;this.p=p;this.color=color;}
    }
    public record Ray(List<V> points,Ball hit,int pocket,V direction){}
    public record Prediction(Ray cue,Ray target,Ray after){}
    public record Shot(Ball target,V ghost,int pocket,V bank,double score){}
    public static double circle(V p,V d,V center,double radius){
        V q=p.sub(center); double b=q.dot(d),h=b*b-q.dot(q)+radius*radius;
        if(h<0)return Double.POSITIVE_INFINITY;
        double t=-b-Math.sqrt(h);return t>EPS?t:Double.POSITIVE_INFINITY;
    }
    public static Ray ray(V p,V d,List<Ball> balls,Set<Integer> exclude,int bounces){
        d=d.unit();List<V> path=new ArrayList<>();path.add(p);if(d.length()<EPS)return new Ray(path,null,-1,d);
        for(int i=0;i<=bounces;i++){
            double tx=d.x>EPS?(W-R-p.x)/d.x:d.x<-EPS?(R-p.x)/d.x:Double.POSITIVE_INFINITY;
            double ty=d.y>EPS?(H-R-p.y)/d.y:d.y<-EPS?(R-p.y)/d.y:Double.POSITIVE_INFINITY;
            double t=Math.min(tx,ty);Ball hit=null;int pocket=-1;
            for(Ball b:balls)if(!b.sunk&&!exclude.contains(b.id)){
                double q=circle(p,d,b.p,2*R);if(q<t){t=q;hit=b;}
            }
            for(int j=0;j<POCKETS.length;j++){double q=circle(p,d,POCKETS[j],POCKET);if(q<t){t=q;pocket=j;hit=null;}}
            if(!Double.isFinite(t)||t<-EPS)break;
            V end=p.add(d.scale(Math.max(0,t)));path.add(end);
            if(hit!=null||pocket>=0)return new Ray(path,hit,pocket,d);
            if(i==bounces)break;
            d=new V(Math.abs(tx-t)<EPS?-d.x:d.x,Math.abs(ty-t)<EPS?-d.y:d.y);p=end.add(d.scale(.001));
        }return new Ray(path,null,-1,d);
    }
    public static Prediction predict(List<Ball> balls,double angle,int bounces){
        Ball cue=balls.stream().filter(b->b.id==0&&!b.sunk).findFirst().orElse(null);if(cue==null)return null;
        Ray main=ray(cue.p,new V(Math.cos(angle),Math.sin(angle)),balls,Set.of(0),bounces);
        if(main.hit==null)return new Prediction(main,null,null);
        Ball hit=main.hit;V impact=main.points.get(main.points.size()-1),n=hit.p.sub(impact).unit(),v=main.direction;
        Ray target=ray(hit.p,n,balls,Set.of(0,hit.id),bounces);
        V tangent=v.sub(n.scale(v.dot(n)));
        Ray after=tangent.length()>.06?ray(impact,tangent,balls,Set.of(0,hit.id),bounces):null;
        return new Prediction(main,target,after);
    }
    static double distance(V p,V a,V b){V d=b.sub(a);double den=d.dot(d);double t=den<EPS?0:Math.max(0,Math.min(1,p.sub(a).dot(d)/den));return p.sub(a.add(d.scale(t))).length();}
    static boolean clear(List<Ball> balls,V a,V b,int one,int two){for(Ball x:balls)if(!x.sunk&&x.id!=one&&x.id!=two&&distance(x.p,a,b)<2*R+.2)return false;return true;}
    static boolean inside(V p){return p.x>=R&&p.x<=W-R&&p.y>=R&&p.y<=H-R;}
    static V bank(V target,V pocket,int rail){
        boolean horizontal=rail<2;double edge=rail==0?R:rail==1?H-R:rail==2?R:W-R;
        double pa=horizontal?pocket.y:pocket.x,ta=horizontal?target.y:target.x;if((rail==0||rail==2)?pa<=edge:pa>=edge)return null;
        double mirror=2*edge-pa,t=(edge-ta)/(mirror-ta);if(!Double.isFinite(t)||t<=0||t>=1)return null;
        V out=horizontal?new V(target.x+t*(pocket.x-target.x),edge):new V(edge,target.y+t*(pocket.y-target.y));
        if(horizontal&&(out.x<2*R||out.x>W-2*R||Math.abs(out.x-W/2)<2*R)||!horizontal&&(out.y<2*R||out.y>H-2*R))return null;return out;
    }
    public static List<Shot> shots(List<Ball> balls){
        ArrayList<Shot> result=new ArrayList<>();Ball cue=balls.stream().filter(b->b.id==0&&!b.sunk).findFirst().orElse(null);if(cue==null)return result;
        for(Ball target:balls)if(target.id!=0&&!target.sunk)for(int i=0;i<POCKETS.length;i++)for(int rail=-1;rail<4;rail++){
            V pocket=POCKETS[i],bounce=rail<0?null:bank(target.p,pocket,rail);if(rail>=0&&bounce==null)continue;
            V next=bounce==null?pocket:bounce,dir=next.sub(target.p).unit(),ghost=target.p.sub(dir.scale(2*R));
            V approach=ghost.sub(cue.p);double cut=approach.unit().dot(dir);if(!inside(ghost)||approach.length()<R||cut<.33)continue;
            if(!clear(balls,cue.p,ghost,0,target.id)||!clear(balls,target.p,next,0,target.id)||bounce!=null&&!clear(balls,bounce,pocket,0,target.id))continue;
            double score=100*cut-.035*approach.length()-.04*(next.sub(target.p).length()+(bounce==null?0:pocket.sub(bounce).length()))-(bounce==null?0:34);
            result.add(new Shot(target,ghost,i,bounce,score));
        }result.sort(Comparator.comparingDouble(Shot::score).reversed());return result;
    }
    public static void step(List<Ball> balls,double dt){
        for(Ball b:balls)if(!b.sunk){
            b.p=b.p.add(b.v.scale(dt));
            for(V pocket:POCKETS)if(b.p.sub(pocket).length()<POCKET){b.sunk=true;b.v=new V(0,0);break;}
            if(b.sunk)continue;
            double x=b.p.x,y=b.p.y,vx=b.v.x,vy=b.v.y;
            if(x<R||x>W-R){x=Math.max(R,Math.min(W-R,x));vx=-vx*.87;}
            if(y<R||y>H-R){y=Math.max(R,Math.min(H-R,y));vy=-vy*.87;}
            b.p=new V(x,y);b.v=new V(vx,vy).scale(Math.exp(-.52*dt));if(b.v.length()<4)b.v=new V(0,0);
        }
        for(int i=0;i<balls.size();i++)for(int j=i+1;j<balls.size();j++){
            Ball a=balls.get(i),b=balls.get(j);if(a.sunk||b.sunk)continue;
            V d=b.p.sub(a.p);double len=d.length();if(len>=2*R||len<EPS)continue;V n=d.scale(1/len);
            V sep=n.scale((2*R-len)/2+.01);a.p=a.p.sub(sep);b.p=b.p.add(sep);
            double approach=a.v.sub(b.v).dot(n);if(approach>0){V impulse=n.scale(.96*approach);a.v=a.v.sub(impulse);b.v=b.v.add(impulse);}
        }
    }
}
