package local.v200;

import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Landscape design units match Dash's 1200 x 800 drawing surface. */
final class LayoutEditor {
    private final Dash owner;
    private final SharedPreferences prefs;
    private final LinkedHashMap<Integer,Tile> items=new LinkedHashMap<>();
    private final ArrayDeque<String> history=new ArrayDeque<>();
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int page=-1, action;
    private boolean editing, changed;
    private boolean snapping=true;
    private final LayoutSnap snap=new LayoutSnap();
    private float guideX=Float.NaN,guideY=Float.NaN;
    private final DashPathEffect dashed=new DashPathEffect(new float[]{9,5},0);
    private Tile selected;
    private final LinkedHashSet<Integer> checked=new LinkedHashSet<>();
    private volatile int[] visible;
    int[] visibleIds(){return visible;}
    private void loadIds(){visible=savedIds(owner.getContext(),page);}
    static int[] savedIds(Context context,int page){
        SharedPreferences prefs=context.getSharedPreferences("dashboard_layouts",Context.MODE_PRIVATE);
        String saved=prefs.getString("ids"+page,null);
        // Add the indicator once to existing Drive layouts. Later deletions persist.
        if(page==4&&!prefs.getBoolean("driveBrakeAdded",false)){
            SharedPreferences.Editor e=prefs.edit().putBoolean("driveBrakeAdded",true);
            if(saved!=null&&!saved.isEmpty()){
                if(!Arrays.asList(saved.split(",")).contains(String.valueOf(GaugeCatalog.BRAKE)))
                    saved+=","+GaugeCatalog.BRAKE;
                e.putString("ids4",saved);
            }
            // In the stacked lamp layout use the empty space just above RUN.
            if(prefs.getFloat("p4.43x",0)>740&&prefs.getFloat("p4.43y",0)>420){
                String k="p4."+GaugeCatalog.BRAKE;
                e.putFloat(k+"x",prefs.getFloat("p4.43x",790))
                 .putFloat(k+"y",prefs.getFloat("p4.43y",478)-120);
            }
            e.apply();
        }
        // Align the saved Drive column once, leaving subsequent manual edits intact.
        if(page==4&&!prefs.getBoolean("driveLights230",false)){
            SharedPreferences.Editor e=prefs.edit().putBoolean("driveLights230",true);
            if(prefs.getFloat("p4.43x",0)>740&&prefs.getFloat("p4.43y",0)>420){
                int row=0;
                for(int id:new int[]{GaugeCatalog.BRAKE,43,42,22}){
                    String k="p4."+id;
                    e.putFloat(k+"x",788f).putFloat(k+"y",358f+120f*row++).putFloat(k+"s",1f);
                }
            }
            e.apply();
        }
        if(page==GaugeCatalog.ENGINE&&!prefs.getBoolean("enginePedal",false)){
            List<String> ids=Arrays.asList((saved==null?"":saved).split(","));
            int index=ids.indexOf("82");
            SharedPreferences.Editor e=prefs.edit().putBoolean("enginePedal",true);
            if(index>=0&&!ids.contains("84")){
                ids.set(index,"84");
                saved=android.text.TextUtils.join(",",ids);
                e.putString("ids"+page,saved);
                String old="p"+page+".82",dest="p"+page+".84";
                for(String suffix:new String[]{"x","y","s"})if(prefs.contains(old+suffix))
                    e.putFloat(dest+suffix,prefs.getFloat(old+suffix,0));
                if(prefs.contains(old+"style"))e.putInt(dest+"style",prefs.getInt(old+"style",16));
            }
            e.apply();
        }
        if(page==5&&!prefs.getBoolean("fuelPressureAdded",false)){
            SharedPreferences.Editor e=prefs.edit().putBoolean("fuelPressureAdded",true);
            if(saved!=null&&!saved.isEmpty()&&!Arrays.asList(saved.split(",")).contains("85")){
                saved+=","+GaugeCatalog.FUEL_PRESSURE;
                e.putString("ids5",saved);
                if(prefs.getFloat("p5.66y",525)<330){
                    String key="p5."+GaugeCatalog.FUEL_PRESSURE;
                    e.putFloat(key+"x",764).putFloat(key+"y",194).putFloat(key+"s",280f/148);
                }
            }
            e.apply();
        }
        if(page==5&&!prefs.getBoolean("fuelTimeAdded",false)){
            SharedPreferences.Editor e=prefs.edit().putBoolean("fuelTimeAdded",true);
            if(saved!=null&&!saved.isEmpty()&&!Arrays.asList(saved.split(",")).contains("86")){
                boolean pressure=Arrays.asList(saved.split(",")).contains("85");
                saved+=","+GaugeCatalog.FUEL_TIME;
                e.putString("ids5",saved);
                if(prefs.getFloat("p5.66y",525)<330){
                    String key="p5."+GaugeCatalog.FUEL_TIME;
                    e.putFloat(key+"x",pressure?1050:764).putFloat(key+"y",194).putFloat(key+"s",280f/148);
                }
            }
            e.apply();
        }
        if(page==2&&prefs.getBoolean("evTimeAdded",false)){
            SharedPreferences.Editor e=prefs.edit().remove("evTimeAdded");
            if(saved!=null){
                List<String> ids=Arrays.asList(saved.split(","));
                if(ids.contains("87")&&!ids.contains("3")){
                    ids.set(ids.indexOf("87"),"3");
                    saved=String.join(",",ids);
                    e.putString("ids2",saved);
                }
            }
            e.apply();
        }
        if(page==5&&!prefs.getBoolean("evTimeOnFuel",false)){
            SharedPreferences.Editor e=prefs.edit().putBoolean("evTimeOnFuel",true);
            if(saved!=null&&!saved.isEmpty()&&!Arrays.asList(saved.split(",")).contains("87")){
                saved+=","+GaugeCatalog.EV_TIME;
                e.putString("ids5",saved);
                if(prefs.getFloat("p5.86y",716)<330){
                    e.putFloat("p5.87x",1055).putFloat("p5.87y",prefs.getFloat("p5.86y",194))
                        .putFloat("p5.87s",prefs.getFloat("p5.86s",280f/148));
                }
            }
            e.apply();
        }
        if(saved==null)return GaugeCatalog.defaults(page);
        LinkedHashSet<Integer> ids=new LinkedHashSet<>();
        if(!saved.isEmpty())for(String part:saved.split(",")){
            int id=Integer.parseInt(part);
            if(GaugeCatalog.title(id)!=null)ids.add(id);
        }
        return array(ids);
    }
    private static int[] array(Collection<Integer> ids){
        int[] out=new int[ids.size()];int i=0;
        for(int id:ids)out[i++]=id;
        return out;
    }
    private void clearSelection(){checked.clear();selected=null;}
    private boolean included(Tile t){return checked.isEmpty()?t==selected:checked.contains(t.id);}
    private void toggle(Tile t){
        if(checked.add(t.id))selected=t;
        else{
            checked.remove(t.id);selected=null;
            for(int id:checked)selected=items.get(id);
        }
    }
    private void removeTiles(Collection<Integer> ids){
        if(!editing||ids.isEmpty())return;
        String old=snapshot();
        for(int id:ids)items.remove(id);
        visible=array(items.keySet());clearSelection();push(old);
        guideX=guideY=Float.NaN;
        owner.invalidate();
    }
    private void deleteGauges(){
        if(!checked.isEmpty()){removeTiles(checked);return;}
        if(selected!=null){removeTiles(Collections.singleton(selected.id));return;}
        if(items.isEmpty())return;
        int[] ids=visible;
        String[] names=new String[ids.length];
        for(int i=0;i<ids.length;i++)names[i]=GaugeCatalog.title(ids[i]);
        Set<Integer> choices=new HashSet<>();
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(owner.getContext())
            .setTitle("Remove gauges from this page")
            .setMultiChoiceItems(names,null,(d,i,on)->{
                if(on)choices.add(ids[i]);else choices.remove(ids[i]);
                ((android.app.AlertDialog)d).getButton(-1).setEnabled(!choices.isEmpty());
            })
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Delete",(d,w)->{if(visible==ids)removeTiles(choices);}).show();
        dialog.getButton(-1).setEnabled(false);
    }
    private void confirmReset(){
        new android.app.AlertDialog.Builder(owner.getContext())
            .setTitle(!GaugeCatalog.builtIn(page)?"Clear this page?":"Restore the original gauges and layout?")
            .setNegativeButton("Cancel",null).setPositiveButton("Reset",(d,w)->{
                String old=snapshot();
                visible=GaugeCatalog.defaults(page);
                items.clear();owner.prepareTiles();
                for(Tile a:items.values()){
                    a.reset();
                    if(page==GaugeCatalog.ENGINE)shape(a,Math.max(a.w,a.h),GaugeCatalog.initialStyle(page,a.id));
                }
                push(old);clearSelection();owner.invalidate();
            }).show();
    }
    private void add(int[] ids){
        if(!editing||ids.length==0)return;
        String old=snapshot();
        LinkedHashSet<Integer> union=new LinkedHashSet<>(items.keySet());
        for(int id:ids)union.add(id);
        visible=array(union);owner.prepareTiles();
        clearSelection();
        ArrayList<Tile> placed=new ArrayList<>();
        for(int id:ids)toggle(items.get(id));
        for(Tile t:items.values())if(!included(t))placed.add(t);
        for(int id:ids){
            Tile t=items.get(id);
            if(!findSpace(t,placed)){
                fitAll();
                Toast.makeText(owner.getContext(),"Page fitted to make room. Undo restores the previous layout.",Toast.LENGTH_SHORT).show();
                break;
            }
            placed.add(t);
        }
        push(old);owner.invalidate();
    }
    private boolean findSpace(Tile t,List<Tile> placed){
        // A free rectangle can slide up and left until it meets a tile or the page edge.
        TreeSet<Float> xs=new TreeSet<>(),ys=new TreeSet<>();
        xs.add(6f);ys.add(52f);
        for(Tile other:placed){xs.add(other.right()+6);ys.add(other.bottom()+6);}
        for(int side=200;side>=88;side-=16){
            float z=side/Math.max(t.w,t.h),w=t.w*z,h=t.h*z;
            for(float y:ys)for(float x:xs){
                if(x+w>1194||y+h>floorY())continue;
                boolean free=true;
                for(Tile a:placed)if(x<a.right()+6&&y<a.bottom()+6&&x+w+6>a.left()&&y+h+6>a.top()){
                    free=false;break;
                }
                if(free){t.x=x+w/2;t.y=y+h/2;t.scale=z;return true;}
            }
        }
        return false;
    }
    private String before;
    private float x0,y0,cx,cy,scale0,span,anchorX,anchorY;
    private static final int BLUE=0xff63ceff,WHITE=0xfff4f9ff;
    private static final int MOVE=1, CORNER=2, PINCH=3, BAR=4, END=5;
    static final class Tile {
        final int id;
        final float ox,oy;
        float w,h;
        int style;
        boolean pilot;
        String gaugeName,unit="hours";int dec;double min,max,defaultMin,defaultMax;boolean configured,custom;String limits;
        float x,y,scale,startScale,startX,startY;
        Tile(int id,float x,float y,float w,float h){
            this.id=id;ox=x;oy=y;this.w=w;this.h=h;reset();
        }
        void reset(){x=ox;y=oy;scale=1;}
        float left(){return x-w*scale/2;}
        float right(){return x+w*scale/2;}
        float top(){return y-h*scale/2;}
        float bottom(){return y+h*scale/2;}
        boolean contains(float px,float py){return px>=left()&&px<=right()&&py>=top()&&py<=bottom();}
        boolean grip(float px,float py){return Math.hypot(px-(right()-10),py-(bottom()-10))<=32;}
    }
    LayoutEditor(Dash owner){
        this.owner=owner;
        prefs=owner.getContext().getSharedPreferences("dashboard_layouts",Context.MODE_PRIVATE);
        pen.setTextAlign(Paint.Align.CENTER);
        pen.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
    }
    boolean active(){return editing;}
    void setPage(int p){
        if(page==p)return;
        page=p;loadIds();items.clear();history.clear();clearSelection();action=0;
    }
    private String key(int id){return "p"+page+"."+id;}
    private Tile tile(int id,float x,float y,float w,float h){
        Tile a=items.get(id);
        if(a==null){
            a=new Tile(id,x,y,w,h);
            String k=key(id);
            a.x=prefs.getFloat(k+"x",x);a.y=prefs.getFloat(k+"y",y);a.scale=prefs.getFloat(k+"s",1);
            items.put(id,a);
        }
        return a;
    }
    Tile panel(int id,float x,float y,float size){return tile(id,x,y,size,size);}
    private static final String[] STYLES={"Original","Classic ivory","Black dial","Ivory + red LED",
        "Black + red LED","Vertical edgewise","Horizontal edgewise","20/20 panel","Conventional panel","Load panel","Synchroscope","Square counter","Round counter","Type 240 Big Look","Circular LED","Vertical LED","Horizontal LED","Single digital","Concentric LED","Dual vertical","Dual horizontal","Current + high","Current + high + low","Gate position","LCD monitor"};
    private void shape(Tile a,float size,int style){
        a.style=style;
        a.w=style==5||style==15?size*.42f:size;
        a.h=style==6||style==16?size*.42f:size;
    }
    Tile gauge(int id,float x,float y,float size,String title){
        Tile a=panel(id,x,y,size);
        if(a.gaugeName==null){
            int style=prefs.getInt(key(id)+"style",GaugeCatalog.initialStyle(page,id));
            shape(a,size,GaugeStyles.accepts(id,style)?style:0);
            a.gaugeName=title;
        }
        return a;
    }
    Tile gaugeAt(float x,float y){
        return hit(x,y);
    }
    // Dashboard selection is independent of drag/resize and the layout undo stack.
    private boolean selecting,trackingTap;
    boolean selecting(){return selecting;}
    void startSelection(Tile t){
        clearSelection();toggle(t);
        selecting=true;trackingTap=false;
        guideX=guideY=Float.NaN;
        owner.invalidate();
    }
    void finishSelection(){
        if(!selecting)return;
        selecting=false;trackingTap=false;clearSelection();owner.invalidate();
    }
    private boolean fuelSelected(){return checked.size()==1&&checked.contains(66);}
    private boolean numericSelection(){
        if(checked.isEmpty())return false;
        for(int id:checked)if(!items.get(id).configured)return false;
        return true;
    }
    private boolean sameUnit(){
        if(!numericSelection())return false;
        for(int id:checked)if(!items.get(id).unit.equals(selected.unit))return false;
        return true;
    }
    boolean selectionTouch(MotionEvent event){
        float px=x(event,0),py=y(event,0);
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                trackingTap=true;x0=px;y0=py;break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                trackingTap=false;break;
            case MotionEvent.ACTION_MOVE:
                if(Math.hypot(px-x0,py-y0)>24)trackingTap=false;
                break;
            case MotionEvent.ACTION_UP:
                // Ignore the release of the long press that opened this mode.
                if(!trackingTap)return true;
                trackingTap=false;
                if(Math.hypot(px-x0,py-y0)>24)return true;
                if(y0<=52){
                    if(x0>=1050)finishSelection();
                    else if(x0>=885)confirmGaugeRemoval();
                    else if(x0>=650){
                        if(fuelSelected())confirmFuelReset();
                        else clearSelection();
                    }else if(x0>=415){
                        if(sameUnit())editRange(selected);
                        else hint("Select numeric gauges with the same unit to change their range.");
                    }else if(x0>=230){
                        if(numericSelection())pickStyle(selected);
                        else hint("Select numeric gauges to change their style.");
                    }
                }else{
                    Tile hit=null,box=null;
                    for(Tile tile:items.values())if(tile.contains(x0,y0)){
                        hit=tile;
                        if(x0-tile.left()<46&&y0-tile.top()<46)box=tile;
                    }
                    if(box!=null||hit!=null)toggle(box!=null?box:hit);
                }
                owner.invalidate();break;
        }
        return true;
    }
    private void hint(String message){
        Toast.makeText(owner.getContext(),message,Toast.LENGTH_SHORT).show();
    }
    private void confirmFuelReset(){
        new android.app.AlertDialog.Builder(owner.getContext())
            .setTitle("Reset Fuel Used?")
            .setMessage("This sets trip fuel to zero on every page. Lifetime fuel, engine hours and tank level stay unchanged.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Reset",(d,w)->{
                if(selecting&&fuelSelected()&&owner.onResetFuel!=null){
                    owner.onResetFuel.run();finishSelection();
                }
            }).show();
    }
    private void confirmGaugeRemoval(){
        if(!selecting||selected==null)return;
        int[] ids=array(checked);
        String title=ids.length==1?GaugeCatalog.title(ids[0]):ids.length+" selected gauges";
        android.app.AlertDialog confirm=new android.app.AlertDialog.Builder(owner.getContext())
            .setTitle("Delete "+title+"?")
            .setMessage("Remove from this page only? You can add gauges back from Edit layout.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Delete",(d,w)->{
                if(!selecting||page!=owner.page||!Arrays.equals(ids,array(checked)))return;
                for(int id:ids)items.remove(id);
                visible=array(items.keySet());
                prefs.edit().putString("ids"+page,android.text.TextUtils.join(",",items.keySet())).apply();
                finishSelection();
            }).show();
        confirm.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setTextColor(0xffff9988);
    }
    void configure(Tile t,String unit,int decimals,int low,int high){
        if(t.configured)return;
        t.configured=true;t.unit=unit;t.dec=decimals;
        t.defaultMin=low;t.defaultMax=high;
        String k=key(t.id);
        double min=DialRange.parse(prefs.getString(k+"min",""));
        double max=DialRange.parse(prefs.getString(k+"max",""));
        // A saved kW scale cannot be used for converter output current.
        if(t.id==19&&!prefs.getBoolean(k+"amps",false)){
            prefs.edit().remove(k+"min").remove(k+"max").putBoolean(k+"amps",true).apply();
            min=max=Double.NaN;
        }
        if(page==3&&t.id>=35&&t.id<=37&&min==40&&max==80&&!prefs.getBoolean(k+"wideTemp",false)){
            min=0;max=100;
            prefs.edit().putString(k+"min","0").putString(k+"max","100").putBoolean(k+"wideTemp",true).apply();
        }
        setRange(t,min,max);
    }
    private void setRange(Tile t,double low,double high){
        t.custom=DialRange.valid(low,high);
        t.min=t.custom?low:t.defaultMin;
        t.max=t.custom?high:t.defaultMax;
        t.limits=t.custom?DialRange.format(t.min)+" to "+DialRange.format(t.max):null;
    }
    // A missing endpoint keeps that gauge's own limit. Validate the entire group first.
    private String saveRanges(Set<Tile> targets,Double low,Double high,boolean reset){
        if(editing||owner.page!=page||targets.isEmpty())return "Select at least one gauge.";
        for(Tile t:targets){
            if(items.get(t.id)!=t)return "Reopen the scale settings for this page.";
            if(!reset&&!DialRange.valid(low==null?t.min:low,high==null?t.max:high))
                return GaugeCatalog.title(t.id)+" needs a maximum above its minimum.";
        }
        SharedPreferences.Editor changes=prefs.edit();
        for(Tile t:targets){
            if(reset)setRange(t,Double.NaN,Double.NaN);
            else setRange(t,low==null?t.min:low,high==null?t.max:high);
            String k=key(t.id);
            if(t.custom)changes.putString(k+"min",DialRange.format(t.min)).putString(k+"max",DialRange.format(t.max));
            else changes.remove(k+"min").remove(k+"max");
        }
        changes.apply();finishSelection();owner.invalidate();
        return null;
    }
    private EditText rangeField(LinearLayout fields,String title){
        Context context=owner.getContext();
        LinearLayout column=new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(12,0,12,0);
        TextView label=new TextView(context);
        label.setText(title);label.setTextSize(17);
        column.addView(label);
        EditText input=new EditText(context);
        input.setContentDescription(title);
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|
            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setTextSize(22);input.setHintTextColor(0xffb0bec9);input.setSelectAllOnFocus(true);
        column.addView(input,new LinearLayout.LayoutParams(-1,-2));
        fields.addView(column,new LinearLayout.LayoutParams(0,-2,1));
        return input;
    }
    private String keepHint(Set<Tile> targets,boolean maximum){
        Double value=null;
        for(Tile tile:targets){
            double n=maximum?tile.max:tile.min;
            if(value!=null&&value!=n)return "Keep each";
            value=n;
        }
        return value==null?"Unchanged":"Keep "+DialRange.format(value);
    }
    private void editRange(Tile t){
        Context context=owner.getContext();
        Set<Tile> targets=new LinkedHashSet<>();
        for(int id:checked)targets.add(items.get(id));
        LinearLayout body=new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);body.setPadding(24,10,24,0);
        LinearLayout fields=new LinearLayout(context);
        body.addView(fields);
        EditText min=rangeField(fields,"Minimum");
        EditText max=rangeField(fields,"Maximum");
        TextView note=new TextView(context);
        note.setPadding(12,6,12,10);note.setTextSize(15);
        note.setText("Leave a field blank to keep each gauge’s current limit.");
        body.addView(note);
        TextView heading=new TextView(context);
        heading.setTextSize(16);heading.setTextColor(0xff79d7ff);heading.setPadding(12,6,12,6);
        body.addView(heading);
        LinearLayout list=new LinearLayout(context);list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);
        ScrollView scroll=new ScrollView(context);scroll.addView(body);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(context)
            .setTitle("Scale range ("+t.unit+")")
            .setView(scroll).setPositiveButton("Save",null)
            .setNegativeButton(android.R.string.cancel,null)
            .setNeutralButton("Reset range",null).create();
        dialog.show();
        Window window=dialog.getWindow();
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        window.setLayout((int)(owner.getWidth()*.77f),WindowManager.LayoutParams.WRAP_CONTENT);
        Button save=dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
        Button reset=dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL);
        Runnable refresh=()->{
            min.setHint(keepHint(targets,false));max.setHint(keepHint(targets,true));
            heading.setText("Gauges on this page in "+t.unit+"   ·   "+targets.size()+" selected");
            save.setEnabled(!targets.isEmpty());reset.setEnabled(!targets.isEmpty());
            save.setText("Save ("+targets.size()+")");
        };
        ArrayList<Tile> candidates=new ArrayList<>();
        candidates.add(t);
        for(Tile tile:items.values())if(tile!=t&&tile.configured&&t.unit.equals(tile.unit))candidates.add(tile);
        for(Tile tile:candidates){
            LinearLayout row=new LinearLayout(context);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(8,0,14,0);
            CheckBox box=new CheckBox(context);
            box.setText(GaugeCatalog.title(tile.id));box.setTextSize(16);box.setChecked(targets.contains(tile));
            row.addView(box,new LinearLayout.LayoutParams(0,-2,1));
            TextView limits=new TextView(context);
            limits.setText(DialRange.format(tile.min)+" to "+DialRange.format(tile.max));
            limits.setTextSize(15);limits.setTextColor(0xffdce6ed);row.addView(limits);
            row.setBackgroundColor(targets.contains(tile)?0xff194139:0xff242e37);
            box.setOnCheckedChangeListener((v,on)->{
                if(on)targets.add(tile);else targets.remove(tile);
                row.setBackgroundColor(on?0xff194139:0xff242e37);refresh.run();
            });
            row.setOnClickListener(v->box.toggle());
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=4;
            list.addView(row,lp);
        }
        refresh.run();
        reset.setOnClickListener(v->{
            if(saveRanges(targets,null,null,true)==null)dialog.dismiss();
        });
        save.setOnClickListener(v->{
            String a=min.getText().toString().trim(),b=max.getText().toString().trim();
            if(a.isEmpty()&&b.isEmpty()){dialog.dismiss();return;}
            Double low=a.isEmpty()?null:DialRange.parse(a),high=b.isEmpty()?null:DialRange.parse(b);
            String error=(low!=null&&!Double.isFinite(low)||high!=null&&!Double.isFinite(high))
                ?"Enter a number or leave the field blank.":saveRanges(targets,low,high,false);
            if(error==null){dialog.dismiss();return;}
            note.setTextColor(0xffffaa85);note.setText(error);scroll.smoothScrollTo(0,0);
        });
    }
    private static final int ONE=1, PAGE=2, SMALL=3,GROUP=4;
    private boolean target(Tile t,Tile source,int scope,float cutoff){
        if(scope==GROUP)return checked.contains(t.id);
        if(scope==ONE)return t==source;
        return t.gaugeName!=null&&t.id!=34&&
            (scope==PAGE||Math.max(t.w,t.h)*t.scale<=cutoff);
    }
    private void applyStyle(Tile source,int style,int scope,float cutoff){
        if((editing&&scope!=GROUP)||(!editing&&!selecting)||page!=owner.page||items.get(source.id)!=source||
                !GaugeStyles.accepts(source.id,style))return;
        SharedPreferences.Editor changes=prefs.edit();
        String old=editing?snapshot():null;
        int count=0;
        for(Tile a:items.values()){
            if(!target(a,source,scope,cutoff)||!GaugeStyles.accepts(a.id,style)||a.style==style)continue;
            shape(a,Math.max(a.w,a.h),style);
            // Keep a face on screen if it grows after a narrow gauge was moved.
            a.scale=Math.min(a.scale,Math.min(1188/a.w,(floorY()-52)/a.h));
            float hw=a.w*a.scale/2,hh=a.h*a.scale/2;
            a.x=clamp(a.x,6+hw,1194-hw);
            a.y=clamp(a.y,52+hh,floorY()-hh);
            String k=key(a.id);
            changes.putInt(k+"style",style).putFloat(k+"x",a.x)
                .putFloat(k+"y",a.y).putFloat(k+"s",a.scale);
            count++;
        }
        if(count>0){if(editing)push(old);else changes.apply();owner.invalidate();}
    }
    void pickStyle(Tile a){
        if(a==null||items.get(a.id)!=a)return;
        final boolean group=editing||checked.size()>1;
        if(!group&&a.gaugeName==null){
            confirmGaugeRemoval();
            return;
        }
        if(group)for(int id:checked)if(items.get(id).gaugeName==null){
            Toast.makeText(owner.getContext(),"Uncheck status lights to change gauge styles.",Toast.LENGTH_SHORT).show();return;
        }

        Context context=owner.getContext();
        ScrollView scroll=new ScrollView(context);
        GridLayout grid=new GridLayout(context);
        grid.setColumnCount(4);
        scroll.addView(grid);
        LinearLayout content=new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        RadioGroup choices=new RadioGroup(context);
        choices.setOrientation(RadioGroup.HORIZONTAL);
        int gauges=0;
        float largest=0;
        for(Tile t:items.values())if(t.gaugeName!=null&&t.id!=34){
            gauges++;
            largest=Math.max(largest,Math.max(t.w,t.h)*t.scale);
        }
        final float cutoff=largest*.85f;
        int smaller=0;
        for(Tile t:items.values())if(target(t,a,SMALL,cutoff))smaller++;
        for(int scope=ONE;scope<=SMALL;scope++){
            if(scope==SMALL&&smaller==0)continue;
            RadioButton button=new RadioButton(context);
            button.setId(scope);
            button.setText(scope==ONE?"This gauge":scope==PAGE?"Apply to page  ·  "+gauges:"Small gauges  ·  "+smaller);
            button.setTextSize(18);button.setMinHeight(60);
            button.setPadding(5,0,30,0);
            choices.addView(button);
        }
        choices.check(ONE);
        choices.setVisibility(!group&&a.id!=34&&gauges>1?View.VISIBLE:View.GONE);
        content.addView(choices);
        content.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
        android.app.AlertDialog.Builder builder=new android.app.AlertDialog.Builder(context)
            .setTitle(group?"Style for "+checked.size()+" selected · Sample readings":a.gaugeName+" · Choose a style (sample readings)")
            .setView(content).setNegativeButton(android.R.string.cancel,null);
        if(!group)builder.setNeutralButton("Scale range",(d,which)->editRange(a))
            .setPositiveButton("Delete gauge",(d,which)->confirmGaugeRemoval());
        android.app.AlertDialog dialog=builder.create();
        final int cell=owner.getWidth()/5;
        int position=0,chosen=0;
        for(int j=0;j<STYLES.length;j++){
            // Show Single digital beside Original without renumbering saved styles.
            final int style=j==1?17:j>1&&j<=17?j-1:j;
            if(!GaugeStyles.accepts(a.id,style))continue;
            if(group){
                boolean common=true;
                for(int id:checked)if(!GaugeStyles.accepts(id,style))common=false;
                if(!common)continue;
            }
            if(style==a.style)chosen=position;
            position++;
            View sample=new View(context){
                final Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas c){
                    final float w=getWidth(),h=getHeight();
                    label.setTextAlign(Paint.Align.CENTER);
                    label.setColor(style==a.style?0xff87dfc8:isPressed()?0xff456060:0xff192228);
                    c.drawRoundRect(4,4,w-4,h-4,9,9,label);
                    if(style!=0){
                        float s=Math.min(w-24,h-48)/200;
                        c.save();c.translate(w/2,(h-30)/2);c.scale(s,s);
                        double span=a.max-a.min;
                        double sample=a.id==34?1263.4:a.min+span*.64;
                        owner.face(c,a.id,style,a.gaugeName,a.unit,a.dec,a.min,a.max,sample,1820,a.id==21,a.min+.84*span,a.min+.18*span,Math.max(0,Math.min(1,(sample-a.min)/span)),.84);
                        c.restore();
                    }
                    label.setColor(style==a.style?0xff10191b:WHITE);
                    label.setTextSize(Math.min(21,w*.092f));
                    label.setTextScaleX(1);
                    label.setTextScaleX(Math.min(1,(w-16)/label.measureText(STYLES[style])));
                    c.drawText(STYLES[style],w/2,style==0?h/2:h-14,label);
                }
            };
            sample.setContentDescription(STYLES[style]);sample.setFocusable(true);
            sample.setSelected(a.style==style);
            sample.setOnClickListener(v->{
                applyStyle(a,style,group?GROUP:choices.getCheckedRadioButtonId(),cutoff);
                finishSelection();dialog.dismiss();
            });
            sample.setTag(style);
            grid.addView(sample,new android.view.ViewGroup.LayoutParams(cell,cell));
        }
        choices.setOnCheckedChangeListener((buttons,scope)->{
            for(int i=0;i<grid.getChildCount();i++){
                View item=grid.getChildAt(i);
                int style=(Integer)item.getTag();
                boolean compatible=true;
                for(Tile t:items.values()){
                    if(target(t,a,scope,cutoff)&&!GaugeStyles.accepts(t.id,style)){
                        compatible=false;break;
                    }
                }
                item.setEnabled(compatible);
                item.setAlpha(compatible?1f:.28f);
            }
        });
        dialog.show();
        if(!group)dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setTextColor(0xffff9988);
        dialog.getWindow().setLayout((int)(owner.getWidth()*.9f),(int)(owner.getHeight()*.94f));
        final int offset=chosen/4*cell-cell/3;
        scroll.post(()->scroll.scrollTo(0,Math.max(0,offset)));
    }
    void pilot(Canvas c,int id,float x,float y){
        Tile a=tile(id,x,y+12,page==4?78:112,108);
        a.pilot=true;
        c.save();c.translate(a.x,a.y);c.scale(a.scale,a.scale);c.translate(-x,-y-12);
    }
    private void clearGesture(){action=0;changed=false;before=null;}
    void begin(){
        guideX=guideY=Float.NaN;snapping=true;
        setPage(owner.page);editing=true;history.clear();clearSelection();clearGesture();owner.invalidate();
    }
    void end(boolean save){
        if(save){
            SharedPreferences.Editor e=prefs.edit();
            e.putString("ids"+page,android.text.TextUtils.join(",",items.keySet()));
            for(Tile a:items.values()){
                String k=key(a.id);
                if(a.gaugeName!=null)e.putInt(k+"style",a.style);
                e.putFloat(k+"x",a.x).putFloat(k+"y",a.y).putFloat(k+"s",a.scale);
            }
            e.apply();
        }else{items.clear();loadIds();owner.prepareTiles();}
        history.clear();editing=false;clearSelection();clearGesture();owner.invalidate();
    }
    private String snapshot(){
        StringBuilder s=new StringBuilder();
        for(Tile t:items.values())s.append(t.id).append(',').append(t.x).append(',').append(t.y).append(',').append(t.scale).append(',').append(t.style).append(';');
        return s.toString();
    }
    private void push(String s){
        if(s==null||s.equals(snapshot()))return;
        if(history.size()>=40)history.removeFirst();
        history.addLast(s);
    }
    private void undo(){
        if(history.isEmpty())return;
        String saved=history.removeLast();
        String[] rows=saved.isEmpty()?new String[0]:saved.split(";");
        int[] ids=new int[rows.length];
        for(int i=0;i<rows.length;i++)ids[i]=Integer.parseInt(rows[i].split(",")[0]);
        if(!Arrays.equals(ids,visible)){
            visible=ids;items.clear();owner.prepareTiles();clearSelection();
        }
        for(String row:rows){
            String[] f=row.split(",");
            
            Tile a=items.get(Integer.parseInt(f[0]));
            if(a!=null){if(a.gaugeName!=null)shape(a,Math.max(a.w,a.h),Integer.parseInt(f[4]));a.x=Float.parseFloat(f[1]);a.y=Float.parseFloat(f[2]);a.scale=Float.parseFloat(f[3]);}
        }
    }
    private static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
    private float floorY(){return 794;}
    private float moveAxis(boolean horizontal,float position){
        if(!snapping)return position;
        float half=(horizontal?selected.w:selected.h)*selected.scale/2;
        snap.begin(position,(horizontal?6:52)+half,(horizontal?1194:floorY())-half);
        for(Tile t:items.values()){
            if(included(t))continue;
            snap.align(horizontal,0,horizontal?t.x:t.y);
            snap.align(horizontal,-half,horizontal?t.left():t.top());
            snap.align(horizontal,half,horizontal?t.right():t.bottom());
        }
        snap.grid(horizontal,0,1,1);
        if(horizontal)guideX=snap.xLine;else guideY=snap.yLine;
        return snap.result();
    }
    private void resize(float requested,boolean pinch){
        float w=selected.w,h=selected.h;
        float x=pinch?cx:anchorX,y=pinch?cy:anchorY;
        float dx=pinch?w/2:w,dy=pinch?h/2:h;
        float limit=Math.min((1194-x)/dx,(floorY()-y)/dy);
        if(pinch)limit=Math.min(limit,Math.min((x-6)/dx,(y-52)/dy));
        float minimum=88/Math.max(w,h);
        float z=clamp(requested,minimum,limit);
        if(snapping){
            float sensitivity=Math.max(dx,dy);
            snap.begin(z,minimum,limit);
            for(Tile t:items.values()){
                if(included(t))continue;
                snap.resize(true,x,dx,t.right(),sensitivity);
                snap.resize(false,y,dy,t.bottom(),sensitivity);
                if(pinch){
                    snap.resize(true,x,-dx,t.left(),sensitivity);
                    snap.resize(false,y,-dy,t.top(),sensitivity);
                }
            }
            snap.grid(true,x,dx,sensitivity);
            snap.grid(false,y,dy,sensitivity);
            z=snap.result();guideX=snap.xLine;guideY=snap.yLine;
        }
        for(Tile t:items.values())if(t!=selected&&included(t))place(t,t.startX,t.startY,t.startScale*z/scale0);
        place(selected,pinch?x:x+w*z/2,pinch?y:y+h*z/2,z);
    }
    private void drag(float x,float y){
        if(selected==null||(!changed&&Math.hypot(x-x0,y-y0)<=3))return;
        if(action==MOVE){
            float dx=moveAxis(true,cx+x-x0)-cx,dy=moveAxis(false,cy+y-y0)-cy;
            float rawX=dx,rawY=dy;
            for(Tile t:items.values())if(included(t)){
                float w=t.w*t.scale/2,h=t.h*t.scale/2;
                dx=clamp(dx,6+w-t.startX,1194-w-t.startX);
                dy=clamp(dy,52+h-t.startY,floorY()-h-t.startY);
            }
            if(dx!=rawX)guideX=Float.NaN;
            if(dy!=rawY)guideY=Float.NaN;
            for(Tile t:items.values())if(included(t)){t.x=t.startX+dx;t.y=t.startY+dy;}
            changed=true;
        }
        else if(action==CORNER){
            float w=selected.w,h=selected.h;
            resize(scale0+((x-x0)*w+(y-y0)*h)/(w*w+h*h),false);
        }
    }
    private void startGroup(){
        for(Tile t:items.values()){t.startX=t.x;t.startY=t.y;t.startScale=t.scale;}
    }
    private void place(Tile a,float x,float y,float scale){
        float min=88/Math.max(a.w,a.h);
        float max=Math.min(1188/a.w,(floorY()-52)/a.h);
        a.scale=clamp(scale,min,max);
        float hw=a.w*a.scale/2,hh=a.h*a.scale/2;
        a.x=clamp(x,6+hw,1194-hw);
        a.y=clamp(y,52+hh,floorY()-hh);
        changed=true;
    }
    private void size(float factor){
        if(selected==null)return;
        String old=snapshot();for(Tile t:items.values())if(included(t))place(t,t.x,t.y,t.scale*factor);push(old);
    }
    private void fitAll(){
        ArrayList<Tile> tiles=new ArrayList<>(),lights=new ArrayList<>();
        for(Tile t:items.values())(t.pilot?lights:tiles).add(t);
        // Stable dashboard order, including the temperature tiles beside their tires.
        tiles.sort(Comparator.comparingDouble((Tile t)->t.oy).thenComparingDouble(t->t.ox));
        if(tiles.isEmpty()){tiles.addAll(lights);lights.clear();}
        AutoSize.Box[] gauges=new AutoSize.Box[tiles.size()],lamps=new AutoSize.Box[lights.size()];
        for(int i=0;i<gauges.length;i++){
            Tile t=tiles.get(i);gauges[i]=new AutoSize.Box(t.w,t.h);
        }
        for(int i=0;i<lamps.length;i++){
            Tile t=lights.get(i);lamps[i]=new AutoSize.Box(t.w,t.h);
        }
        if(AutoSize.fit(gauges,lamps,floorY())==0){
            // A full Fuel page may need all rows, including the lamp row.
            int columns=12,rows=(items.size()+columns-1)/columns;
            if(rows==0)return;
            float width=1188f/columns,height=(floorY()-52)/rows;
            int i=0;
            for(Tile t:items.values()){
                t.x=6+width*(i%columns+.5f);t.y=52+height*(i/columns+.5f);
                t.scale=(Math.min(width,height)-6)/Math.max(t.w,t.h);i++;
            }
            return;
        }
        for(int i=0;i<gauges.length+lamps.length;i++){
            boolean gauge=i<gauges.length;
            Tile t=gauge?tiles.get(i):lights.get(i-gauges.length);
            AutoSize.Box b=gauge?gauges[i]:lamps[i-gauges.length];
            t.x=b.x;t.y=b.y;t.scale=b.scale;
        }
    }
    private void matchSize(){
        if(selected==null||selected.pilot)return;
        EqualSize.Box[] boxes=new EqualSize.Box[items.size()];
        int i=0;
        for(Tile t:items.values())
            boxes[i++]=new EqualSize.Box(t.x,t.y,t.w*t.scale,t.h*t.scale,t.pilot||(!checked.isEmpty()&&!included(t)));
        float requested=Math.max(selected.w,selected.h)*selected.scale;
        float side=new EqualSize(boxes,floorY()).fit(requested);
        if(side==0){
            Toast.makeText(owner.getContext(),"Move overlapping gauges apart and try again.",Toast.LENGTH_SHORT).show();
            return;
        }
        String old=snapshot();
        i=0;
        for(Tile t:items.values()){
            EqualSize.Box b=boxes[i++];
            if(b.fixed)continue;
            t.scale=side/Math.max(t.w,t.h);
            t.x=b.result[0];t.y=b.result[1];
        }
        push(old);
        if(side<requested-.01f)Toast.makeText(owner.getContext(),
            "Matched at a smaller size to fit this page.",Toast.LENGTH_SHORT).show();
    }
    private float x(MotionEvent e,int i){return e.getX(i)*1200/Math.max(1,owner.getWidth());}
    private float y(MotionEvent e,int i){return e.getY(i)*800/Math.max(1,owner.getHeight());}
    private float distance(MotionEvent e){return (float)Math.hypot(x(e,1)-x(e,0),y(e,1)-y(e,0));}
    private Tile hit(float px,float py){
        if(selected!=null&&selected.grip(px,py))return selected;
        Tile hit=null;
        for(Tile a:items.values())if(a.contains(px,py))hit=a;
        return hit;
    }
    boolean touch(MotionEvent e){
        float x=x(e,0),y=y(e,0);
        switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:
            guideX=guideY=Float.NaN;
            clearGesture();x0=x;y0=y;
            if(y<=48){action=BAR;break;}
            Tile box=null;
            for(Tile t:items.values())if(t.contains(x,y)&&x-t.left()<42&&y-t.top()<42)box=t;
            if(box!=null){toggle(box);action=END;break;}
            selected=hit(x,y);
            if(selected==null||!checked.contains(selected.id))checked.clear();
            startGroup();
            if(selected!=null){
                before=snapshot();cx=selected.x;cy=selected.y;scale0=selected.scale;
                anchorX=selected.left();anchorY=selected.top();
                action=selected.grip(x,y)?CORNER:MOVE;
            }
            break;
        case MotionEvent.ACTION_POINTER_DOWN:
            if(e.getPointerCount()==2&&selected!=null&&(action==MOVE||action==CORNER)){
                startGroup();span=Math.max(1,distance(e));scale0=selected.scale;cx=selected.x;cy=selected.y;action=PINCH;
            }
            break;
        case MotionEvent.ACTION_MOVE:
            if(selected==null)break;
            if(action==PINCH&&e.getPointerCount()==2)resize(scale0*distance(e)/span,true);
            else drag(x,y);
            break;
        case MotionEvent.ACTION_POINTER_UP:
            if(action==PINCH)action=END;
            break;
        case MotionEvent.ACTION_UP:
            if(action==MOVE||action==CORNER)drag(x,y);
            if(action==BAR&&y<=55&&Math.abs(x-x0)<30){
                if(x>=1060)end(true);
                else if(x>=935)end(false);
                else if(x>=820)deleteGauges();
                else if(x>=725)confirmReset();
                else if(x>=628)undo();
                else if(x>=520)snapping=!snapping;
                else if(x>=454)size(1.08f);
                else if(x>=388)size(1/1.08f);
                else if(x>=258)matchSize();
                else if(x>=136){
                    if(checked.isEmpty())GaugeLibrary.show(owner.getContext(),visible,this::add);
                    else pickStyle(selected);
                }else if(!checked.isEmpty())clearSelection();
                else{String old=snapshot();fitAll();push(old);}
            }else if(changed)push(before);
            clearGesture();break;
        case MotionEvent.ACTION_CANCEL:
            guideX=guideY=Float.NaN;
            if(changed){push(before);if(before!=null&&!before.equals(snapshot()))undo();}
            clearGesture();break;
        }
        owner.invalidate();return true;
    }
    private void text(Canvas c,String s,float x,float y,int size,int color){
        pen.setStyle(Paint.Style.FILL);pen.setColor(color);pen.setTextSize(size);c.drawText(s,x,y,pen);
    }
    void grid(Canvas c){
        if(!editing)return;
        pen.setStyle(Paint.Style.STROKE);
        for(int axis=0;axis<2;axis++){
            boolean x=axis==0;
            for(int n=LayoutSnap.STEP;n<(x?1200:floorY());n+=LayoutSnap.STEP){
                if(!x&&n<52)continue;
                boolean major=n%(5*LayoutSnap.STEP)==0;
                pen.setStrokeWidth(major?1.6f:1);
                pen.setColor(major?0x7064bfe5:0x4096cde5);
                if(x)c.drawLine(n,52,n,floorY(),pen);
                else c.drawLine(6,n,1194,n,pen);
            }
        }
        pen.setStyle(Paint.Style.FILL);
    }
    private void guide(Canvas c,float x,float y,float right,float bottom){
        pen.setStyle(Paint.Style.STROKE);
        pen.setPathEffect(dashed);
        pen.setColor(0xaa00151a);pen.setStrokeWidth(4);
        c.drawLine(x,y,right,bottom,pen);
        pen.setColor(0xff57ffcd);pen.setStrokeWidth(2);
        c.drawLine(x,y,right,bottom,pen);
        pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);
    }
    void overlay(Canvas c,String title){
        if(items.isEmpty()){
            android.text.TextPaint heading=new android.text.TextPaint(pen);
            heading.setTextSize(38);
            String label=android.text.TextUtils.ellipsize(title,heading,960,android.text.TextUtils.TruncateAt.END).toString();
            text(c,label,600,337,38,WHITE);
            text(c,editing?"Tap + Add to choose gauges":"Open Edit layout to add gauges",600,389,26,BLUE);
        }
        if(!editing&&!selecting){
            pen.setColor(0xff213745);c.drawRoundRect(333,4,468,39,9,9,pen);
            text(c,"Edit layout",400,29,21,BLUE);return;
        }
        for(Tile a:items.values()){
            boolean on=included(a);
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(on?4:1.5f);
            pen.setColor(on?BLUE:0x8863ceff);
            c.drawRoundRect(a.left(),a.top(),a.right(),a.bottom(),10,10,pen);
            pen.setStyle(Paint.Style.FILL);pen.setColor(on?BLUE:0xff287fac);
            if(selecting)continue;
            float x=a.right()-10,y=a.bottom()-10;
            c.drawCircle(x,y,on?17:13,pen);
            pen.setColor(on?0xff102535:WHITE);pen.setStrokeWidth(2.4f);
            c.drawLine(x-5,y-5,x+5,y+5,pen);c.drawLine(x+5,y+5,x+5,y-2,pen);c.drawLine(x+5,y+5,x-2,y+5,pen);
        }
        if(!Float.isNaN(guideX))guide(c,guideX,52,guideX,floorY());
        if(!Float.isNaN(guideY))guide(c,6,guideY,1194,guideY);
        boolean group=!checked.isEmpty();
        for(Tile t:items.values()){
            float x=t.left()+19,y=t.top()+19;
            boolean tick=checked.contains(t.id);
            pen.setStyle(Paint.Style.FILL);pen.setColor(tick?0xff57ffcd:0xff0c1e29);
            c.drawRoundRect(x-15,y-15,x+15,y+15,6,6,pen);
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2);
            pen.setColor(tick?0xff102935:BLUE);
            c.drawRoundRect(x-15,y-15,x+15,y+15,6,6,pen);
            if(tick){
                pen.setStrokeWidth(4);
                c.drawLine(x-9,y,x-2,y+7,pen);c.drawLine(x-3,y+7,x+9,y-7,pen);
            }
        }
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(0xff122331);c.drawRect(0,0,1200,48,pen);
        if(selecting){
            text(c,checked.size()+" selected",115,32,23,WHITE);
            pen.setColor(0xff27516c);
            c.drawRoundRect(231,4,410,44,8,8,pen);
            c.drawRoundRect(418,4,647,44,8,8,pen);
            text(c,"Style",320,32,23,numericSelection()?WHITE:0xff93a8b5);
            text(c,"Scale range",532,32,23,sameUnit()?WHITE:0xff93a8b5);
            text(c,fuelSelected()?"Reset fuel":"Clear selection",767,32,22,fuelSelected()?0xffffc47a:BLUE);
            text(c,"Delete",967,32,23,checked.isEmpty()?0xff93a8b5:0xffff9988);
            pen.setColor(0xff57ffcd);c.drawRoundRect(1054,4,1195,44,8,8,pen);
            text(c,"Done",1124,32,23,0xff102535);
            return;
        }
        pen.setColor(0xff27516c);
        c.drawRoundRect(5,4,134,44,8,8,pen);
        text(c,group?"Clear "+checked.size():"Auto size",69,32,23,WHITE);
        text(c,group?"Style":"+ Add",196,32,24,BLUE);
        if(selected!=null&&!group){
            float x=clamp(selected.x,70,1130),y=selected.top()>94?selected.top()-21:Math.min(floorY()-18,selected.bottom()+21);
            pen.setColor(0xee122331);c.drawRoundRect(x-64,y-16,x+64,y+16,7,7,pen);
            text(c,Math.round(selected.w*selected.scale)+" × "+Math.round(selected.h*selected.scale),x,y+7,19,WHITE);
        }
        boolean canMatch=selected!=null&&!selected.pilot;
        pen.setColor(canMatch?0xff27516c:0xff1d303e);
        c.drawRoundRect(260,4,386,44,8,8,pen);
        text(c,"Match size",323,32,21,canMatch?WHITE:0xff8d9da7);
        int accent=selected==null?0xff73808c:BLUE;
        text(c,"−",421,35,34,accent);text(c,"+",487,35,34,accent);
        pen.setColor(snapping?0xff57ffcd:0xff334453);
        c.drawRoundRect(521,4,627,44,8,8,pen);
        text(c,snapping?"Snap on":"Snap off",574,31,21,snapping?0xff072328:WHITE);
        text(c,"Undo",676,32,22,history.isEmpty()?0xff73808c:WHITE);
        text(c,"Reset",772,32,22,WHITE);
        pen.setColor(selected==null?0xff43252c:0xff963746);
        c.drawRoundRect(821,4,934,44,8,8,pen);
        text(c,selected==null?"Delete…":"Delete",877,32,22,items.isEmpty()?0xff9b8589:selected==null?0xffffb4b4:WHITE);
        text(c,"Cancel",997,33,23,WHITE);
        pen.setColor(BLUE);c.drawRoundRect(1066,4,1194,44,8,8,pen);
        text(c,"Save",1130,33,24,0xff0c2131);
    }
}
