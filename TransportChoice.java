package local.v200;

/** Single-worker choice. An empty path selects Bluetooth. */
final class TransportChoice {
    private String seen="";
    private boolean failed,asked;
    String choose(String path,boolean granted){
        if(!path.equals(seen)){seen=path;failed=false;asked=false;}
        return granted&&!failed?path:"";
    }
    boolean ask(){
        if(seen.isEmpty()||asked||failed)return false;
        asked=true;return true;
    }
    void failed(String path){
        if(!path.isEmpty()&&path.equals(seen))failed=true;
    }
}
