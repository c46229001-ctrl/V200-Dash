package local.v200;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** A page-local selection. Filtering never discards checked items. */
final class GaugeLibrary {
    private static final int WHITE=0xfff3f7fa, MUTED=0xffabb9c7, GREEN=0xff63ef95,
            DARK=0xff11161c, CARD=0xff202934, CHECKED=0xff16392d;
    private static final int MATCH=ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP=ViewGroup.LayoutParams.WRAP_CONTENT;

    private final Dialog dialog;
    private final Context ctx;
    private final LinkedHashSet<Integer> selected=new LinkedHashSet<>();
    private final Set<Integer> present=new HashSet<>();
    private final LinearLayout list;
    private final ScrollView scroll;
    private final Button add;
    private final boolean wide;

    static void show(Context context,int[] visible,Consumer<int[]> onAdd){
        new GaugeLibrary(context,visible,onAdd);
    }

    private int dp(int n){return Math.round(n*ctx.getResources().getDisplayMetrics().density);}
    private GradientDrawable panel(int color,int radius){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);bg.setCornerRadius(dp(radius));return bg;
    }
    private LinearLayout layout(int orientation){
        LinearLayout v=new LinearLayout(ctx);
        v.setOrientation(orientation);v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    private TextView label(String text,int size,int color){
        TextView t=new TextView(ctx);t.setText(text);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;
    }
    private Button button(String name){
        Button b=new Button(ctx);b.setText(name);b.setAllCaps(false);
        b.setTextColor(WHITE);b.setTextSize(15);b.setBackground(panel(CARD,9));
        b.setPadding(dp(14),0,dp(14),0);return b;
    }
    private GaugeLibrary(Context context,int[] visible,Consumer<int[]> onAdd){
        dialog=new Dialog(context,android.R.style.Theme_Material_Dialog_NoActionBar);
        ctx=dialog.getContext();
        for(int id:visible)present.add(id);
        DisplayMetrics dm=ctx.getResources().getDisplayMetrics();
        int width=Math.min(dp(820),Math.round(dm.widthPixels*.94f));
        int height=Math.min(dp(640),Math.round(dm.heightPixels*.91f));
        wide=width>=dp(530);
        LinearLayout root=layout(LinearLayout.VERTICAL);
        root.setBackground(panel(DARK,16));root.setPadding(dp(16),dp(10),dp(16),dp(12));
        LinearLayout bar=layout(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        TextView title=label("Add gauges",21,WHITE);
        bar.addView(title,wide?new LinearLayout.LayoutParams(0,WRAP,1):new LinearLayout.LayoutParams(MATCH,WRAP));
        EditText search=new EditText(ctx);
        search.setSingleLine(true);search.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setHint("Search gauges or pages");search.setTextSize(15);
        search.setTextColor(WHITE);search.setHintTextColor(MUTED);
        search.setBackground(panel(CARD,9));search.setPadding(dp(12),0,dp(12),0);
        bar.addView(search,wide?width/2:MATCH,dp(46));root.addView(bar,MATCH,WRAP);
        scroll=new ScrollView(ctx);list=layout(LinearLayout.VERTICAL);scroll.addView(list,MATCH,WRAP);
        root.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
        LinearLayout footer=layout(LinearLayout.HORIZONTAL);
        footer.setPadding(0,dp(10),0,0);footer.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        Button cancel=button("Cancel");cancel.setOnClickListener(v->dialog.dismiss());
        footer.addView(cancel,WRAP,dp(48));
        add=button("");add.setBackground(panel(GREEN,9));add.setTextColor(DARK);
        add.setOnClickListener(v->{
            if(selected.isEmpty())return;
            int[] ids=new int[selected.size()];int pos=0;
            for(int id:selected)ids[pos++]=id;
            dialog.dismiss();onAdd.accept(ids);
        });
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(WRAP,dp(48));
        params.leftMargin=dp(10);footer.addView(add,params);
        root.addView(footer,MATCH,WRAP);
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){filter(s.toString().trim().toLowerCase(Locale.ROOT));}
        });
        update();filter("");
        dialog.setContentView(root);
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(.72f);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN |
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();window.setLayout(width,height);
    }
    private void update(){
        add.setText("Add ("+selected.size()+")");
        add.setEnabled(!selected.isEmpty());add.setAlpha(selected.isEmpty()?.45f:1f);
    }
    private void filter(String query){
        list.removeAllViews();
        Set<Integer> seen=new HashSet<>(present);
        String[] words=query.split("\\s+");
        for(int page=0;page<GaugeCatalog.PAGES.length;page++){
            String group=GaugeCatalog.PAGES[page];
            int count=0;LinearLayout row=null;
            for(int id:GaugeCatalog.library(GaugeCatalog.pageId(page))){
                if(seen.contains(id))continue;
                String title=GaugeCatalog.title(id);
                String index=(group+" "+title).toLowerCase(Locale.ROOT);
                boolean match=true;
                for(String w:words)if(!index.contains(w)){match=false;break;}
                if(!match)continue;
                seen.add(id);
                if(count==0){
                    TextView header=label(group,15,GREEN);
                    header.setPadding(dp(3),dp(12),0,dp(5));list.addView(header,MATCH,WRAP);
                }
                if(!wide||count%2==0){
                    row=layout(LinearLayout.HORIZONTAL);row.setWeightSum(wide?2:1);
                    list.addView(row,MATCH,WRAP);
                }
                CheckBox cb=new CheckBox(ctx);cb.setText(title);cb.setTextColor(WHITE);cb.setTextSize(15);
                cb.setButtonTintList(ColorStateList.valueOf(GREEN));cb.setMinHeight(dp(48));
                cb.setPadding(dp(4),dp(6),dp(8),dp(6));
                cb.setChecked(selected.contains(id));cb.setBackground(panel(cb.isChecked()?CHECKED:CARD,8));
                cb.setOnCheckedChangeListener((v,checked)->{
                    if(checked)selected.add(id);else selected.remove(id);
                    v.setBackground(panel(checked?CHECKED:CARD,8));update();
                });
                LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,WRAP,1);
                cell.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(cb,cell);count++;
            }
        }
        if(list.getChildCount()==0){
            TextView empty=label(query.isEmpty()?"All gauges are on this page.":"No available gauges match your search.",16,MUTED);
            empty.setGravity(Gravity.CENTER);empty.setPadding(0,dp(24),0,dp(24));list.addView(empty,MATCH,WRAP);
        }
        scroll.scrollTo(0,0);
    }
}
