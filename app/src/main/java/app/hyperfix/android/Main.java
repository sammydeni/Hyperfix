package app.hyperfix.android;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.drawable.GradientDrawable;
import rikka.shizuku.Shizuku;

public class Main extends Activity {
 boolean loading;
 static final int MINT=Expressive.LILAC,WHITE=0xfff6f2ff,SOFT=0xffcbc5d7,CARD=0xff24232d,BG=0xff121118,ACTIVE=0xff453761;
 private Expressive.Mark mark;
 private GradientDrawable previousTile;
 private int groupIndex=-1;
 private static final int NAV_SPACE=104;
 private FrameLayout content;
 private LinearLayout navigation;
 private final java.util.List<ScrollView> pages=new java.util.ArrayList<>();
 private final java.util.List<View[]> tabs=new java.util.ArrayList<>();
 private int tab;
 // A destination: large title, then cards added with section().
 LinearLayout page(String title,String subtitle){
  ScrollView sv=new ScrollView(this);sv.setVisibility(8);
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(14),dp(16),dp(NAV_SPACE));sv.addView(l);
  content.addView(sv,new FrameLayout.LayoutParams(-1,-1));pages.add(sv);
  root=l;box=l;
  if(pages.size()==1){
   LinearLayout banner=new LinearLayout(this);banner.setGravity(android.view.Gravity.CENTER_VERTICAL);
   banner.setPadding(dp(22),dp(18),dp(14),dp(18));banner.setBackground(Expressive.shape(MINT,dp(34),dp(34)));
   LinearLayout words=new LinearLayout(this);words.setOrientation(1);
   TextView brand=tv("Hyperfix",37,Expressive.INK);Expressive.weight(brand,760);brand.setLetterSpacing(-.045f);
   brand.setAccessibilityHeading(true);words.addView(brand);
   summary=tv("Checking services…",15,Expressive.INK);Expressive.weight(summary,520);summary.setPadding(0,dp(5),0,0);words.addView(summary);
   banner.addView(words,new LinearLayout.LayoutParams(0,-2,1));
   mark=new Expressive.Mark(this);banner.addView(mark,new LinearLayout.LayoutParams(dp(84),dp(84)));
   l.addView(banner,new LinearLayout.LayoutParams(-1,-2));
  }else{
   int index=pages.size()-1;
   LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);
   header.setPadding(dp(6),dp(8),dp(4),dp(14));
   TextView heading=tv(title,34,WHITE);Expressive.weight(heading,700);heading.setLetterSpacing(-.035f);
   heading.setAccessibilityHeading(true);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
   String[] icons={"nav_dashboard","nav_key","nav_bell","nav_palette","nav_tools"};
   ImageView stamp=new ImageView(this);
   stamp.setImageResource(getResources().getIdentifier(icons[index],"drawable",getPackageName()));
   stamp.setImageTintList(android.content.res.ColorStateList.valueOf(Expressive.INK));
   stamp.setPadding(dp(10),dp(10),dp(10),dp(10));
   stamp.setBackground(Expressive.shape(Expressive.ACCENTS[index],dp(22),dp(22)));
   if(getResources().getConfiguration().fontScale<=1.1f && getResources().getConfiguration().screenWidthDp>=360)
    header.addView(stamp,new LinearLayout.LayoutParams(dp(44),dp(44)));
   l.addView(header,new LinearLayout.LayoutParams(-1,-2));
  }
  if(subtitle!=null)label(subtitle,14,SOFT).setPadding(dp(6),0,0,dp(8));
  return l;
 }
 void navItem(LinearLayout nav,int i,String text,String icon){
  LinearLayout item=new LinearLayout(this);item.setGravity(android.view.Gravity.CENTER);
  ImageView img=new ImageView(this);
  img.setImageResource(getResources().getIdentifier(icon,"drawable",getPackageName()));
  item.addView(img,new LinearLayout.LayoutParams(dp(23),dp(23)));
  String[] names={"Home","Buttons","Alerts","Style","Tools"};
  TextView label=tv(names[i],14,Expressive.INK);Expressive.weight(label,680);
  label.setPadding(dp(6),0,0,0);label.setSingleLine(true);label.setEllipsize(android.text.TextUtils.TruncateAt.END);
  label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  item.addView(label,new LinearLayout.LayoutParams(-2,-2));
  item.setContentDescription(text);item.setFocusable(true);item.setTooltipText(text);
  item.setOnClickListener(v->{if(tab==i)pages.get(i).smoothScrollTo(0,0);else select(i);});
  nav.addView(item,new LinearLayout.LayoutParams(0,dp(52),1));
  tabs.add(new View[]{item,img,label});
 }
 void select(int i){
  int old=tab;
  tab=Math.max(0,Math.min(i,pages.size()-1));
  LinearLayout body=(LinearLayout)pages.get(tab).getChildAt(0);
  if(body.getPaddingBottom()!=dp(NAV_SPACE))body.setPadding(body.getPaddingLeft(),body.getPaddingTop(),body.getPaddingRight(),dp(NAV_SPACE));
  boolean animate=content.isLaidOut() && old!=tab && android.animation.ValueAnimator.areAnimatorsEnabled();
  if(animate){
   android.transition.ChangeBounds slide=new android.transition.ChangeBounds();
   slide.setDuration(240);slide.setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f));
   android.transition.TransitionManager.beginDelayedTransition(navigation,slide);
  }
  for(int n=0;n<pages.size();n++){
   boolean on=n==tab;
   ScrollView page=pages.get(n);page.animate().cancel();page.setVisibility(on?0:8);
   page.setAlpha(1);page.setTranslationY(0);
   View[] t=tabs.get(n);
   t[0].setSelected(on);
   int accent=Expressive.ACCENTS[n];
   t[0].setBackground(Expressive.ripple(Expressive.shape(on?accent:0,dp(30),dp(30))));
   ((ImageView)t[1]).setImageTintList(android.content.res.ColorStateList.valueOf(on?Expressive.INK:SOFT));
   android.content.res.Configuration config=getResources().getConfiguration();
   boolean wide=config.screenWidthDp>=344 && config.screenWidthDp>=330*config.fontScale;
   t[2].setVisibility(on && wide?View.VISIBLE:View.GONE);
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)t[0].getLayoutParams();
   lp.weight=on && wide?2.16f:1f;t[0].setLayoutParams(lp);
   if(on && animate){
    page.setTranslationY(dp(10));page.setAlpha(.45f);
    page.animate().translationY(0).alpha(1).setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator(2)).start();
    t[1].setScaleX(.72f);t[1].setScaleY(.72f);
    t[1].animate().scaleX(1).scaleY(1).setDuration(330).setInterpolator(new android.view.animation.OvershootInterpolator(2)).start();
   }
  }
  // The colours are read only when the page is opened, so other pages never start the worker for them.
  if(tab==3 && monetRaw==null && monetState!=null)readMonet(null);
 }
 // box is where label() and button() add views: the body of the current section.
 LinearLayout root,box; TextView resumed,summary; Handler h=new Handler(Looper.getMainLooper());
 // Material-style card.
 LinearLayout section(String title,boolean open){
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);
  GradientDrawable bg=new GradientDrawable();bg.setColor(CARD);bg.setCornerRadius(dp(28));card.setBackground(bg);
  card.setPadding(dp(18),dp(8),dp(18),dp(12));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));root.addView(card,lp);
  lastCard=card;
  TextView head=new TextView(this);head.setTextSize(21);Expressive.weight(head,650);head.setAccessibilityHeading(true);head.setMinHeight(dp(48));head.setGravity(android.view.Gravity.CENTER_VERTICAL);head.setTextColor(WHITE);head.setPadding(0,dp(10),0,dp(6));
  card.addView(head);
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);card.addView(body);
  // Open cards are plain; a closed card (secondary tools) folds open on tap.
  if(open)head.setText(title);
  else{
   body.setVisibility(8);
   Runnable caption=()->head.setText((body.getVisibility()==0?"▾   ":"▸   ")+title);
   caption.run();
   head.setOnClickListener(v->{body.setVisibility(body.getVisibility()==0?8:0);caption.run();});
  }
  box=body;
  return body;
 }
 // Home: one card per service, with its state; a tap opens the page or the controls.
 static final int OK=Expressive.MINT,WARN=0xffffd18a,ERR=0xffffa69e,OFF=0xffaea8bd;
 final class Tile {
  final TextView state,detail;
  Tile(TextView state,TextView detail){this.state=state;this.detail=detail;}
  int level;
  void set(int color,String status,String info){
   level=color;
   String s=status;
   if(!s.contentEquals(state.getText()))state.setText(s);
   if(state.getCurrentTextColor()!=color)state.setTextColor(color);
   if(info==null)info="";
   if(!info.contentEquals(detail.getText()))detail.setText(info);
   detail.setVisibility(info.isEmpty()?8:0);
  }
 }
 private View lastCard,cardKey,cardFcm,cardColors,cardShots;
 private ShotPanel shots;
 private Switch offSwitch,offFull;
 private TextView offStatus,autoApps,tileRow;
 private PushPanel push;
 private View fade;
 // Pages opened from a row, on top of the five main ones. Back closes them one at a time.
 private static final class Sub{String title;Runnable build;ScrollView view;}
 private final java.util.ArrayDeque<Sub> subs=new java.util.ArrayDeque<>();
 void open(String title,Runnable build){
  Sub s=new Sub();s.title=title;s.build=build;
  if(!subs.isEmpty())subs.peek().view.setVisibility(View.GONE);
  subs.push(s);draw(s);chrome();
 }
 private void draw(Sub s){
  ScrollView sv=s.view=new ScrollView(this);sv.setBackgroundColor(BG);sv.setClickable(true);
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(14),dp(16),dp(32));sv.addView(l);
  LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);header.setPadding(0,dp(8),dp(4),dp(10));
  ImageView back=new ImageView(this);
  back.setImageResource(getResources().getIdentifier("ic_chevron","drawable",getPackageName()));
  back.setImageTintList(android.content.res.ColorStateList.valueOf(WHITE));back.setRotation(180);
  back.setPadding(dp(12),dp(12),dp(12),dp(12));back.setContentDescription("Back");back.setOnClickListener(v->back());
  header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
  TextView heading=tv(s.title,27,WHITE);Expressive.weight(heading,700);heading.setAccessibilityHeading(true);
  header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  l.addView(header,new LinearLayout.LayoutParams(-1,-2));
  root=l;box=l;
  content.addView(sv,new FrameLayout.LayoutParams(-1,-1));
  s.build.run();
 }
 // Builds the open page again after a change, at the same place.
 void redraw(){
  Sub s=subs.peek();
  if(s==null)return;
  int y=s.view.getScrollY();
  content.removeView(s.view);draw(s);
  ScrollView v=s.view;
  for(int ms:new int[]{0,300})v.postDelayed(()->{if(v.getScrollY()==0)v.scrollTo(0,y);},ms);
 }
 private boolean back(){
  if(subs.isEmpty())return false;
  android.view.inputmethod.InputMethodManager keyboard=getSystemService(android.view.inputmethod.InputMethodManager.class);
  keyboard.hideSoftInputFromWindow(content.getWindowToken(),0);
  content.removeView(subs.pop().view);
  if(!subs.isEmpty())subs.peek().view.setVisibility(View.VISIBLE);
  chrome();push.refresh();refreshTiles();
  return true;
 }
 private void chrome(){
  int v=subs.isEmpty()?View.VISIBLE:View.GONE;
  navigation.setVisibility(v);fade.setVisibility(v);pages.get(tab).setVisibility(v);
 }
 @Override public void onBackPressed(){if(!back())super.onBackPressed();}
 // Reads in the background, then adds the result to the page if it is still the open one.
 <T> void load(java.util.concurrent.Callable<T> task,java.util.function.Consumer<T> show){
  View page=subs.isEmpty()?null:subs.peek().view;
  LinearLayout into=box,base=root;
  TextView wait=label("Loading…",14,SOFT);
  new Thread(()->{
   T v=null;
   try{v=task.call();}catch(Exception ignored){}
   T value=v;
   h.post(()->{
    if(isDestroyed()||subs.isEmpty()||subs.peek().view!=page)return;
    into.removeView(wait);box=into;root=base;
    if(value==null)label("Could not read this. Check Shizuku, go back and try again.",14,WARN);
    else show.accept(value);
   });
  },"Hyperfix-load").start();
 }
 // Search field for the rows put in the returned map (view, name).
 java.util.Map<View,String> filter(){
  java.util.Map<View,String> rows=new java.util.LinkedHashMap<>();
  EditText e=new EditText(this);e.setHint("Search");e.setSingleLine(true);e.setTextColor(WHITE);e.setHintTextColor(SOFT);e.setTextSize(16);
  e.setBackground(Expressive.shape(0xff302f3a,dp(24),dp(24)));e.setPadding(dp(18),dp(12),dp(18),dp(12));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(6));box.addView(e,lp);
  e.addTextChangedListener(new android.text.TextWatcher(){
   @Override public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   @Override public void onTextChanged(CharSequence s,int a,int b,int c){
    String q=s.toString().trim().toLowerCase(java.util.Locale.ROOT);
    rows.forEach((v,name)->v.setVisibility(name.toLowerCase(java.util.Locale.ROOT).contains(q)?View.VISIBLE:View.GONE));
   }
   @Override public void afterTextChanged(android.text.Editable s){}
  });
  return rows;
 }
 // Opens a page from Home on the card of that service: the first card of a page keeps the title in view.
 // A short page gets just enough bottom space for the card to reach the top; the space goes when the page is chosen again.
 void show(int page,View card){
  select(page);
  ScrollView sv=pages.get(page);
  LinearLayout l=(LinearLayout)sv.getChildAt(0);
  boolean first=card==null || l.indexOfChild(card)<=1;
  afterLayout(sv,()->{
   int y=first?0:Math.max(0,card.getTop()-dp(8));
   View end=l.getChildAt(l.getChildCount()-1);
   int pad=Math.max(dp(NAV_SPACE),y+sv.getHeight()-end.getBottom()-dp(8));
   if(pad==l.getPaddingBottom()){sv.smoothScrollTo(0,y);return;}
   l.setPadding(l.getPaddingLeft(),l.getPaddingTop(),l.getPaddingRight(),pad);
   afterLayout(sv,()->sv.smoothScrollTo(0,y));
  });
 }
 void afterLayout(View v,Runnable r){
  v.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener(){
   @Override public void onGlobalLayout(){v.getViewTreeObserver().removeOnGlobalLayoutListener(this);v.post(r);}
  });
  v.requestLayout();
 }
 private Tile tPower,tShizuku,tKeeper,tKey,tFcm,tWall,tShots;
 void group(String title){
  previousTile=null;groupIndex++;box=root;
  TextView g=label(title,18,Expressive.ACCENTS[groupIndex]);
  Expressive.weight(g,650);g.setAccessibilityHeading(true);g.setPadding(dp(10),dp(20),0,dp(8));
 }
 Tile tile(String icon,String title,Runnable open){
  LinearLayout card=new LinearLayout(this);card.setOrientation(0);card.setGravity(android.view.Gravity.CENTER_VERTICAL);
  int outer=dp(27),inner=dp(7);
  if(previousTile!=null){
   float[] radii=previousTile.getCornerRadii();
   java.util.Arrays.fill(radii,4,8,inner);previousTile.setCornerRadii(radii);
  }
  previousTile=Expressive.shape(CARD,previousTile==null?outer:inner,outer);
  card.setBackground(Expressive.ripple(previousTile));
  card.setPadding(dp(14),dp(11),dp(12),dp(11));
  card.setClickable(true);card.setOnClickListener(v->open.run());
  FrameLayout badge=new FrameLayout(this);
  int tint=Expressive.ACCENTS[groupIndex];
  int radius=groupIndex==1?dp(14):dp(23);
  badge.setBackground(Expressive.shape((tint&0x00ffffff)|0x2b000000,radius,radius));
  ImageView img=new ImageView(this);
  img.setImageResource(getResources().getIdentifier(icon,"drawable",getPackageName()));
  img.setImageTintList(android.content.res.ColorStateList.valueOf(tint));
  badge.addView(img,new FrameLayout.LayoutParams(dp(22),dp(22),android.view.Gravity.CENTER));
  card.addView(badge,new LinearLayout.LayoutParams(dp(40),dp(40)));
  LinearLayout text=new LinearLayout(this);text.setOrientation(1);text.setPadding(dp(14),0,dp(8),0);
  TextView name=new TextView(this);name.setText(title);name.setTextSize(16);Expressive.weight(name,610);name.setTextColor(WHITE);
  TextView state=new TextView(this);state.setTextSize(14);state.setPadding(0,dp(2),0,0);
  TextView detail=new TextView(this);detail.setTextSize(13);detail.setTextColor(SOFT);detail.setPadding(0,dp(2),0,0);detail.setMaxLines(2);
  text.addView(name);text.addView(state);text.addView(detail);
  card.addView(text,new LinearLayout.LayoutParams(0,-2,1));
  ImageView more=new ImageView(this);
  more.setImageResource(getResources().getIdentifier("ic_chevron","drawable",getPackageName()));
  more.setImageTintList(android.content.res.ColorStateList.valueOf(SOFT));
  card.addView(more,new LinearLayout.LayoutParams(dp(24),dp(24)));
  card.setFocusable(true);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(2),0,dp(2));root.addView(card,lp);
  Tile t=new Tile(state,detail);t.set(OFF,"Reading…",null);
  return t;
 }
 private void refreshTiles(){
  if(waitingSession!=null&&Bridge.running())waitingSession.dismiss();
  if(tShizuku==null)return;
  boolean running=false,ready=false;
  try{running=Bridge.running();ready=Bridge.ready();}catch(Exception ignored){}
  if(checking&&!ready)tShizuku.set(MINT,"Checking…",null);
  else if(!running)tShizuku.set(ERR,"Not running","Tap to open it.");
  else if(!ready)tShizuku.set(WARN,"Permission needed","Tap to authorise Hyperfix.");
  else if(Bridge.builtIn())tShizuku.set(OK,"Built-in service active","Hyperfix only · Tap to end session");
  else tShizuku.set(OK,"Running and authorised",null);
  boolean keep=Keeper.enabled(this);
  if(keep)tKeeper.set(OK,"On",null);
  else tKeeper.set(WARN,"Off","Tap to open the Accessibility settings.");
  if(getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()))tPower.set(OK,"No restrictions",null);
  else tPower.set(WARN,"Restricted","HyperOS may stop Hyperfix in the background. Tap to allow.");
  boolean paused=PausePanel.paused(this);
  if(paused&&!active)tKey.set(OFF,"Paused",null);
  else if(checking||unavailable)tKey.set(checking?MINT:WARN,checking?"Checking…":"Unavailable",null);
  else if(switching)tKey.set(MINT,"Updating…",null);
  else if(active)tKey.set(OK,"Listening",keySummary());
  else tKey.set(ready?OFF:ERR,"Stopped",activeStatus.startsWith("Continuous listening is off")?keySummary():activeStatus);
  if(paused&&!fcmActive)tFcm.set(OFF,"Paused",null);
  else if(checking||unavailable)tFcm.set(checking?MINT:WARN,checking?"Checking…":"Unavailable",null);
  else if(fcmSwitching)tFcm.set(MINT,"Updating…",null);
  else if(fcmActive){
   boolean observer=fcmText.contains("observer");
   String since=row(fcmText,"Running since"),checks=row(fcmText,"Checks");
   int n=FcmGuard.packages(Bridge.prefs(this).getString("unstop","")).size();
   String info=since==null?"":"Since "+since+(checks==null?"":" · "+checks+" checks");
   if(n>0)info+=(info.isEmpty()?"":" · ")+"wakes "+n+(n==1?" app":" apps");
   tFcm.set(observer?WARN:OK,observer?"Observing":"Running",info);
  }else tFcm.set(ready?OFF:ERR,"Stopped","Notifications depend on HyperOS rules alone.");
  int kept=(Walls.keep(this,false)?1:0)+(Walls.keep(this,true)?1:0);
  String walls=kept==0?null:kept==2?"Home and lock wallpapers kept":Walls.keep(this,false)?"Home wallpaper kept":"Lock wallpaper kept";
  if(DrmGuard.wanted(this)){
   tWall.set(DrmGuard.warning(this)?WARN:OK,"Theme protection",DrmGuard.state(this)+(walls==null?"":" · "+walls));
  }
  else if(walls!=null)tWall.set(OK,walls,null);
  else tWall.set(OFF,"Not kept",null);
  if(paused&&ShotPanel.wanted(this))tShots.set(OFF,"Paused",null);
  else if(checking)tShots.set(MINT,"Checking…",null);else shots.tile(tShots);
  refreshOff(paused);
  int warn=0;for(Tile t:new Tile[]{tShizuku,tKeeper,tPower,tKey,tFcm,tWall,tShots})if(t.level==ERR||t.level==WARN)warn++;
  boolean pending=switching || fcmSwitching || (!active && Bridge.prefs(this).getBoolean("wantKey",false))
    || (!fcmActive && Bridge.prefs(this).getBoolean("wantFcm",false));
  String head=paused?PausePanel.summary(this):checking?"Checking services…":warn>0?(warn==1?"1 service needs attention":warn+" services need attention"):
    pending?"Waiting for services…":active && fcmActive?"Everything is running":"No issues detected";
  mark.setWarning(warn>0);
  if(!head.contentEquals(summary.getText()))summary.setText(head);
 }
 private void refreshOff(boolean paused){
  String busy=OffSwitch.busy(),app=AutoStop.active(this),problem=OffSwitch.problem(this),text;
  if(busy.isEmpty()&&offSwitch.isChecked()==paused)offSwitch.setChecked(!paused);
  offSwitch.setEnabled(busy.isEmpty()&&!switching&&!fcmSwitching);
  boolean full=PlusControl.supported(this);
  if(!busy.isEmpty())text=busy;
  else if(!paused)text=problem.isEmpty()?"One switch for the AI key, FCM protection"+(OffSwitch.full(this)&&full?", screenshots, Shizuku+ and debugging.":" and screenshots."):problem;
  else if(!app.isEmpty())text=AutoStop.result(this).isEmpty()?"Off for "+AutoStop.label(this,app)+". Comes back after you leave it.":AutoStop.result(this);
  else text=!problem.isEmpty()?problem:PlusControl.offerResume(this)?"Off, with Shizuku+ and debugging. Stays off until you turn it on.":"Off. Stays off until you turn it on.";
  if(!text.contentEquals(offStatus.getText()))offStatus.setText(text);
  offStatus.setTextColor(busy.isEmpty()&&!problem.isEmpty()?WARN:SOFT);
  if(offFull.isChecked()!=(OffSwitch.full(this)&&full))offFull.setChecked(OffSwitch.full(this)&&full);
  offFull.setEnabled(full&&!paused&&busy.isEmpty());
  info(offFull,full?"Shizuku+ stops for every app. USB and Wireless debugging go off with it and come back together.":"Needs Shizuku+ with its automation plugin.");
  String apps=AutoPanel.summary(this);
  if(!apps.contentEquals(autoApps.getText()))autoApps.setText(apps);
  tileRow.setText(OffTile.added(this)?"Added":"Tap to add");
 }
 private void addTile(){
  if(Build.VERSION.SDK_INT<33){toast("Edit the Quick Settings panel and add Hyperfix");return;}
  getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,OffTile.class),"Hyperfix",
   android.graphics.drawable.Icon.createWithResource(this,getResources().getIdentifier("ic_tile","drawable",getPackageName())),getMainExecutor(),
   r->{
    if(r==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED||r==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)Bridge.prefs(this).edit().putBoolean("tileAdded",true).apply();
    else if(r>=1000)toast("Edit the Quick Settings panel and add Hyperfix");
    refreshTiles();
   });
 }
 private void manageShizuku(){
  boolean running=false,ready=false;
  try{running=Bridge.running();ready=Bridge.ready();}catch(Exception ignored){}
  if(Bridge.builtIn()){endSession();return;}
  boolean manager=SessionProvider.manager(this);
  if(running&&!ready){try{Shizuku.requestPermission(11);}catch(Exception e){toast("Authorise Hyperfix from Shizuku");}return;}
  if(manager){
   Intent i=getPackageManager().getLaunchIntentForPackage(PlusControl.MANAGER);
   if(i==null)toast("Shizuku not found");else startActivity(i);
   return;
  }
  boolean canOffer=!manager&&!running&&Build.VERSION.SDK_INT>=31;
  if(!canOffer){toast("Install Shizuku first");return;}
  offerSession();
 }
 private AlertDialog waitingSession;
 private void offerSession(){
  new AlertDialog.Builder(this).setTitle("Allow a built-in session?")
   .setMessage("Hyperfix can use shell privileges for its own features. It cannot grant access to other apps. Only continue with your own trusted computer.\n\nKeep the terminal open. Access ends when the Hyperfix process closes or you stop the session.")
   .setNegativeButton("Cancel",null).setPositiveButton("Allow once",(d,w)->{
    SessionProvider.approval.open(SystemClock.elapsedRealtime());
    waitingSession=new AlertDialog.Builder(this).setTitle("Waiting for your computer")
     .setMessage("Run bash scripts/local-service.sh Hyperfix.apk in the Hyperfix project within two minutes. Keep this window open.")
     .setNegativeButton("Cancel",null).create();
    AlertDialog current=waitingSession;
    Runnable expire=()->{if(waitingSession==current)current.dismiss();};
    current.setOnDismissListener(x->{
     h.removeCallbacks(expire);
     if(waitingSession==current){SessionProvider.approval.cancel();waitingSession=null;}
    });
    current.show();
    h.postDelayed(expire,SessionRules.LIMIT_MS);
   }).show();
 }
 private void endSession(){
  new AlertDialog.Builder(this).setTitle("Built-in service")
   .setMessage("Only Hyperfix has access. Ending this session stops its listeners and keeps your settings. Any active voice note will end.")
   .setNegativeButton("Close",null).setPositiveButton("End session",(d,w)->new Thread(()->{
    try{Bridge.endLocal(getApplicationContext());}
    catch(Exception e){runOnUiThread(()->toast("Check the session status."));}
   },"Hyperfix-stop").start()).show();
 }
 void manageKeeper(){
  startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
 }
 private void manageAutostart(){
  try{startActivity(new Intent().setClassName("com.miui.securitycenter","com.miui.permcenter.autostart.AutoStartManagementActivity"));}
  catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}
 }
 // Battery optimisation exemption: the system dialog asks the user; Settings as fallback.
 void managePower(){
  if(getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())){
   try{startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}catch(Exception ignored){}
   return;
  }
  try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,android.net.Uri.parse("package:"+getPackageName())));}
  catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}
 }
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 TextView label(String t,int size,int color){
  TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(6),0,dp(6));box.addView(v);return v;
 }

 // Structured status text. Layout: an optional headline (first line), ALL-CAPS headers,
 // "Label · value" rows (two leading spaces = sub-row) and plain notes.
 // The raw text stays in the tag, for copying.
 LinearLayout sheet(){
  LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(0,dp(4),0,dp(6));box.addView(l);return l;
 }
 static boolean header(String l){
  int upper=0;
  for(char c:l.toCharArray()){if(Character.isLowerCase(c))return false;if(Character.isUpperCase(c))upper++;}
  return upper>=3;
 }
 static String sheetText(LinearLayout s){return s.getTag()==null?"":s.getTag().toString();}
 void fill(LinearLayout into,String text,boolean headline){fill(into,text,headline,null);}
 void fill(LinearLayout into,String text,boolean headline,java.util.function.UnaryOperator<String> name){
  if(text.equals(into.getTag()))return;
  into.setTag(text);into.removeAllViews();
  boolean afterHeader=true;
  String[] lines=text.split("\n");
  for(int i=0;i<lines.length;i++){
   String raw=lines[i],l=raw.trim();
   if(l.isEmpty())continue;
   if(i==0 && headline){
    TextView t=tv(l,17,MINT);t.setPadding(0,dp(4),0,dp(2));into.addView(t);afterHeader=true;continue;
   }
   if(header(l)){
    TextView t=tv(l,12,MINT);t.setLetterSpacing(0.08f);t.setTypeface(null,android.graphics.Typeface.BOLD);
    t.setPadding(0,dp(16),0,dp(4));into.addView(t);afterHeader=true;continue;
   }
   if(raw.startsWith("  - ")){
    String item=l.substring(2);if(name!=null)item=name.apply(item);
    TextView t=tv("•  "+item,14,WHITE);t.setPadding(dp(14),dp(3),0,dp(3));into.addView(t);continue;
   }
   int at=l.indexOf(" · ");
   if(at>0 && at<=48){
    boolean sub=raw.startsWith("  ");
    String key=l.substring(0,at),value=l.substring(at+3);
    if(name!=null)key=name.apply(key);
    if(!afterHeader && !sub){View d=new View(this);d.setBackgroundColor(0x24cbc5d7);into.addView(d,new LinearLayout.LayoutParams(-1,1));}
    LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(sub?dp(14):0,sub?0:dp(7),0,dp(7));
    TextView k=tv(key,sub?13:15,SOFT),v=tv(value,sub?13:15,tone(value));
    // The value is measured first and may take up to 55% of the screen; the label wraps in the rest.
    v.setGravity(android.view.Gravity.END);v.setPadding(dp(12),0,0,0);
    v.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels*0.55f));
    row.addView(k,new LinearLayout.LayoutParams(0,-2,1f));
    row.addView(v,new LinearLayout.LayoutParams(-2,-2));
    into.addView(row);afterHeader=false;continue;
   }
   TextView n=tv(l,13,SOFT);n.setPadding(0,dp(8),0,dp(4));into.addView(n);afterHeader=true;
  }
 }
 // Value of the first "Label · value" row with this label, or null.
 static String row(String text,String label){
  for(String l:text.split("\n"))if(l.trim().startsWith(label+" · "))return l.trim().substring(label.length()+3);
  return null;
 }
 // The worker (uid 2000) knows only package names: show the app label when there is one.
 String appName(String key){
  if(!key.matches("[a-zA-Z0-9_]+(?:[.][a-zA-Z0-9_]+)+"))return key;
  try{android.content.pm.PackageManager pm=getPackageManager();return pm.getApplicationLabel(pm.getApplicationInfo(key,0)).toString();}
  catch(Exception e){return key;}
 }
 // KeyReader: "Continuous · 5 · Single · Circle to Search opened."
 static String keyText(String s){
  if(s.equals("Continuous listening on.")||s.equals("Continuous listening is off."))return "";
  String[] p=s.split(" · ",3);
  if(p.length==3 && (p[0].equals("Continuous")||p[0].equals("Test running")) && p[1].matches("[0-9]+"))
  {
   String last=p[2].replaceFirst("^Single · ","1×  ").replaceFirst("^Double · ","2×  ").replaceFirst("^Long · ","Hold  ").replaceFirst("[.]$","");
   return (p[0].equals("Continuous")?"":"Test running\n")+"Presses handled · "+p[1]+"\nLast press · "+last;
  }
  return s;
 }
 // FcmGuard.describe: a few rows on the main card, every section in the details card.
 static String fcmSummary(String t){
  String head=t.split("\n",2)[0];
  if(!head.startsWith("FCM protection running · "))return head.equals("FCM protection is off.")||head.equals("FCM protection is off")?"":head;
  StringBuilder o=new StringBuilder("Mode · ").append(head.substring(25).replace(" mode",""));
  for(String k:new String[]{"Running since","Checks"}){String v=row(t,k);if(v!=null)o.append("\n").append(k).append(" · ").append(v);}
  return o.toString();
 }
 static String fcmDetail(String t){
  String[] p=t.split("\n",2);
  if(p.length<2)return "No statistics yet: they start with FCM protection.";
  // The main card already shows the status rows.
  StringBuilder o=new StringBuilder();
  for(String l:p[1].split("\n")){
   String x=l.trim();
   if(x.equals("STATUS")||x.startsWith("Running since · ")||x.startsWith("Checks · ")||x.startsWith("Checks run only"))continue;
   o.append(l).append('\n');
  }
  return o.toString().trim();
 }
 static void say(TextView v,String t){v.setText(t);v.setVisibility(t.isEmpty()?View.GONE:View.VISIBLE);}
 TextView tv(String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);return v;}
 // Highlights only clear good or bad states; numbers stay neutral.
 static int tone(String v){
  String s=v.toLowerCase(java.util.Locale.UK);
  if(s.startsWith("missing")||s.startsWith("gms missing")||s.startsWith("none")||(s.startsWith("not ")&&!s.startsWith("not installed"))||s.contains("unreadable")||s.startsWith("disconnected")||s.startsWith("unknown"))return WARN;
  if(s.startsWith("present")||s.startsWith("gms present")||s.startsWith("established")||s.startsWith("connected")||s.startsWith("running")||s.startsWith("enabled"))return OK;
  return WHITE;
 }
 Button button(String text,Runnable action){
  Button b=button(text);
  b.setOnClickListener(v->action.run());
  return b;
 }
 Button button(String text){
  Button b=makeButton(text);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(5));box.addView(b,lp);
  return b;
 }
 Button makeButton(String text){
  int[][] states={{-android.R.attr.state_enabled},{}};
  Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(16);
  b.setTextColor(new android.content.res.ColorStateList(states,new int[]{OFF,Expressive.INK}));
  GradientDrawable bg=new GradientDrawable();bg.setColor(new android.content.res.ColorStateList(states,new int[]{0xff383442,MINT}));bg.setCornerRadius(dp(28));b.setBackground(Expressive.ripple(bg));Expressive.weight(b,620);b.setPadding(dp(12),dp(10),dp(12),dp(10));
  b.setMinHeight(dp(50));b.setMinimumHeight(dp(50));
  return b;
 }
 // Related actions side by side; a hidden button leaves its space to the others.
 Button[] buttons(String... texts){
  LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);
  Button[] out=new Button[texts.length];
  for(int i=0;i<texts.length;i++){
   out[i]=makeButton(texts[i]);out[i].setTextSize(15);
   if(i>0){
    int[][] states={{-android.R.attr.state_enabled},{}};
    out[i].setTextColor(new android.content.res.ColorStateList(states,new int[]{OFF,0xffe6d9ff}));
    GradientDrawable tonal=Expressive.shape(ACTIVE,dp(28),dp(28));
    tonal.setColor(new android.content.res.ColorStateList(states,new int[]{0xff383442,ACTIVE}));
    out[i].setBackground(Expressive.ripple(tonal));
   }
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
   lp.setMargins(i==0?0:dp(4),0,i==texts.length-1?0:dp(4),0);
   r.addView(out[i],lp);
  }
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(5));box.addView(r,lp);
  return out;
 }
 // Main on/off switch of a service: the switch shows the wanted state, the rows below the real one.
 Switch master(String title,Runnable flip){
  Switch sw=new Switch(this);Expressive.style(sw);sw.setText(title);sw.setTextSize(18);sw.setTextColor(WHITE);
  GradientDrawable bg=new GradientDrawable();bg.setColor(ACTIVE);bg.setCornerRadius(dp(20));sw.setBackground(bg);
  sw.setPadding(dp(18),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(4));box.addView(sw,lp);
  sw.setOnClickListener(v->{flip.run();syncControls();});
  return sw;
 }
 // Secondary switch: a title and one line below it (the switch's tag). The click decides, as for
 // master(), so a change can be refused or confirmed first.
 Switch option(String title,String info,Runnable flip){
  LinearLayout row=new LinearLayout(this);row.setOrientation(1);row.setPadding(dp(4),dp(8),0,dp(8));
  Switch sw=new Switch(this);Expressive.style(sw);sw.setText(title);sw.setTextSize(16);sw.setTextColor(WHITE);
  row.addView(sw,new LinearLayout.LayoutParams(-1,-2));
  TextView line=tv(info==null?"":info,13,SOFT);line.setPadding(0,dp(2),dp(56),0);line.setVisibility(info==null?8:0);
  row.addView(line);sw.setTag(line);
  box.addView(row,new LinearLayout.LayoutParams(-1,-2));
  sw.setOnClickListener(v->{flip.run();syncControls();});
  return sw;
 }
 static void info(Switch sw,String text){
  TextView t=(TextView)sw.getTag();
  if(!text.contentEquals(t.getText()))t.setText(text);
  t.setVisibility(text.isEmpty()?8:0);
 }
 // Small header inside a card.
 void sub(String title){
  TextView g=label(title.toUpperCase(java.util.Locale.UK),12,MINT);
  g.setLetterSpacing(0.08f);g.setTypeface(null,android.graphics.Typeface.BOLD);g.setPadding(dp(4),dp(14),0,dp(2));
 }
 // List row: round badge, title and current value; a chevron when it opens something.
 TextView item(String badge,String title,Runnable open){
  LinearLayout row=new LinearLayout(this);row.setOrientation(0);row.setGravity(android.view.Gravity.CENTER_VERTICAL);
  row.setPadding(dp(4),dp(10),dp(2),dp(10));
  TextView b=tv(badge,badge.length()>2?11:14,open==null?SOFT:MINT);
  b.setGravity(android.view.Gravity.CENTER);b.setTypeface(null,android.graphics.Typeface.BOLD);
  int accent=open==null?SOFT:badge.equals("2×")?Expressive.PEACH:MINT;
  b.setTextColor(accent);int corner=badge.equals("1×")?dp(13):dp(22);
  b.setBackground(Expressive.shape((accent&0xffffff)|0x28000000,corner,corner));
  row.addView(b,new LinearLayout.LayoutParams(dp(40),dp(40)));
  LinearLayout text=new LinearLayout(this);text.setOrientation(1);text.setPadding(dp(14),0,dp(8),0);
  text.addView(tv(title,16,WHITE));
  TextView v=tv("",14,open==null?SOFT:MINT);v.setPadding(0,dp(2),0,0);text.addView(v);
  row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
  if(open!=null){
   ImageView more=new ImageView(this);
   more.setImageResource(getResources().getIdentifier("ic_chevron","drawable",getPackageName()));
   more.setImageTintList(android.content.res.ColorStateList.valueOf(SOFT));
   row.addView(more,new LinearLayout.LayoutParams(dp(24),dp(24)));
   android.util.TypedValue ta=new android.util.TypedValue();
   getTheme().resolveAttribute(android.R.attr.selectableItemBackground,ta,true);
   row.setBackgroundResource(ta.resourceId);
   row.setOnClickListener(x->open.run());
  }
  box.addView(row,new LinearLayout.LayoutParams(-1,-2));
  return v;
 }
 static View rowOf(TextView value){return (View)value.getParent().getParent();}
 private LinearLayout continuousStatus;
 private Switch continuous;
 // The listener lives in the Shizuku daemon, so its state is read from there, not from this process.
 private volatile boolean active,switching;
 private volatile String activeStatus="Continuous listening is off.";
 private final java.util.concurrent.atomic.AtomicBoolean polling=new java.util.concurrent.atomic.AtomicBoolean();
 private volatile boolean fcmActive,fcmSwitching,resumeTried;
 private volatile String fcmText="FCM protection is off.";
 private LinearLayout fcmGuardStatus;
 private Switch fcmGuardToggle;
 private LinearLayout fcmDetails;
 // Publish a complete snapshot on the main thread. A cold Activity has no service
 // state yet, and a delayed Shizuku binder is not evidence that the worker stopped.
 private boolean checking=true,unavailable;
 private long checkStarted;
 private int statusGeneration;
 private void pollContinuous(){
  if(!polling.compareAndSet(false,true))return;
  Context a=getApplicationContext();
  int generation=statusGeneration;
  new Thread(()->{
   String key=null,push=null,shot=null;
   try{
    if(Bridge.ready()){
     if(!resumeTried){
      resumeTried=true;
      Resume.run(a,"app opened");
     }
     key=Bridge.peek(a,12,"0|Continuous listening is off.",null);
     push=Bridge.peek(a,15,"0|FCM protection is off.",null);
     shot=Bridge.peek(a,35,"0|0",null);
    }
   }catch(Exception ignored){}
   final String k=key,f=push,s=shot;
   h.post(()->{
    polling.set(false);
    if(isDestroyed()||generation!=statusGeneration)return;
    if(validStatus(k)&&validStatus(f)){
     checking=false;unavailable=false;
     if(!switching){active=k.startsWith("1|");activeStatus=k.substring(2);}
     if(!fcmSwitching){fcmActive=f.startsWith("1|");fcmText=f.substring(2);}
    }else if(!checking||SystemClock.elapsedRealtime()-checkStarted>=3000){
     checking=false;unavailable=true;
    }
    shots.update(s);
    syncControls();refreshTiles();
   });
  },"Hyperfix-status").start();
 }
 private static boolean validStatus(String value){
  return value!=null&&(value.startsWith("0|")||value.startsWith("1|"));
 }
 private Switch keepHome,keepLock,blockDrm;
 private TextView drmEffects;
 private View cardWall,cardTheme;
 private volatile boolean copyingWall,themeBusy;
 private void syncWalls(){
  if(keepHome==null)return;
  android.content.SharedPreferences p=Bridge.prefs(this);
  boolean home=Walls.keep(this,false),lock=Walls.keep(this,true);
  if(!copyingWall){
   if(keepHome.isChecked()!=home)keepHome.setChecked(home);
   if(keepLock.isChecked()!=lock)keepLock.setChecked(lock);
  }
  keepHome.setEnabled(!copyingWall);keepLock.setEnabled(!copyingWall);
  for(boolean l:new boolean[]{false,true}){
   String k=Walls.prefix(l),line;
   if(copyingWall)line="Copying the current wallpaper…";
   else if(!Walls.keep(this,l))line=l?"Put back when replaced. It can cover a theme lock screen's background.":"Put back when a theme or HyperOS replaces it.";
   else{
    String[] saved=p.getString(k+"Saved","—").split(" · ",2);
    line="Saved "+saved[0]+(saved.length>1?" ("+saved[1]+")":"");
    int n=p.getInt(k+"Count",0);
    if(p.getBoolean(k+"Paused",false))line+="\nPaused: it keeps changing";
    else if(n>0)line+="\nPut back "+(n==1?"once":n+" times")+", last "+p.getString(k+"Last","");
   }
   info(l?keepLock:keepHome,line);
  }
  boolean drm=DrmGuard.wanted(this);
  if(blockDrm.isChecked()!=drm && !themeBusy)blockDrm.setChecked(drm);
  String ds=DrmGuard.state(this);
  info(blockDrm,drm?ds.substring(0,1).toUpperCase(java.util.Locale.UK)+ds.substring(1)+" · repeated after every reboot":"Stops HyperOS from removing edited themes, until the next reboot.");
  int dropped=DrmGuard.dropped(this);
  rowOf(drmEffects).setVisibility(dropped<0?8:0);
  if(dropped>=0){
   String e=(DrmGuard.warning(this)?"Check your alarms":"No app alarm loss detected")+" · "+(dropped==0?"no system alarm dropped":dropped+" system alarms dropped");
   if(!e.contentEquals(drmEffects.getText()))drmEffects.setText(e);
   drmEffects.setTextColor(DrmGuard.warning(this)?WARN:MINT);
  }
 }
 private void showDrmEffects(){
  new AlertDialog.Builder(this).setTitle("Side effects of the block").setMessage(DrmGuard.details(this))
   .setPositiveButton("Close",null).show();
 }
 private void keepCurrentWallpaper(boolean lock,boolean thenKeep){
  if(!Bridge.ready()){toast("Authorise Shizuku first");return;}
  if(copyingWall)return;
  copyingWall=true;syncWalls();
  Context a=getApplicationContext();
  new Thread(()->{
   String r=Walls.keepCurrent(a,lock);
   String k=Walls.prefix(lock);
   if(r.isEmpty() && thenKeep){Bridge.prefs(a).edit().putBoolean(Walls.keepKey(lock),true).putBoolean(k+"Paused",false).putString(k+"Times","").apply();Watch.sync(a);}
   h.post(()->{copyingWall=false;toast(r.isEmpty()?(thenKeep?"Wallpaper copied and kept":"Current wallpaper saved"):r);if(!isDestroyed())syncWalls();});
  },"Hyperfix-wall-copy").start();
 }
 private void flipKeep(Switch sw,boolean lock){
  if(sw.isChecked() && !Walls.file(this,lock).isFile()){sw.setChecked(false);keepCurrentWallpaper(lock,true);return;}
  String k=Walls.prefix(lock);
  Bridge.prefs(this).edit().putBoolean(Walls.keepKey(lock),sw.isChecked()).putBoolean(k+"Paused",false).putString(k+"Times","").apply();
  Watch.sync(this);Walls.run(this);
 }
 private void pickWallpaper(boolean lock){
  Intent pick=Build.VERSION.SDK_INT>=33?new Intent(android.provider.MediaStore.ACTION_PICK_IMAGES)
    :new Intent(Intent.ACTION_GET_CONTENT).setType("image/*");
  try{startActivityForResult(pick,lock?8:7);}catch(Exception e){toast("No image picker available");}
 }
 // Blocking the theme check force-stops the system package: explain the effects first.
 private void confirmBlock(){
  new AlertDialog.Builder(this).setTitle("Block the 8-hour check?")
   .setMessage("HyperOS checks themes every 8 hours and removes edited files. Hyperfix force-stops the system package \u00ABandroid\u00BB through Shizuku: Android then drops the alarms that package set itself, among them this check, until the next reboot. Hyperfix repeats it at every start.\n\n"
    +"Other system alarms may also be cancelled. Review Side effects and check important reminders.\n\n"
    +"To undo: switch it off and restart the phone.")
   .setPositiveButton("Block",(d,w)->{
    if(!Bridge.ready()){toast("Authorise Shizuku first");return;}
    Bridge.prefs(this).edit().putBoolean("blockDrm",true).apply();
    Watch.sync(this);
    themeBusy=true;syncWalls();
    Context a=getApplicationContext();
    new Thread(()->{
     String r;
     try{r=DrmGuard.apply(a);}catch(Exception e){r="theme check not blocked · "+e.getClass().getSimpleName();}
     final String m=r==null?"The check is not scheduled: nothing to block now":r.substring(0,1).toUpperCase(java.util.Locale.UK)+r.substring(1);
     h.post(()->{themeBusy=false;toast(m);if(!isDestroyed())syncWalls();});
    },"Hyperfix-drm").start();
   })
   .setNegativeButton("Cancel",null).show();
 }
 private void syncControls(){
  syncWalls();
  boolean paused=PausePanel.paused(this);
  if(paused||checking||unavailable){
   SharedPreferences prefs=Bridge.prefs(this);
   continuous.setChecked(prefs.getBoolean("wantKey",false));
   fcmGuardToggle.setChecked(prefs.getBoolean("wantFcm",false));
   continuous.setEnabled(false);fcmGuardToggle.setEnabled(false);
   String note=paused?PausePanel.NOTE:checking?"Checking service status…":"Cannot read services. Check Shizuku.";
   fill(continuousStatus,note,true);fill(fcmGuardStatus,note,true);fill(fcmDetails,note,false);
   return;
  }
  if(fcmGuardToggle!=null){
   if(!fcmSwitching && fcmGuardToggle.isChecked()!=fcmActive)fcmGuardToggle.setChecked(fcmActive);
   String f=fcmSummary(fcmText);
   fill(fcmGuardStatus,f,!f.contains(" · "));
   fill(fcmDetails,fcmDetail(fcmText),false);
   fcmGuardToggle.setEnabled(!fcmSwitching);
  }
  if(!switching && continuous.isChecked()!=active)continuous.setChecked(active);
  String k=keyText(activeStatus);
  fill(continuousStatus,k,!k.contains(" · "));
  continuous.setEnabled(!switching);
 }
 private void toggleContinuous(){
  if(PausePanel.guard(this))return;
  if(switching)return;
  boolean stop=active;
  if(!stop){
   try{if(!Bridge.ready()){toast("Authorise Shizuku before starting.");return;}}
   catch(Exception e){toast("Start failed. Check Shizuku.");return;}
  }
  Bridge.prefs(this).edit().putBoolean("wantKey",!stop).apply();Watch.sync(this);
  statusGeneration++;
  switching=true;
  activeStatus=stop?"Stopping…":"Starting…";
  syncControls();
  Context a=getApplicationContext();
  new Thread(()->{
   String r;
   try{if(!stop)Bridge.sendKeyConfig(a);r=Bridge.execute(a,stop?9:8);}catch(Exception e){r="Cannot connect to Shizuku.";}
   final String message=r;
   h.postDelayed(()->{
    switching=false;
    if(!stop && !message.startsWith("… ")){active=false;activeStatus=message;}
    Alert.later(a,1500);
    if(!isDestroyed()){syncControls();pollContinuous();}
   },300);
  },"Hyperfix-toggle").start();
 }
 private void toggleFcmGuard(){
  if(PausePanel.guard(this))return;
  if(fcmSwitching)return;
  boolean stop=fcmActive;
  try{if(!Bridge.ready()){toast("Authorise Shizuku first.");return;}}catch(Exception e){return;}
  Bridge.prefs(this).edit().putBoolean("wantFcm",!stop).apply();Watch.sync(this);
  statusGeneration++;
  fcmSwitching=true;
  fcmText=stop?"Stopping…":"Starting…";
  syncControls();
  Context a=getApplicationContext();
  new Thread(()->{
   String r;
   // A start by hand continues the saved history; a stop by hand clears it.
   try{r=stop?Bridge.execute(a,14):Bridge.execute(a,13,Bridge.savedFcm(a));}catch(Exception e){r="0|Cannot connect to Shizuku.";}
   if(stop && r.startsWith("0|"))Bridge.prefs(a).edit().remove("fcmState").putLong("fcmStoppedAt",System.currentTimeMillis()).apply();
   if(!stop && r.startsWith("1|"))try{r=Bridge.sendUnstop(a);}catch(Exception ignored){}
   final String m=r.length()>1 && r.charAt(1)=='|'?r:"0|"+r;
   h.post(()->{fcmSwitching=false;fcmActive=m.startsWith("1|");fcmText=m.substring(2);if(!isDestroyed())syncControls();});
   Alert.later(a,1500);
  },"Hyperfix-fcm-toggle").start();
 }
 private SharedPreferences.OnSharedPreferenceChangeListener cycleListener;
 @Override protected void onDestroy(){
  if(cycleListener!=null)Bridge.prefs(this).unregisterOnSharedPreferenceChangeListener(cycleListener);
  super.onDestroy();
 }
 private void cycleOption(SharedPreferences prefs,String key,String title){
  Switch sw=option(title,null,()->prefs.edit().putBoolean(key,!prefs.getBoolean(key,true)).apply());
  sw.setChecked(prefs.getBoolean(key,true));
 }
 private LiveBattery live;
 private void dischargePanel(int white,int soft){
  SharedPreferences prefs=Bridge.prefs(this);
  cycleOption(prefs,ChargeCycle.AUTO,"Start when unplugged");
  cycleOption(prefs,ChargeCycle.END,"Finish when plugged in");
  label("Automatic readings need Shizuku and Accessibility. Reports are saved in Measurement history.",14,soft);
  LinearLayout info=sheet();
  TextView notice=label("",14,soft);notice.setVisibility(View.GONE);
  String startKey=ChargeCycle.START;
  Runnable render=()->{
   String start=prefs.getString(startKey,"");
   StringBuilder t=new StringBuilder();
   live.sessionChanged();
   // "Hyperfix" is the key of the last finished measurement (Magic Rear results are no longer shown).
   String note=prefs.getString(ChargeCycle.NOTE,"");
   if(!note.isEmpty())t.append(note).append('\n');
   String r=prefs.getString("Hyperfix",null);
   if(start.isEmpty() && r!=null)t.append("LAST MEASUREMENT\n").append(dischargeRows(r));
   info.setVisibility(!start.isEmpty() && t.length()==0?8:0);
   fill(info,t.length()==0?"No measurement yet.":t.toString(),false);
  };
  render.run();
  Button[] sc=buttons(prefs.contains(startKey)?"Finish":"Start measurement","Cancel");
  Button sample=sc[0],clear=sc[1];
  Button reports=button("Measurement history",()->Insights.sessions(this));
  reports.setVisibility(Insights.available(prefs)?0:8);
  clear.setVisibility(prefs.contains(startKey)?0:8);
  cycleListener=(p,key)->{
   if(!startKey.equals(key)&&!ChargeCycle.NOTE.equals(key))return;
   render.run();
   sample.setText(p.contains(startKey)?"Finish":"Start measurement");
   clear.setVisibility(p.contains(startKey)?0:8);
   reports.setVisibility(Insights.available(p)?0:8);
  };
  prefs.registerOnSharedPreferenceChangeListener(cycleListener);
  clear.setOnClickListener(v->{
   String current=prefs.getString(startKey,"");
   new AlertDialog.Builder(this).setTitle("Discard measurement?")
    .setMessage("This will delete the current reading without saving a report.")
    .setNegativeButton("Keep measuring",null).setPositiveButton("Discard",(dialog,which)->{
     if(current.equals(prefs.getString(startKey,"")))prefs.edit().remove(startKey).remove(ChargeCycle.NOTE).apply();
     say(notice,"");
    }).show();
  });
  sample.setOnClickListener(v->{
   String expected=prefs.getString(startKey,"");
   Runnable read=()->{
    if(!expected.equals(prefs.getString(startKey,"")))return;
   String initial=prefs.getString(startKey,"");
   say(notice,"Reading the battery…");
   sample.setEnabled(false);
   clear.setEnabled(false);
   new Thread(()->{
    String response;
    try{response=Bridge.execute(getApplicationContext(),10);}
    catch(Exception e){response="Check Shizuku and try again.";}
    final String value=response;
    h.post(()->{
     if(isDestroyed())return;
     sample.setEnabled(true);
     clear.setEnabled(true);
     if(!value.startsWith("S|")){say(notice,value);return;}
     say(notice,"");
     String start=prefs.getString(startKey,"");
     if(!initial.equals(start))return;
     if(start.isEmpty())prefs.edit().putString(startKey,value).remove(ChargeCycle.NOTE).apply();
     else{
      String report=ChargeCycle.finish(prefs,start,value);
      if(report==null){say(notice,"Invalid interval. Check charging or restart the measurement.");return;}
      Insights.showSession(this,report);
     }
     render.run();
     sample.setText(prefs.contains(startKey)?"Finish":"Start measurement");
     clear.setVisibility(prefs.contains(startKey)?0:8);
    });
   }).start();
   };
   if(expected.isEmpty())read.run();
   else new AlertDialog.Builder(this).setTitle("Finish measurement?")
    .setMessage("Save a report now and end this session.")
    .setNegativeButton("Keep measuring",null).setPositiveButton("Finish",(dialog,which)->read.run()).show();
  });
 }
 // Discharge.compare: "120 min · 3 points lost · 1.50 points/h · 80% screen off".
 // Results saved before 1.20 are in Italian, with decimal commas.
 static String dischargeRows(String r){
  String[] p=r.replace("punti persi","points lost").replace("punti/h","points/h").replace("a schermo spento","screen off").split(" · ");
  if(p.length!=4)return "Result · "+r+"\n";
  String d=p[0];
  if(d.matches("[0-9]+ min")){int m=Integer.parseInt(d.split(" ")[0]);if(m>=60)d=m/60+"h "+m%60+"m";}
  return "Duration · "+d+"\nBattery used · "+p[1].replace(" points lost","%")+"\nRate · "+p[2].replace(',','.').replace(" points/h","% per hour")
    +"\nScreen off · "+p[3].replace(" screen off","")+"\n";
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 Runnable update=new Runnable(){public void run(){
  live.tick(tab==4);
  syncControls();
  pollContinuous();
  refreshTiles();
  String r=Bridge.prefs(Main.this).getString("resume",null);
  String rt="";
  if(r!=null){String[] q=r.split(" · ",3);rt=q.length==3?"Resumed "+q[0]+" ("+q[1]+"): "+q[2]:r;}
  if(!rt.contentEquals(resumed.getText()))resumed.setText(rt);
  h.postDelayed(this,900);
 }};
 @Override protected void onNewIntent(Intent intent){
  super.onNewIntent(intent);
  setIntent(intent);
 }
 protected void onResume(){
  super.onResume();resumeTried=false;
  if(holdPanel!=null)showKeyConfig();
  checkStarted=SystemClock.elapsedRealtime();
  update.run();
 }
 protected void onPause(){
  statusGeneration++;
  live.tick(false);
  h.removeCallbacks(update);
  Context a=getApplicationContext();
  new Thread(()->Bridge.keepFcm(a),"Hyperfix-keep").start();
  if(waitingSession!=null){SessionProvider.approval.cancel();waitingSession.dismiss();}
  super.onPause();
 }
 @Override protected void onSaveInstanceState(Bundle out){
  super.onSaveInstanceState(out);
  out.putInt("tab",tab);
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);
  FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(BG);
  content=new FrameLayout(this);frame.addView(content,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout nav=navigation=new LinearLayout(this);nav.setGravity(android.view.Gravity.CENTER);
  nav.setPadding(dp(7),dp(7),dp(7),dp(7));nav.setElevation(dp(9));
  GradientDrawable shell=Expressive.shape(0xff373341,dp(40),dp(40));
  shell.setStroke(dp(1),0x26ffffff);nav.setBackground(shell);
  FrameLayout.LayoutParams dock=new FrameLayout.LayoutParams(-1,-2,android.view.Gravity.BOTTOM|android.view.Gravity.CENTER_HORIZONTAL);
  fade=new View(this);
  fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{BG&0xffffff,0xdf121118,BG}));
  FrameLayout.LayoutParams shade=new FrameLayout.LayoutParams(-1,dp(99),android.view.Gravity.BOTTOM);
  frame.addView(fade,shade);
  frame.addView(nav,dock);
  setContentView(frame);
  frame.setOnApplyWindowInsetsListener((v,in)->{
   int top,bottom,left,right;
   if(Build.VERSION.SDK_INT>=30){
    android.graphics.Insets bars=in.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
    top=bars.top;bottom=bars.bottom;left=bars.left;right=bars.right;
   }else{top=in.getSystemWindowInsetTop();bottom=in.getSystemWindowInsetBottom();left=in.getSystemWindowInsetLeft();right=in.getSystemWindowInsetRight();}
   content.setPadding(left,top,right,bottom);
   shade.height=dp(99)+bottom;fade.setLayoutParams(shade);
   int margin=getResources().getConfiguration().screenWidthDp<360?dp(8):dp(16);
   dock.setMargins(left+margin,0,right+margin,bottom+dp(12));
   dock.width=getResources().getConfiguration().screenWidthDp>560?dp(508):-1;
   nav.setLayoutParams(dock);
   return in;
  });

  page("Home",null);
  section("On and off",true);
  offSwitch=master("Hyperfix",()->{
   OffSwitch.flip(this,PausePanel.paused(this));
   statusGeneration++;refreshTiles();
  });
  offStatus=label("",14,SOFT);
  offFull=option("Include Shizuku+ and debugging",null,()->OffSwitch.full(this,offFull.isChecked()));
  autoApps=item("App","Turn off for an app",()->AutoPanel.open(this));
  tileRow=item("QS","Quick Settings tile",this::addTile);
  group("Services");
  tKey=tile("nav_key","AI key",()->show(1,cardKey));
  tFcm=tile("nav_bell","FCM protection",()->show(2,cardFcm));
  tShots=tile("ic_screenshot","Screenshots",()->show(4,cardShots));
  tWall=tile("nav_palette","Theme and wallpapers",()->show(3,cardTheme));
  group("What Hyperfix needs");
  tShizuku=tile("ic_bolt","Shizuku",this::manageShizuku);
  tKeeper=tile("ic_accessibility","Accessibility",this::manageKeeper);
  tPower=tile("nav_battery","Battery restrictions",this::managePower);
  tile("ic_renew","Background autostart",this::manageAutostart).set(OFF,"Check in HyperOS",null);
  box=root;
  button("Setup guide",()->Setup.show(this));
  resumed=label("",13,SOFT);resumed.setPadding(dp(6),dp(14),0,0);
  label("Hyperfix "+version()+"\nShizuku API © 2021 RikkaW, MIT licence included.",12,SOFT).setPadding(dp(6),dp(6),0,0);

  page("Buttons",null);
  section("AI key",true);cardKey=lastCard;
  continuous=master("Continuous listening",this::toggleContinuous);
  continuousStatus=sheet();

  keySingle=item("1×","Single press",()->chooseKeyAction(0));
  keyDouble=item("2×","Double press",()->chooseKeyAction(1));
  keyHold=item("Hold","Long press",()->chooseKeyAction(2));
  keyHint=label("",13,WARN);

  section("Options",true);
  keyLocked=toggle("On the lock screen","Only flashlight, camera, media and sound actions.",
   on->{KeyActions.Config c=keyConfig();c.locked=on;saveKeyConfig(c);});
  keyVibrate=toggle("Vibrate on action",null,
   on->{KeyActions.Config c=keyConfig();c.vibrate=on;saveKeyConfig(c);});
  holdPanel=new HoldPanel(this);
  item("Fix","Circle to Search",()->CirclePanel.open(this)).setText("Check and repair");
  showKeyConfig();

  section("Power button",true);
  item("Hold","Hold for 0.5 seconds",()->PowerPanel.open(this,PowerShortcut.GEMINI)).setText("Gemini");
  item("2×","Double press",()->PowerPanel.open(this,PowerShortcut.WALLET)).setText("Google Wallet");

  page("Notifications",null);
  section("FCM protection",true);cardFcm=lastCard;
  label("Keeps Play Services out of HyperOS freezes and reconnects GMS when the connection drops.",14,SOFT);
  fcmGuardToggle=master("FCM protection",this::toggleFcmGuard);
  fcmGuardStatus=sheet();
  button("History · Last 24 hours",()->Insights.openHistory(this));
  section("Apps",true);
  push=new PushPanel(this);
  section("Details",false);
  fcmDetails=sheet();
  Button inspect=button("Full check now");
  LinearLayout fcm=sheet();
  inspect.setOnClickListener(v->{
   inspect.setEnabled(false);
   fill(fcm,"Checking…",false);
   new Thread(()->{
    String response;
    try{response=Bridge.execute(getApplicationContext(),11);}
    catch(Exception e){response="Check Shizuku and try again.";}
    final String text=response;
    h.post(()->{if(!isDestroyed()){inspect.setEnabled(true);fill(fcm,text,false,this::appName);}});
   }).start();
  });

  page("Style",null);
  section("System colours",true);cardColors=lastCard;
  monetState=label("Open this page with Shizuku running to read the colours.",15,MINT);
  label("Monet colours of the shade, Settings and Material apps. Restore previous undoes the last change.",14,SOFT);
  Button[] m1=buttons("From wallpaper","Fixed colour…"),m2=buttons("Style…","Restore previous");
  monetButtons=new Button[]{m1[0],m1[1],m2[0],m2[1]};
  m1[0].setOnClickListener(x->applyMonet(Monet.with(monetSpec,"home_wallpaper",null,null)));
  m1[1].setOnClickListener(x->chooseMonetColor());
  m2[0].setOnClickListener(x->chooseMonetStyle());
  m2[1].setOnClickListener(x->{
   String spec=Monet.spec(Bridge.prefs(this).getString("monetPrev",null));
   if(spec==null)toast("No previous value saved");else applyMonet(spec);
  });
  for(Button x:monetButtons)x.setEnabled(false);

  section("Theme protection",true);cardTheme=lastCard;
  blockDrm=option("Block the 8-hour check",null,()->{
   if(blockDrm.isChecked()){blockDrm.setChecked(false);confirmBlock();return;}
   Bridge.prefs(this).edit().putBoolean("blockDrm",false).apply();
   Watch.sync(this);
   toast("Off from the next reboot: restart the phone to bring the check back now");
  });
  drmEffects=item("i","Side effects",this::showDrmEffects);

  section("Wallpapers",true);cardWall=lastCard;
  sub("Home screen");
  keepHome=option("Keep home wallpaper",null,()->flipKeep(keepHome,false));
  Button[] hb=buttons("Choose image…","Use current");
  hb[0].setOnClickListener(x->pickWallpaper(false));
  hb[1].setOnClickListener(x->keepCurrentWallpaper(false,false));
  sub("Lock screen");
  keepLock=option("Keep lock screen wallpaper",null,()->flipKeep(keepLock,true));
  Button[] lb=buttons("Choose image…","Use current");
  lb[0].setOnClickListener(x->pickWallpaper(true));
  lb[1].setOnClickListener(x->keepCurrentWallpaper(true,false));

  page("Tools",null);
  section("Battery now",true);
  live=new LiveBattery(this,box,lastCard);
  section("Battery measurement",true);
  dischargePanel(WHITE,SOFT);
  section("Battery use by app",false);
  label("Estimates since the last charge. A dash means no data.",14,SOFT);
  Button[] rc=buttons("Read usage","Copy summary");
  Button read=rc[0],copy=rc[1];
  LinearLayout info=sheet();
  read.setOnClickListener(x->{
   if(!Bridge.ready()){toast("Authorise Shizuku");return;}
   if(loading)return;loading=true;
   fill(info,"Reading…",false);
   new Thread(()->{
    String result;
    try{result=Bridge.execute(getApplicationContext(),2);}catch(Throwable e){result="Read failed · "+e.getClass().getSimpleName();}
    final String value=result;
    h.post(()->{loading=false;if(!isDestroyed())fill(info,value,true,this::appName);});
   }).start();
  });
  copy.setOnClickListener(x->{
   String raw=sheetText(info);
   if(loading||!raw.startsWith("Battery usage")){toast("Read the usage first");return;}
   getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Hyperfix",Report.share(raw)));toast("Summary copied without the app list");
  });

  section("Screenshots",true);cardShots=lastCard;
  shots=new ShotPanel(this);

  section("APK installer",true);
  label("Installs APK, APKS, APKM and XAPK files.",14,SOFT);
  button("Choose files…",()->startActivity(new Intent(this,Installer.class)));

  String[][] items={{"Home","nav_dashboard"},{"Buttons","nav_key"},{"Notifications","nav_bell"},{"Style","nav_palette"},{"Tools","nav_tools"}};
  for(int i=0;i<items.length;i++)navItem(nav,i,items[i][0],items[i][1]);
  select(b!=null?b.getInt("tab",0):0);
 }

 // Monet palette, through worker operation 19 (validated spec, see Monet).
 private TextView monetState;
 private Button[] monetButtons;
 private volatile String monetRaw,monetSpec;
 private volatile boolean monetBusy;
 private void readMonet(String spec){
  if(monetBusy)return;
  monetBusy=true;
  for(Button x:monetButtons)x.setEnabled(false);
  monetState.setText(spec==null?"Reading the colours…":"Applying the colours…");
  Context a=getApplicationContext();
  new Thread(()->{
   String r;
   try{r=Bridge.execute(a,19,spec);}catch(Exception e){r="Check Shizuku and try again.";}
   if(r==null)r="null";
   final String v=r.trim();
   h.post(()->{
    monetBusy=false;
    if(isDestroyed())return;
    boolean value=v.startsWith("{")||v.equals("null");
    if(value){monetRaw=v;monetSpec=Monet.spec(v);monetState.setText(Monet.describe(v).replace(" · style ","\nStyle: "));Bridge.prefs(this).edit().putString("monetDesc",Monet.describe(v)).apply();}
    else monetState.setText(v.startsWith("!")?v.substring(1):v);
    boolean usable=monetRaw!=null && monetSpec!=null;
    for(Button x:monetButtons)x.setEnabled(usable);
    // An unknown value can still be replaced with the wallpaper colours.
    monetButtons[0].setEnabled(monetRaw!=null);
    monetButtons[3].setEnabled(usable && Bridge.prefs(this).contains("monetPrev"));
    if(value && spec!=null)toast("Colours updated");
   });
  },"Hyperfix-monet").start();
 }
 private void applyMonet(String spec){
  if(monetRaw==null){toast("Wait until the colours are read");return;}
  if(spec==null || Monet.json(spec,0)==null){toast("Invalid values");return;}
  if(spec.equals(monetSpec)){toast("Already set");return;}
  Bridge.prefs(this).edit().putString("monetPrev",monetRaw).apply();
  readMonet(spec);
 }
 static final String[][] SEEDS={{"Blue","1E6FD9"},{"Sky blue","2F8FCE"},{"Teal","1F8A80"},{"Green","34846F"},{"Purple","6750A4"},{"Pink","B4457A"},{"Red","B3261E"},{"Orange","C2661E"},{"Ochre","B88A00"},{"Grey","6B7280"}};
 private void chooseMonetColor(){
  CharSequence[] items=new CharSequence[SEEDS.length+1];
  for(int i=0;i<SEEDS.length;i++){
   android.text.SpannableString t=new android.text.SpannableString("●   "+SEEDS[i][0]+"  #"+SEEDS[i][1]);
   t.setSpan(new android.text.style.ForegroundColorSpan(0xff000000|Integer.parseInt(SEEDS[i][1],16)),0,1,0);
   items[i]=t;
  }
  items[SEEDS.length]="Hex code…";
  new AlertDialog.Builder(this).setTitle("Seed colour").setItems(items,(d,i)->{
   if(i<SEEDS.length){applyMonet(Monet.with(monetSpec,"preset",null,SEEDS[i][1]));return;}
   EditText e=new EditText(this);e.setHint("e.g. 34846F");e.setSingleLine(true);
   e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(7)});
   String[] cur=monetSpec.split("\\|",-1);
   if(cur[0].equals("preset"))e.setText(cur[2]);
   FrameLayout f=new FrameLayout(this);f.setPadding(dp(20),dp(8),dp(20),0);f.addView(e);
   new AlertDialog.Builder(this).setTitle("Hex code").setView(f).setNegativeButton("Cancel",null)
    .setPositiveButton("Apply",(d2,w)->{
     String hex=e.getText().toString().trim().replace("#","").toUpperCase(java.util.Locale.ROOT);
     if(!hex.matches("[0-9A-F]{6}"))toast("Enter 6 hex digits");
     else applyMonet(Monet.with(monetSpec,"preset",null,hex));
    }).show();
  }).setNegativeButton("Cancel",null).show();
 }
 private void chooseMonetStyle(){
  String style=monetSpec.split("\\|",-1)[1];
  int current=java.util.Arrays.asList(Monet.STYLES).indexOf(style);
  new AlertDialog.Builder(this).setTitle("Palette style")
   .setSingleChoiceItems(Monet.STYLE_NAMES,current,(d,i)->{d.dismiss();applyMonet(Monet.with(monetSpec,null,Monet.STYLES[i],null));})
   .setNegativeButton("Cancel",null).show();
 }

 // AI key actions: saved in "keyConfig" and sent to the worker (operation 20) when it listens.
 private TextView keySingle,keyDouble,keyHold,keyHint;
 private HoldPanel holdPanel;
 private Switch keyLocked,keyVibrate;
 private boolean keySync;
 KeyActions.Config keyConfig(){
  KeyActions.Config c=KeyActions.parse(Bridge.prefs(this).getString("keyConfig",KeyActions.DEFAULT));
  return c!=null?c:KeyActions.parse(KeyActions.DEFAULT);
 }
 private String actionName(String action){
  if(action.startsWith("app:")){
   android.content.pm.PackageManager pm=getPackageManager();
   try{return "Open "+pm.getApplicationLabel(pm.getApplicationInfo(action.substring(4),0));}catch(Exception e){return "Open "+action.substring(4)+" (not installed)";}
  }
  return KeyActions.name(action);
 }
 private String keySummary(){
  KeyActions.Config c=keyConfig();
  return "1× "+actionName(c.single)+" · 2× "+actionName(c.twice)+" · Hold "+actionName(c.hold);
 }
 private void showKeyConfig(){
  KeyActions.Config c=keyConfig();
  keySingle.setText(actionName(c.single));
  keyDouble.setText(actionName(c.twice));
  keyHold.setText(actionName(c.hold));
  holdPanel.refresh();
  keySync=true;keyLocked.setChecked(c.locked);keyVibrate.setChecked(c.vibrate);keySync=false;
  say(keyHint,c.locked && !KeyActions.safe(c.single) && !KeyActions.safe(c.twice) && !KeyActions.safe(c.hold)?"No chosen action runs on the lock screen.":"");
 }
 void saveKeyConfig(KeyActions.Config c){
  String raw=c.format();
  if(KeyActions.parse(raw)==null){toast("Invalid key settings");showKeyConfig();return;}
  if(raw.equals(Bridge.prefs(this).getString("keyConfig",KeyActions.DEFAULT)))return;
  Bridge.prefs(this).edit().putString("keyConfig",raw).apply();
  showKeyConfig();
  if(!active && !Bridge.prefs(this).getBoolean("wantKey",false))return;
  Context a=getApplicationContext();
  new Thread(()->{
   String r;
   try{r=Bridge.sendKeyConfig(a);}catch(Exception e){r="!Cannot connect to Shizuku.";}
   final String m=r;
   h.post(()->{if(m!=null && m.startsWith("!") && !isDestroyed())toast(m.substring(1));});
  },"Hyperfix-keycfg").start();
 }
 private void assignKey(int slot,String action){
  KeyActions.Config c=keyConfig();
  if(slot==0)c.single=action;
  else if(slot==1)c.twice=action;
  else c.hold=action;
  saveKeyConfig(c);
  if(slot==2)holdPanel.review();
 }
 private void chooseKeyAction(int slot){
  KeyActions.Config c=keyConfig();
  String current=slot==0?c.single:slot==1?c.twice:c.hold;
  java.util.List<String> ids=new java.util.ArrayList<>();
  if(slot==2)ids.add("system");
  ids.addAll(java.util.Arrays.asList(KeyActions.IDS));
  String[] names=new String[ids.size()];
  for(int i=0;i<names.length;i++)names[i]=KeyActions.name(ids.get(i));
  int checked=ids.indexOf(current.startsWith("app:")?"app":current);
  AlertDialog.Builder chooser=new AlertDialog.Builder(this).setTitle(new String[]{"Single press","Double press","Long press"}[slot])
   .setSingleChoiceItems(names,checked,(d,i)->{
    d.dismiss();
    String id=ids.get(i);
    if(id.equals("app"))chooseKeyApp(slot);else assignKey(slot,id);
   }).setNegativeButton("Cancel",null);
  if(!"system".equals(current) && !"none".equals(current))
   chooser.setNeutralButton("Try current",(d,w)->tryKeyAction(current));
  chooser.show();
 }
 // Runs one action now through the worker (operation 21), as the key would.
 private void tryKeyAction(String action){
  try{if(!Bridge.ready()){toast("Authorise Shizuku first.");return;}}catch(Exception e){return;}
  Context a=getApplicationContext();
  new Thread(()->{
   String r;
   try{r=Bridge.execute(a,21,action);}catch(Exception e){r="Cannot connect to Shizuku.";}
   final String m=r==null?"":r.startsWith("!")?r.substring(1):r;
   h.post(()->{if(!isDestroyed() && !m.isEmpty())toast(m);});
  },"Hyperfix-keytry").start();
 }
 private void chooseKeyApp(int slot){
  android.content.pm.PackageManager pm=getPackageManager();
  java.util.List<String[]> apps=new java.util.ArrayList<>();
  java.util.Set<String> seen=new java.util.HashSet<>();
  for(android.content.pm.ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   String pkg=r.activityInfo.packageName;
   if(pkg.equals(getPackageName()) || !seen.add(pkg) || !KeyActions.valid("app:"+pkg))continue;
   apps.add(new String[]{r.loadLabel(pm).toString(),pkg});
  }
  apps.sort((x,y)->x[0].compareToIgnoreCase(y[0]));
  String[] names=new String[apps.size()];
  for(int i=0;i<names.length;i++)names[i]=apps.get(i)[0];
  new AlertDialog.Builder(this).setTitle("Open an app").setItems(names,(d,i)->{
   assignKey(slot,"app:"+apps.get(i)[1]);
  }).setNegativeButton("Cancel",null).show();
 }
 Switch toggle(String title,String info,java.util.function.Consumer<Boolean> changed){return toggle(title,info,false,changed);}
 Switch toggle(String title,String info,boolean checked,java.util.function.Consumer<Boolean> changed){
  Switch sw=new Switch(this);Expressive.style(sw);sw.setText(title);sw.setTextSize(16);sw.setTextColor(WHITE);sw.setPadding(dp(4),dp(10),0,info==null?dp(10):0);
  box.addView(sw,new LinearLayout.LayoutParams(-1,-2));
  if(info!=null)label(info,13,SOFT).setPadding(dp(4),0,dp(56),dp(8));
  sw.setChecked(checked);
  sw.setOnCheckedChangeListener((x,on)->{if(!keySync)changed.accept(on);});
  return sw;
 }

 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if((code==7||code==8) && result==RESULT_OK && data!=null && data.getData()!=null)HomeWallpaper.apply(this,data.getData(),code==8);
 }

 private String version(){
  try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "";}
 }
}
