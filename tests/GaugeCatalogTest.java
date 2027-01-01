package local.v200;
import java.util.*;
public class GaugeCatalogTest {
    public static void main(String[] args){
        Set<Integer> all=new HashSet<>();
        for(int id=0;id<GaugeCatalog.COUNT;id++){
            double expected=(id==16||id==24)?-12.5:12.5;
            if(GaugeCatalog.displayValue(id,12.5)!=expected||
               GaugeCatalog.displayValue(id,-12.5)!=-expected||
               Double.compare(GaugeCatalog.displayValue(id,0),0)!=0||
               !Double.isNaN(GaugeCatalog.displayValue(id,Double.NaN)))
                throw new AssertionError("Display sign for "+id);
        }
        for(int index=0;index<GaugeCatalog.PAGES.length;index++){
            int p=GaugeCatalog.pageId(index);
            Set<Integer> page=new HashSet<>();
            for(int id:GaugeCatalog.library(p)){
                if(!page.add(id)||GaugeCatalog.title(id)==null)throw new AssertionError(id);
                all.add(id);
            }
            for(int id=0;id<GaugeCatalog.COUNT;id++)if(GaugeCatalog.find(p,id).id!=id)throw new AssertionError(id);
        }
        if(all.size()!=GaugeCatalog.COUNT)throw new AssertionError(all);
        for(int p:new int[]{6,7,10000}){
            if(GaugeCatalog.defaults(p).length!=0)throw new AssertionError(p);
            for(int id:all)if(GaugeCatalog.find(p,id).id!=id)throw new AssertionError(id);
        }
        assert Arrays.stream(GaugeCatalog.defaults(5)).anyMatch(i->i==GaugeCatalog.EV_TIME);
        assert Arrays.stream(GaugeCatalog.defaults(2)).noneMatch(i->i==GaugeCatalog.EV_TIME);
        assert Arrays.stream(GaugeCatalog.defaults(2)).anyMatch(i->i==3);
        System.out.println("All 88 gauges available on each page");
    }
}
