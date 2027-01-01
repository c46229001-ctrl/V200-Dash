package local.v200;
public class DialRangeTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
   check(!DialRange.valid(2,1)&&!DialRange.valid(0,0)&&!DialRange.valid(Double.NaN,1));
   check(DialRange.parse("−3,7")==-3.7&&Double.isNaN(DialRange.parse("-")));
   check(DialRange.zero(-50,-20)==1&&DialRange.zero(5,10)==0&&DialRange.zero(-20,80)==.2);
   for(double[] r:new double[][]{{-30,70},{-4,-2},{3.5,4.2},{3.965,3.996},{0,0.005},{5,25},{-30.25,0.75}}){
    for(int div:new int[]{4,5,6,8,10}){
     double prev=Double.NEGATIVE_INFINITY;
     for(int i=0;i<=div;i++){
      double next=DialRange.parse(DialRange.tick(r[0],r[1],i,div));
      check(next>prev);if(i==0)check(next==r[0]);if(i==div)check(next==r[1]);prev=next;
     }
    }
   }
   System.out.println("Scale checks passed");
 }
}
