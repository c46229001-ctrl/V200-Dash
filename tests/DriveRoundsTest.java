package local.v200;
import java.util.*;
public class DriveRoundsTest {
    public static void main(String[] args){
        for(boolean brake:new boolean[]{false,true})for(boolean serial:new boolean[]{false,true}){
            List<int[]> all=new ArrayList<>();
            for(List<int[]> g:DriveRounds.create(brake,serial)){
                assert g.size()==(serial?1:3);
                assert DriveRounds.records(g)==(serial?0:all.size()==6?9:8);
                Set<Integer> ecu=new HashSet<>();
                for(int[] r:g){assert ecu.add(r[0]);all.add(r);}
            }
            assert all.size()==12;
            for(int i=0;i<4;i++){
                assert all.get(3*i)==Decode.routes[10+i%2];
                assert all.get(3*i+1)==Decode.routes[i%2==0?24:21];
                if(i==0)assert Arrays.equals(all.get(2),new int[]{0x7e0,0x010c});
                else assert all.get(3*i+2)==Decode.routes[i==2||!brake?22:GaugeCatalog.BRAKE];
            }
        }
        assert DriveRounds.records(Arrays.asList(Decode.routes[10],Decode.routes[24],Decode.routes[21]))==0;
        System.out.println("Drive polling order passed");
    }
}
