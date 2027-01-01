package local.v200;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.Typeface;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

/** Stable IDs keep saved gauges attached to a page across renames and deletions. */
final class DashboardPages {
    private static final int FACTORY=GaugeCatalog.PAGES.length;
    // The first six page IDs shipped before personal pages were introduced.
    private static final int FIRST_CUSTOM=6;
    private final Dash dash;
    private final Context context;
    private final SharedPreferences prefs;
    private final ArrayList<Integer> order=new ArrayList<>();
    private final Map<Integer,String> names=new TreeMap<>();

    DashboardPages(Dash owner){
        dash=owner;context=dash.getContext();prefs=context.getSharedPreferences("dash",0);
        for(int i=0;i<FACTORY;i++){
            int id=GaugeCatalog.pageId(i);
            names.put(id,GaugeCatalog.PAGES[i]);
            order.add(id);
        }
        for(Map.Entry<String,?> e:prefs.getAll().entrySet()){
            if(!e.getKey().startsWith("custom."))continue;
            int id=Integer.parseInt(e.getKey().substring(7));
            if(id>=FIRST_CUSTOM&&!GaugeCatalog.builtIn(id))names.put(id,(String)e.getValue());
        }
        for(int id:names.keySet())if(!GaugeCatalog.builtIn(id))order.add(id);
    }
    int restored(){int id=prefs.getInt("page",0);return names.containsKey(id)?id:0;}
    String name(int id){return names.get(id);}
    int next(int step){return order.get(Math.floorMod(order.indexOf(dash.page)+step,order.size()));}
    int columns(){return GaugeCatalog.builtIn(dash.page)?FACTORY:Math.min(3,order.size()-FACTORY);}
    int tab(int i){
        if(GaugeCatalog.builtIn(dash.page))return GaugeCatalog.pageId(i);
        int start=Math.max(FACTORY,Math.min(order.indexOf(dash.page)-1,order.size()-columns()));
        return order.get(start+i);
    }
    void tap(float x){dash.select(tab(Math.min(columns()-1,(int)((x-486)*columns()/714))));}
    private int dp(int n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
    private Button button(String title,int color){
        Button b=new Button(context);
        b.setText(title);b.setAllCaps(false);b.setTextColor(color);b.setTextSize(16);
        b.setBackgroundResource(android.R.drawable.list_selector_background);
        return b;
    }
    void show(){
        ScrollView scroll=new ScrollView(context);
        LinearLayout list=new LinearLayout(context);list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        AlertDialog dialog=new AlertDialog.Builder(context).setTitle("Dashboard pages")
            .setView(scroll).setNegativeButton("Close",null)
            .setPositiveButton("+ New page",(d,w)->editName(-1)).create();
        // Put personal pages first so they are easy to reach from the original tabs.
        for(int i=0;i<order.size();i++){
            int id=order.get((i+FACTORY)%order.size());
            boolean active=id==dash.page;
            LinearLayout row=new LinearLayout(context);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(active?0xff193644:0xff182129);
            boolean personal=!GaugeCatalog.builtIn(id);
            String label=name(id);
            if(personal)for(String builtIn:GaugeCatalog.PAGES)if(builtIn.equalsIgnoreCase(label)){
                label+=" (custom)";break;
            }
            Button open=button(label,active?0xff79d7ff:0xfff1f6fa);
            open.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);open.setPadding(dp(18),0,dp(4),0);
            open.setTypeface(Typeface.DEFAULT_BOLD);open.setTextSize(18);
            open.setOnClickListener(v->{dialog.dismiss();dash.select(id);});
            row.addView(open,new LinearLayout.LayoutParams(0,-2,1));
            if(personal){
                Button rename=button("Rename",0xff82d8ff),remove=button("Delete",0xffff9988);
                rename.setOnClickListener(v->{dialog.dismiss();editName(id);});
                remove.setOnClickListener(v->{dialog.dismiss();confirmDelete(id);});
                row.addView(rename);row.addView(remove);
            }
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.topMargin=dp(2);list.addView(row,lp);
        }
        dialog.show();
    }
    private void editName(int id){
        boolean create=id<0;
        EditText field=new EditText(context);
        field.setHint("Page name");field.setSingleLine(true);
        field.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_ACTION_DONE);
        if(!create){field.setText(name(id));field.selectAll();}
        FrameLayout body=new FrameLayout(context);
        body.setPadding(dp(20),dp(8),dp(20),dp(4));body.addView(field);
        AlertDialog d=new AlertDialog.Builder(context).setTitle(create?"New blank page":"Rename page")
            .setView(body).setPositiveButton(create?"Create":"Save",null)
            .setNegativeButton("Cancel",null).create();
        field.requestFocus();
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE|
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        d.show();
        Button save=d.getButton(AlertDialog.BUTTON_POSITIVE);
        field.setOnEditorActionListener((v,action,event)->{
            if(action!=EditorInfo.IME_ACTION_DONE)return false;
            save.performClick();return true;
        });
        save.setOnClickListener(v->{
            String title=field.getText().toString().trim();
            if(title.isEmpty()){field.setError("Enter a page name");return;}
            for(int other:order)if(other!=id&&name(other).equalsIgnoreCase(title)){
                field.setError("That name is already in use");return;
            }
            SharedPreferences.Editor change=prefs.edit();
            int target=id;
            if(create){
                target=Math.max(FIRST_CUSTOM,prefs.getInt("nextPage",FIRST_CUSTOM));
                if(order.size()>FACTORY)target=Math.max(target,order.get(order.size()-1)+1);
                if(GaugeCatalog.builtIn(target)){field.setError("No page IDs available");return;}
                order.add(target);change.putInt("nextPage",target+1);
            }
            names.put(target,title);
            change.putString("custom."+target,title).apply();
            d.dismiss();
            if(create){dash.select(target);dash.editor.begin();}
            else dash.select(dash.page);
        });
    }
    private void confirmDelete(int id){
        new AlertDialog.Builder(context).setTitle("Delete “"+name(id)+"”?")
            .setMessage("This permanently removes this page and its layout. Other pages and recorded totals stay unchanged.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete page",(d,w)->{
                int destination=dash.page==id?next(-1):dash.page;
                order.remove(Integer.valueOf(id));names.remove(id);
                prefs.edit().remove("custom."+id).putInt("page",destination).apply();
                SharedPreferences layouts=context.getSharedPreferences("dashboard_layouts",0);
                SharedPreferences.Editor changes=layouts.edit().remove("ids"+id);
                for(String key:layouts.getAll().keySet())if(key.startsWith("p"+id+"."))changes.remove(key);
                changes.apply();dash.select(destination);
            }).show();
    }
}
