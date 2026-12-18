package app.hyperfix.android;

import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.Date;
import static app.hyperfix.android.SessionStats.*;

// Only the foreground Battery page requests snapshots. No writes or charge-cycle commands.
final class LiveBattery {
 private final Main ui;
 private final SharedPreferences prefs;
 private final View card;
 private final LinearLayout details,summary;
 private final TextView status;
 private final Button refresh;
 private final TextView[] tabs=new TextView[4];
 private String baseline="",updated="";
 private boolean visible,busy;
 private long next;
 private int selected,generation;
 private Live data;

 LiveBattery(Main a,LinearLayout box,View card){
  ui=a;this.card=card;prefs=Bridge.prefs(a);
  LinearLayout header=row(box);
  status=label(header,"",13,Main.OK);weight(status);
  refresh=a.makeButton("Refresh");refresh.setTextSize(14);header.addView(refresh);
  refresh.setOnClickListener(v->{next=0;tick(visible);});
  summary=column(box);
  HorizontalScrollView strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);
  box.addView(strip);
  LinearLayout nav=new LinearLayout(a);strip.addView(nav);
  String[] names={"Overview","Display","Standby","Apps"};
  for(int i=0;i<tabs.length;i++){
   int index=i;
   TextView t=tabs[i]=label(nav,names[i],14,Main.WHITE);
   t.setGravity(Gravity.CENTER);t.setMinHeight(a.dp(46));
   t.setPadding(a.dp(12),0,a.dp(12),0);
   t.setOnClickListener(v->{selected=index;renderDetails();});
  }
  details=column(box);
  sessionChanged();
 }
 private LinearLayout row(LinearLayout parent){
  LinearLayout r=new LinearLayout(ui);r.setGravity(Gravity.CENTER_VERTICAL);parent.addView(r);return r;
 }
 private LinearLayout column(LinearLayout parent){
  LinearLayout c=new LinearLayout(ui);c.setOrientation(1);parent.addView(c);return c;
 }
 private void weight(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 private TextView label(LinearLayout p,String text,int size,int color){
  TextView t=ui.tv(text,size,color);t.setPadding(0,ui.dp(5),0,ui.dp(5));p.addView(t);return t;
 }
 void sessionChanged(){
  String start=prefs.getString(ChargeCycle.START,"");
  card.setVisibility(start.isEmpty()?View.GONE:View.VISIBLE);
  if(start.equals(baseline))return;
  baseline=start;generation++;next=0;data=null;updated="";selected=0;
  summary.removeAllViews();renderDetails();status.setText("Waiting for a reading…");
 }
 void tick(boolean active){
  if(visible!=active){visible=active;generation++;if(!active)return;}
  if(!visible||baseline.isEmpty()||busy||SystemClock.elapsedRealtime()<next)return;
  busy=true;refresh.setEnabled(false);status.setText("Updating…");
  int token=generation;String start=baseline;
  new Thread(()->{
   Live snapshot=null;
   String message="Check Shizuku access. Your measurement is unchanged.";
   try{
    String value=Bridge.execute(ui.getApplicationContext(),10);
    if(value.startsWith("S|")){
     snapshot=preview(start,value);
     message="No comparable sample yet. Check for a reboot or charging.";
    }else if(value.startsWith("Unplug"))message="Waiting for battery power.";
   }catch(Exception ignored){}
   Live result=snapshot;String error=message;
   ui.h.post(()->{
    busy=false;
    if(ui.isDestroyed())return;
    refresh.setEnabled(true);
    if(!visible||token!=generation||!start.equals(prefs.getString(ChargeCycle.START,"")))return;
    next=SystemClock.elapsedRealtime()+30000;
    if(result==null){
     status.setTextColor(Main.WARN);status.setText(error+(data==null?"":" Last update "+updated));return;
    }
    data=result;updated=android.text.format.DateFormat.format("HH:mm:ss",new Date()).toString();
    status.setTextColor(Main.OK);status.setText("Live  ·  "+updated+"\nEvery 30 seconds");
    renderSummary();renderDetails();
   });
  },"Hyperfix-battery-preview").start();
 }
 private void metric(LinearLayout parent,String name,String value,int color){
  LinearLayout c=column(parent);weight(c);
  label(c,name,13,Main.SOFT);Expressive.weight(label(c,value,18,color),660);
 }
 private void renderSummary(){
  summary.removeAllViews();
  label(summary,"Since "+data.started,14,Main.SOFT);
  LinearLayout hero=row(summary);
  TextView t=label(hero,data.from+"% → "+data.to+"%",27,Main.WHITE);
  Expressive.weight(t,740);weight(t);label(hero,time(data.duration),16,Main.MINT);
  LinearLayout screen=row(summary);
  metric(screen,"Screen on",time(data.on),Main.MINT);
  metric(screen,"Screen off",time(data.off),Main.OK);
  Insights.bar(ui,summary,data.on/(double)data.duration,Main.MINT,Main.OK);
  LinearLayout energy=row(summary);
  metric(energy,"Drain",data.total,Main.WHITE);metric(energy,"Average",data.rate,Main.WHITE);
  label(summary,"Battery temperature  ·  "+data.temperature,14,Main.SOFT);
  summary.setPadding(0,0,0,ui.dp(10));
 }
 private void renderDetails(){
  details.setTag(null);details.removeAllViews();
  for(int i=0;i<tabs.length;i++){
   boolean on=selected==i;TextView t=tabs[i];t.setSelected(on);
   t.setBackground(Expressive.ripple(Expressive.shape(on?Main.ACTIVE:Main.CARD,ui.dp(24),ui.dp(24))));
   t.setTextColor(on?Main.WHITE:Main.SOFT);
  }
  if(data==null)return;
  if(selected==3){
   label(details,data.apps.length==1?"No app estimates yet.":"Estimated use by app · Tap for details",14,Main.SOFT);
   if(data.apps.length>1)Insights.addApps(ui,details,data.apps,1,10);
  }else if(selected==0){
   if(data.duration<900000||data.from==data.to)label(details,"Early readings may be rounded.",14,Main.WARN);
   for(String line:data.overview.split("\n"))if(line.startsWith("Charge counter"))label(details,line,14,Main.SOFT);
   if(data.apps.length>1){
    label(details,"Highest consumption",16,Main.MINT);
    String[] top=java.util.Arrays.copyOf(data.apps,Math.min(4,data.apps.length));
    Insights.addApps(ui,details,top,1,3);
   }
  }else ui.fill(details,selected==1?data.display:data.standby,false);
 }
}
