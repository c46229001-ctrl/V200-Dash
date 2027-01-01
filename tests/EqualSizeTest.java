package local.v200;
import java.util.*;
import local.v200.EqualSize.Box;
public class EqualSizeTest {
 static void check(Box[] boxes,float request,float expected,float bottom){
  float s=new EqualSize(boxes,bottom).fit(request);
  if(s<=0||s>request||(expected>0&&Math.abs(s-expected)>.01))throw new AssertionError("Size "+s);
  for(Box a:boxes){
   for(int k=0;k<2;k++){
    if(a.result[k]-a.half(k,s)<(k==0?6:52)-.01||a.result[k]+a.half(k,s)>(k==0?1194:bottom)+.01)throw new AssertionError("bounds");
    if(a.fixed&&a.result[k]!=a.center[k])throw new AssertionError("pilot");
   }
   for(Box b:boxes)if(a!=b){
    if(Math.abs(a.result[0]-b.result[0])<a.half(0,s)+b.half(0,s)+7.98&&Math.abs(a.result[1]-b.result[1])<a.half(1,s)+b.half(1,s)+7.98)throw new AssertionError("overlap");
   }
  }
  System.out.println(boxes.length+" items, requested "+request+", matched "+s);
 }
 static Box square(int x,int y,int d){return new Box(x,y,d,d,false);}
 public static void main(String[] args){
  ArrayList<Box> all=new ArrayList<>();
  for(int y:new int[]{233,605})for(int x:new int[]{111,370,830,1089})all.add(square(x,y,x==111||x==1089?169:302));
  Box[] tires=all.toArray(new Box[0]);
  check(tires,302,291,794);check(tires,169,169,794);check(tires,230,230,794);
  all.clear();
  for(int i=0;i<18;i++)all.add(square(140+230*(i%5+(i>=15?1:0)),144+183*(i/5),162));
  check(all.toArray(new Box[0]),300,179,794);
  all.clear();
  for(int x:new int[]{220,600,980}){all.add(square(x,204,294));all.add(square(x,636,294));}
  for(int x:new int[]{380,600,820})all.add(new Box(x,419,x==820?180:112,108,true));
  check(all.toArray(new Box[0]),294,294,794);
  all.clear();
  for(int x:new int[]{220,600,980})all.add(square(x,212,285));
  for(int x:new int[]{180,460,740,1020})all.add(square(x,525,225));
  check(all.toArray(new Box[0]),285,285,673);
  check(new Box[]{new Box(126,229,84,200,false),new Box(328,229,200,84,false),square(640,220,202)},240,240,794);
 }
}
