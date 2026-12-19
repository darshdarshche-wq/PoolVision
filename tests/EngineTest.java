package com.poolvision.trainer;
import java.util.*;
import static com.poolvision.trainer.Engine.*;
public class EngineTest{
 public static void main(String[] args){
  List<Ball> b=new ArrayList<>();Ball cue=new Ball(0,new V(200,240),0),target=new Ball(1,new V(400,240),0);b.add(cue);b.add(target);
  Prediction f=predict(b,0,3);if(f.cue().hit()!=target||Math.abs(f.cue().points().get(1).x()-376)>1e-8)throw new AssertionError("collision");
  Ray r=ray(new V(200,240),new V(1,0),List.of(),Set.of(),2);if(r.points().size()!=4||r.points().get(1).x()!=948||Math.abs(r.points().get(2).x()-12)>1e-8)throw new AssertionError("reflection");
  r=ray(new V(480,100),new V(0,-1),List.of(),Set.of(),0);if(r.pocket()!=1)throw new AssertionError("pocket");
  cue.v=new V(200,0);target.p=new V(225,240);for(int i=0;i<15;i++)step(b,.01);if(target.v.length()<100||cue.v.length()>20)throw new AssertionError("impulse");
  b.clear();b.add(new Ball(0,new V(250,240),0));b.add(new Ball(1,new V(450,240),0));if(shots(b).isEmpty())throw new AssertionError("solver");
  System.out.println("PASS: ray collision; rail reflection; pocket; moving collision; shot solver");
 }
}
