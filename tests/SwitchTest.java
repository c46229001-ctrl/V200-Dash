package local.v200;
public class SwitchTest {
 static int tests;
 static void check(boolean pass){if(!pass)throw new AssertionError(tests);tests++;}
 public static void main(String[] args){
  TransportChoice t=new TransportChoice();
  String a="/dev/bus/usb/001/007",b="/dev/bus/usb/001/008";
  check(t.choose("",false).isEmpty()&&!t.ask());
  check(t.choose(a,false).isEmpty()&&t.ask());
  check(t.choose(a,false).isEmpty()&&!t.ask());
  check(t.choose(a,true).equals(a));
  check(t.choose("",false).isEmpty());
  check(t.choose(a,true).equals(a));
  t.failed(a);
  check(t.choose(a,true).isEmpty());
  check(t.choose(b,true).equals(b));
  t.failed(a);
  check(t.choose(b,true).equals(b));
  check(t.choose("",false).isEmpty());
  check(t.choose(b,false).isEmpty()&&t.ask());
  check(t.choose(b,true).equals(b));
  System.out.println(tests+" automatic selection checks passed");
 }
}
