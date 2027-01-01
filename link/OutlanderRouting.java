package local.v200;
// Address table derived from OBDb/Mitsubishi-Outlander-PHEV, CC BY-SA 4.0.
// See outputs/Outlander-2018-PIDs for attribution and source snapshot.
public final class OutlanderRouting {
 public static int response(int header,byte[] request){
  if(header==0x7df)return -2;
  if(header>=0x7e0 && header<=0x7e7)return header+8;
  StringBuilder key=new StringBuilder();for(byte b:request)key.append(String.format(java.util.Locale.ROOT,"%02X",b&255));
  switch(Integer.toHexString(header).toUpperCase(java.util.Locale.ROOT)+":"+key){
   case "600:2123":return 0x500;
   case "600:2124":return 0x500;
   case "600:2125":return 0x500;
   case "600:2126":return 0x500;
   case "600:2127":return 0x500;
   case "600:210D":return 0x601;
   case "61E:2101":return 0x61F;
   case "62E:2101":return 0x62F;
   case "63E:2101":return 0x63F;
   case "64E:2101":return 0x64F;
   case "65E:2101":return 0x65F;
   case "66E:2101":return 0x66F;
   case "67E:2101":return 0x67F;
   case "688:2110":return 0x511;
   case "688:2111":return 0x511;
   case "688:2113":return 0x511;
   case "688:2122":return 0x511;
   case "688:2123":return 0x511;
   case "688:2132":return 0x511;
   case "688:2134":return 0x511;
   case "688:2170":return 0x511;
   case "688:2180":return 0x511;
   case "688:2181":return 0x511;
   case "688:2183":return 0x511;
   case "688:2115":return 0x689;
   case "688:2125":return 0x511;
   case "68E:2101":return 0x68F;
   case "69E:2101":return 0x69F;
   case "6A0:21A3":return 0x514;
   case "6A0:21AD":return 0x514;
   case "6A0:21AF":return 0x514;
   case "6A0:21BC":return 0x514;
   case "6AE:2101":return 0x6AF;
   case "6BE:2101":return 0x6BF;
   // Local MUT3 SE 2018 GG2W Data List mappings; see factory-pid-findings.txt.
   case "6CC:2110":return 0x6CD;
   case "6CC:2111":return 0x6CD;
   case "6CC:2113":return 0x6CD;
   case "718:2101":return 0x719;
   case "71A:2101":return 0x71B;
   case "724:2112":return 0x725;
   case "724:2110":return 0x725;
   case "73A:2101":return 0x73B;
   // Original PHEV protocol investigator: GCU 73C/73D, actual torque/RPM 2102.
   // See outputs/Outlander-power-dashboard/generator-support.txt for provenance.
   case "73C:2102":return 0x73D;
   case "743:220E00":return 0x763;
   case "743:220E01":return 0x763;
   case "743:220E03":return 0x763;
   case "743:22F40D":return 0x763;
   case "753:2101":return 0x754;
   case "753:2102":return 0x754;
   case "755:2101":return 0x756;
   case "755:2102":return 0x756;
   case "761:2101":return 0x762;
   case "761:2102":return 0x762;
   case "761:2114":return 0x762;
   case "761:2115":return 0x762;
   case "765:2101":return 0x766;
   case "765:2103":return 0x766;
   case "773:21A1":return 0x774;
   case "773:21A2":return 0x774;
   case "773:21A3":return 0x774;
   case "773:21A4":return 0x774;
   case "773:21A5":return 0x774;
   case "773:21A8":return 0x774;
   case "784:2101":return 0x785;
   case "796:2120":return 0x797;
   case "7B6:2101":return 0x7B7;
   case "7B6:2104":return 0x7B7;
   case "7B6:2105":return 0x7B7;
   case "7B6:2107":return 0x7B7;
   case "7B6:210A":return 0x7B7;
   case "7B6:210D":return 0x7B7;
   case "7B6:2113":return 0x7B7;
   case "7B6:2116":return 0x7B7;
   case "7B6:2130":return 0x7B7;
   case "7E0:2101":return 0x7E8;
   case "7E0:2102":return 0x7E8;
   case "7E0:2103":return 0x7E8;
   case "7E0:2104":return 0x7E8;
   case "7E0:2105":return 0x7E8;
   case "7E0:2107":return 0x7E8;
   case "7E0:2108":return 0x7E8;
   case "7E0:210A":return 0x7E8;
   case "7E0:210E":return 0x7E8;
   case "7E0:210F":return 0x7E8;
   case "7E0:2112":return 0x7E8;
   case "7E0:211A":return 0x7E8;
   case "7E0:211D":return 0x7E8;
   case "7E0:211E":return 0x7E8;
   case "7E0:214E":return 0x7E8;
   case "7E0:21A8":return 0x7E8;
   case "7E2:2103":return 0x7EA;
   case "7E2:2124":return 0x7EA;
   default:return -1;
  }
 }
}

