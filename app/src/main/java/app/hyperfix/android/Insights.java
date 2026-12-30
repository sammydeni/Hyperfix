package app.hyperfix.android;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;
import static app.hyperfix.android.SessionStats.*;

// Details are built on demand. The history list recycles rows even for busy days.
final class Insights {
 private static final String LAST="sessionReport";
 private static final int KEEP=7;
 private final Main ui;
 private final LinearLayout body;
 private final Dialog dialog;
 private int dp(int n){return ui.dp(n);}
 private Insights(Main a,String title){
  ui=a;dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
  LinearLayout root=column();root.setBackgroundColor(Main.BG);
  root.setOnApplyWindowInsetsListener((v,in)->{
   v.setPadding(dp(18)+in.getSystemWindowInsetLeft(),dp(12)+in.getSystemWindowInsetTop(),
    dp(18)+in.getSystemWindowInsetRight(),dp(12)+in.getSystemWindowInsetBottom());return in;
  });
  LinearLayout top=new LinearLayout(a);top.setGravity(Gravity.CENTER_VERTICAL);
  TextView head=ui.tv(title,23,Main.WHITE);Expressive.weight(head,730);top.addView(head,new LinearLayout.LayoutParams(0,-2,1));
  Button close=ui.makeButton("Close");close.setOnClickListener(v->dialog.dismiss());top.addView(close);
  root.addView(top);body=column();root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  dialog.setContentView(root);dialog.show();
 }
 private LinearLayout column(){LinearLayout l=new LinearLayout(ui);l.setOrientation(1);return l;}
 private TextView line(LinearLayout into,String text,int size,int color){
  TextView t=ui.tv(text,size,color);t.setPadding(0,dp(6),0,dp(6));into.addView(t);return t;
 }
 private LinearLayout card(LinearLayout into){
  LinearLayout c=column();c.setBackground(Expressive.shape(Main.CARD,dp(24),dp(24)));
  c.setPadding(dp(16),dp(10),dp(16),dp(12));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);into.addView(c,lp);return c;
 }
 static void bar(Main ui,LinearLayout into,double ratio,int color,int rest){
  View v=new View(ui){
   protected void onDraw(Canvas canvas){
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(rest);
    float h=getHeight(),w=getWidth();canvas.drawRoundRect(0,0,w,h,h/2,h/2,p);
    p.setColor(color);canvas.drawRoundRect(0,0,(float)(w*Math.min(1,Math.max(0,ratio))),h,h/2,h/2,p);
   }
  };
  into.addView(v,new LinearLayout.LayoutParams(-1,ui.dp(9)));
 }
 static void store(SharedPreferences p,SharedPreferences.Editor ed,String report){
  for(int i=KEEP-1;i>0;i--)ed.putString(LAST+i,p.getString(LAST+(i-1),null));
  if(!available(p)&&p.contains("Hyperfix"))
   ed.putString(LAST+1,"Previous measurement\n"+Main.dischargeRows(p.getString("Hyperfix","")));
  ed.putString(LAST+0,report);
 }
 static boolean available(SharedPreferences p){return p.contains(LAST+0);}
 static void sessions(Main a){
  SharedPreferences p=Bridge.prefs(a);
  ArrayList<String> labels=new ArrayList<>(),reports=new ArrayList<>();
  for(int i=0;i<KEEP;i++){
   String r=p.getString(LAST+i,null);if(r==null)continue;
   reports.add(r);labels.add(r.split("\n",2)[0].replace("Time · ",""));
  }
  new AlertDialog.Builder(a).setTitle("Recent measurements").setItems(labels.toArray(new String[0]),(d,n)->showSession(a,reports.get(n)))
    .setNegativeButton("Close",null).show();
 }
 static void showSession(Main a,String r){new Insights(a,"Battery report").session(r);}
 private void session(String report){
  ScrollView scroll=new ScrollView(ui);LinearLayout content=column();scroll.addView(content);body.addView(scroll);
  if(!report.contains("\n@")){
   LinearLayout old=column();card(content).addView(old);ui.fill(old,report,true);return;
  }
  String[] split=report.split("\n@",2),rows=split[1].split("\n"),pair=rows[0].split(",");
  long on=Long.parseLong(pair[0]),off=Long.parseLong(pair[1]);
  LinearLayout intro=card(content);
  line(intro,"SCREEN TIME",13,Main.MINT);
  Expressive.weight(line(intro,time(on)+" on",31,Main.WHITE),760);
  bar(ui,intro,on/(double)(on+off),Main.MINT,Main.OK);
  LinearLayout legend=new LinearLayout(ui);intro.addView(legend);
  line(legend,"On  "+time(on)+"     ",15,Main.MINT);
  line(legend,"Off  "+time(off),15,Main.OK);
  LinearLayout summary=column();card(content).addView(summary);ui.fill(summary,split[0],false);
  LinearLayout apps=card(content);
  Expressive.weight(line(apps,"App usage",21,Main.WHITE),680);
  line(apps,"Estimated mAh during this measurement. Bars are relative to the top app. Only increases with comparable samples are shown. Tap an app for details.",14,Main.SOFT);
  if(rows.length==1)line(apps,"No comparable app increase yet. Try a longer measurement.",15,Main.MINT);
  else addApps(apps,rows,1);
 }
 private void addApps(LinearLayout into,String[] rows,int start){
  addApps(ui,into,rows,start,10);
 }
 static void addApps(Main ui,LinearLayout into,String[] rows,int start,int count){
  double max=Double.parseDouble(rows[1].split("[|]")[1]);
  int end=Math.min(start+count,rows.length);
  for(int i=start;i<end;i++){
   String[] parts=rows[i].split("[|]");double energy=Double.parseDouble(parts[1]);
   LinearLayout block=new LinearLayout(ui);block.setOrientation(1);block.setPadding(0,ui.dp(11),0,ui.dp(11));into.addView(block);
   LinearLayout row=new LinearLayout(ui);row.setGravity(Gravity.CENTER_VERTICAL);
   String name=ui.appName(parts[0]);
   TextView app=ui.tv(name,16,Main.WHITE);app.setMaxLines(2);row.addView(app,new LinearLayout.LayoutParams(0,-2,1));
   row.addView(ui.tv(mah(energy),15,Main.MINT));block.addView(row);
   row.setPadding(0,0,0,ui.dp(8));bar(ui,block,energy/max,Main.MINT,Main.ACTIVE);
   block.setOnClickListener(v->{
    StringBuilder text=new StringBuilder(parts[0]+"\n\nTotal   "+mah(energy));
    String[] labels={"Foreground","Background","Foreground service"};
    for(int j=0;j<3;j++)text.append("\n\n").append(labels[j]).append("\n")
      .append(time(Long.parseLong(parts[3+j*2]))).append("   ·   ").append(mah(Double.parseDouble(parts[2+j*2])));
    text.append("\n\nAndroid estimates by UID. Process states may overlap and do not account for all energy.");
    new AlertDialog.Builder(ui).setTitle(name).setMessage(text).setPositiveButton("Close",null).show();
   });
  }
  if(end<rows.length){
   Button more=ui.makeButton("Show more");into.addView(more);
   more.setOnClickListener(v->{into.removeView(v);addApps(ui,into,rows,end,10);});
  }
 }
 static void openHistory(Main a){new Insights(a,"FCM · Last 24 hours").load(false);}
 private void load(boolean clear){
  body.removeAllViews();line(body,"Reading events…",16,Main.SOFT);
  new Thread(()->{
   FcmHistory history=new FcmHistory();boolean live=false;
   try{
    if(Bridge.peek(ui,15,"0|").startsWith("1|")){
     String s=Bridge.execute(ui,30,clear?"clear":"read");
     if(s.startsWith("history=")){
      history.restore(s,System.currentTimeMillis());live=true;Bridge.keepFcm(ui);
     }
    }
   }catch(Exception ignored){}
   if(!live)history.restore(Bridge.prefs(ui).getString("fcmState",""),System.currentTimeMillis());
   boolean current=live;
   ui.runOnUiThread(()->{if(dialog.isShowing()&&!ui.isDestroyed())events(history,current);});
  },"Hyperfix-history").start();
 }
 private void events(FcmHistory history,boolean current){
  body.removeAllViews();
  List<FcmHistory.Entry> all=history.latest(),filtered=new ArrayList<>();
  Map<String,String> labels=new HashMap<>();
  for(FcmHistory.Entry e:all)if(!e.pkg.isEmpty())labels.computeIfAbsent(e.pkg,ui::appName);
  List<String> keys=new ArrayList<>(labels.keySet());keys.sort(Comparator.comparing(labels::get,String.CASE_INSENSITIVE_ORDER));
  List<String> choices=new ArrayList<>(Arrays.asList("All events","Failures","Network and Doze"));
  for(String key:keys)choices.add(labels.get(key));
  line(body,history.morning(),14,Main.MINT);
  line(body,(current?"":"Saved snapshot. ")+(history.limited()?"Only recent events fit. ":"")+"A broadcast confirms a handoff to the app. It does not confirm a visible notification.",13,Main.SOFT);
  LinearLayout actions=new LinearLayout(ui);body.addView(actions);
  Button filter=ui.makeButton("All events");actions.addView(filter,new LinearLayout.LayoutParams(0,-2,1));
  Button reload=ui.makeButton("Refresh");actions.addView(reload);reload.setOnClickListener(v->load(false));
  Button clear=ui.makeButton("Clear");actions.addView(clear);clear.setEnabled(current);
  clear.setOnClickListener(v->new AlertDialog.Builder(ui).setTitle("Clear local history?").setMessage("Counters and protection settings stay unchanged.")
   .setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->load(true)).show());
  TextView count=line(body,"",14,Main.MINT);
  ListView list=new ListView(ui);body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  SimpleDateFormat date=new SimpleDateFormat("dd MMM  HH:mm:ss",Locale.UK);
  BaseAdapter adapter=new BaseAdapter(){
   public int getCount(){return filtered.size();}
   public Object getItem(int i){return filtered.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View view,ViewGroup parent){
    LinearLayout l=(LinearLayout)view;
    if(l==null){l=column();line(l,"",15,Main.SOFT);line(l,"",16,Main.WHITE);l.setPadding(dp(6),dp(4),dp(6),dp(4));}
    FcmHistory.Entry e=filtered.get(i);
    ((TextView)l.getChildAt(0)).setText(date.format(new Date(e.at))+(e.pkg.isEmpty()?"":"   ·   "+labels.get(e.pkg)));
    TextView title=(TextView)l.getChildAt(1);title.setText(e.kind.label);
    title.setTextColor(failure(e)?Main.WARN:e.kind==FcmHistory.Kind.SENT?Main.OK:Main.WHITE);
    return l;
   }
  };
  list.setAdapter(adapter);
  java.util.function.IntConsumer select=n->{
   filtered.clear();int failed=0,sent=0,received=0;
   for(FcmHistory.Entry e:all){
    boolean context=e.pkg.isEmpty()&&!failure(e);
    if((n==1&&!failure(e))||(n==2&&!context)||(n>=3&&!context&&!e.pkg.equals(keys.get(n-3))))continue;
    filtered.add(e);
    if(failure(e))failed++;
    if(e.kind==FcmHistory.Kind.SENT)sent++;
    if(e.kind==FcmHistory.Kind.RECEIVED)received++;
   }
   filter.setText(choices.get(n));count.setText(filtered.isEmpty()?"No events recorded.":n==1?failed+" failed attempts":n==2?filtered.size()+" events":
     received+" received   ·   "+sent+" handed off   ·   "+failed+" failed attempts");
   adapter.notifyDataSetChanged();list.setSelection(0);
  };
  filter.setMaxLines(1);filter.setEllipsize(android.text.TextUtils.TruncateAt.END);
  filter.setOnClickListener(v->new AlertDialog.Builder(ui).setTitle("Filter events").setItems(choices.toArray(new String[0]),(d,n)->select.accept(n)).show());
  select.accept(0);
 }
 private static boolean failure(FcmHistory.Entry e){return e.kind==FcmHistory.Kind.UNVERIFIED||e.kind==FcmHistory.Kind.FAILED||e.kind==FcmHistory.Kind.STOPPED;}
}
