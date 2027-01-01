package local.v200;
public final class PagePaceTest {
    static int checks;
    static void check(long got,long expected){
        checks++;
        if(got!=expected)throw new AssertionError(got+" != "+expected);
    }
    static void clean(PagePace p,int page,int start,int end){
        for(int i=1;i<5;i++)check(p.finish(page,true,false,false),start);
        check(p.finish(page,true,false,false),end);
    }
    public static void main(String[] args){
        for(int page:new int[]{0,1,2,3,4,5,6,47,Integer.MAX_VALUE}){
            PagePace p=new PagePace();
            int base=55;
            check(p.interval(page,true),base);
            for(int t=base;t>0;t-=2)clean(p,page,t,Math.max(0,t-2));
            clean(p,page,0,0);
            check(p.finish(page,true,true,false),5);
            check(p.pause(page,true),5);
            check(PagePace.waitMillis(100,300,p.pause(page,true)),5);
            check(PagePace.waitMillis(320,300,p.pause(page,true)),20);
            check(p.finish(page,true,true,false),10);
            for(int i=10;i>0;i-=2){
                clean(p,page,i,i-2);
                check(p.pause(page,true),i-2);
            }
            clean(p,page,0,0);
            check(p.finish(page,true,true,false),5);
            for(int i=0;i<4;i++)check(p.finish(page,true,false,false),5);
            check(p.finish(page,true,true,false),10);
            clean(p,page,10,8);
            for(int i=0;i<4;i++)check(p.finish(page,true,false,false),8);
            check(p.finish(page,true,true,true),8);
            clean(p,page,8,6);
            check(p.finish(page,false,true,false),100);
            check(p.pause(page,false),0);
            for(int i=0;i<4;i++)check(p.finish(page,true,false,false),6);
            p.reconnected();
            clean(p,page,6,4);
            for(int i=0;i<60;i++)p.finish(page,true,true,false);
            check(p.interval(page,true),200);
            clean(p,page,200,198);
            check(new PagePace().interval(page,true),base);
        }
        PagePace p=new PagePace();
        for(int i=0;i<4;i++)check(p.finish(0,true,false,false),55);
        clean(p,1,55,53);
        check(p.finish(4,true,true,false),60);
        check(p.finish(0,true,false,false),53);
        check(p.finish(6,true,true,false),60);
        clean(p,Integer.MAX_VALUE,55,53);
        check(p.interval(6,true),60);
        check(p.pause(6,true),5);
        check(p.pause(Integer.MAX_VALUE,true),0);
        check(p.interval(0,true),53);
        System.out.println("PASS: "+checks+" pacing checks");
    }
}
