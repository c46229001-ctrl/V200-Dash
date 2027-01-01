package local.v200;

import java.util.*;

final class DriveRounds {
    // One request per ECU in each group. RPM also drives both engine lamps.
    static List<List<int[]>> create(boolean brake, boolean serial){
        List<List<int[]>> rounds=new ArrayList<>();
        int[][] r=Decode.routes;
        int[] rpm={0x7e0,0x010c};
        int[] lamp=r[brake?GaugeCatalog.BRAKE:22];
        add(rounds,serial,r[10],r[24],rpm);
        add(rounds,serial,r[11],r[21],lamp);
        add(rounds,serial,r[10],r[24],r[22]);
        add(rounds,serial,r[11],r[21],lamp);
        return rounds;
    }
    // V200 returns two records for a short reply and three for a multi-frame
    // reply. Only use these batch sizes with known Drive query combinations.
    static int records(List<int[]> rows){
        if(rows.size()!=3)return 0;
        int[] motor=rows.get(0),gauge=rows.get(1),lamp=rows.get(2);
        int[][] r=Decode.routes;
        if(Arrays.equals(motor,r[10])&&Arrays.equals(gauge,r[24])){
            if(lamp[0]==0x7e0&&lamp[1]==0x010c)return 8;
            if(Arrays.equals(lamp,r[22]))return 9;
        }
        if(Arrays.equals(motor,r[11])&&Arrays.equals(gauge,r[21])
                &&(Arrays.equals(lamp,r[GaugeCatalog.BRAKE])||Arrays.equals(lamp,r[22])))
            return 8;
        return 0;
    }
    private static void add(List<List<int[]>> rounds,boolean serial,int[]... rows){
        if(serial)for(int[] row:rows)rounds.add(Collections.singletonList(row));
        else rounds.add(Arrays.asList(rows));
    }
}
