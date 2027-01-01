package local.v200;
import java.util.*;
import local.v200.AutoSize.Box;
public class AutoSizeTest {
  static Random r=new Random(211);
  static void check(int n,int pilots,int bottom,int expected,int trial){
    Box[] tiles=new Box[n],lights=new Box[pilots];
    for(int i=0;i<n;i++){
      int type=trial==0?0:trial<3?trial:r.nextInt(3);
      tiles[i]=new Box(type==1?84:200,type==2?84:200);
    }
    for(int i=0;i<pilots;i++)lights[i]=new Box(i==2?180:112,108);
    int side=AutoSize.fit(tiles,lights,bottom);
    if(trial==0)System.out.println(n+" gauges + "+pilots+" lights, side "+side);
    if(side<88||trial==0&&side!=expected)throw new AssertionError("size "+side);
    List<Box> all=new ArrayList<>(Arrays.asList(tiles));all.addAll(Arrays.asList(lights));
    for(Box a:tiles)if(Math.abs(Math.max(a.w,a.h)*a.scale-side)>.01)throw new AssertionError("unequal");
    for(Box a:all){
      float w=a.w*a.scale,h=a.h*a.scale;
      if(!Float.isFinite(w+h+a.x+a.y)||a.x-w/2<5.99||a.y-h/2<51.99||a.x+w/2>1194.01||a.y+h/2>bottom+.01)
        throw new AssertionError("out of bounds");
      for(Box b:all)if(a!=b&&Math.abs(a.x-b.x)<(w+b.w*b.scale)/2+7.98&&Math.abs(a.y-b.y)<(h+b.h*b.scale)/2+7.98)
        throw new AssertionError("overlap");
    }
  }
  public static void main(String[] args){
    for(int trial=0;trial<1000;trial++){
      check(15,0,794,231,trial);check(8,0,794,291,trial);check(18,0,794,191,trial);
      check(10,2,794,242,trial);check(6,3,794,328,trial);check(7,0,794,291,trial);
    }
    System.out.println("Passed 6000 layouts");
  }
}
