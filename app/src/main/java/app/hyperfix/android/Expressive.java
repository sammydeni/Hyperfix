package app.hyperfix.android;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;

final class Expressive {
 static final int INK=0xff291c44, LILAC=0xffcfbcff, MINT=0xff99e4ce, PEACH=0xffffbfaa;
 static final int[] ACCENTS={LILAC,PEACH,MINT,0xffffb3d4,0xffb3d9ff};
 static void weight(TextView text,int weight){
  text.setTypeface(Typeface.create(Typeface.SANS_SERIF,weight,false));
  text.setIncludeFontPadding(false);
 }
 static GradientDrawable shape(int color,float top,float bottom){
  GradientDrawable d=new GradientDrawable();d.setColor(color);
  d.setCornerRadii(new float[]{top,top,top,top,bottom,bottom,bottom,bottom});
  return d;
 }
 static RippleDrawable ripple(GradientDrawable bg){
  return new RippleDrawable(ColorStateList.valueOf(0x24ffffff),bg,null);
 }
 // Native Switch still handles animation, touch and accessibility. Draw the knob
 // as a circle even when the OEM assigns rectangular bounds to its drawable.
 private static final class Knob extends Drawable {
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  final int size;
  boolean checked;
  Knob(int size){this.size=size;}
  @Override public int getIntrinsicWidth(){return size;}
  @Override public int getIntrinsicHeight(){return size;}
  @Override public boolean isStateful(){return true;}
  @Override protected boolean onStateChange(int[] states){
   boolean on=false;
   for(int state:states)if(state==android.R.attr.state_checked)on=true;
   if(on==checked)return false;
   checked=on;invalidateSelf();return true;
  }
  @Override public void draw(Canvas c){
   Rect b=getBounds();
   paint.setColor(checked?INK:0xffd5cede);
   c.drawCircle(b.exactCenterX(),b.exactCenterY(),Math.min(b.width(),b.height())*(checked?.49f:.37f),paint);
  }
  @Override public void setAlpha(int a){paint.setAlpha(a);invalidateSelf();}
  @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
  @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
 static void style(Switch s){
  float density=s.getResources().getDisplayMetrics().density;
  int height=Math.round(30*density),width=Math.round(48*density),inset=Math.round(4*density);
  GradientDrawable rail=shape(LILAC,height,height);rail.setSize(width,height);
  rail.setPadding(inset,0,inset,0);
  rail.setColor(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{LILAC,0xff595468}));
  s.setThumbTintList(null);s.setTrackTintList(null);
  s.setTrackDrawable(rail);s.setThumbDrawable(new Knob(height-2*inset));
  s.setSplitTrack(false);s.setShowText(false);s.setSwitchMinWidth(width);
  s.setSwitchPadding(Math.round(10*density));s.setMinHeight(width);
  weight(s,550);
 }
 // Vector status mark. Normalised coordinates keep the curves crisp at any density.
 static final class Mark extends View {
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path bloom=new Path(),symbol=new Path();
  private boolean warning;
  Mark(Context c){
   super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
   for(int i=0;i<240;i++){
    double a=i*Math.PI/120,r=38+3.3*Math.cos(10*a);
    float x=(float)(50+r*Math.cos(a)),y=(float)(50+r*Math.sin(a));
    if(i==0)bloom.moveTo(x,y);else bloom.lineTo(x,y);
   }
   bloom.close();symbol.moveTo(34,50);symbol.lineTo(45,61);symbol.lineTo(66,39);
   p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  }
  void setWarning(boolean value){if(warning!=value){warning=value;invalidate();}}
  @Override protected void onDraw(Canvas c){
   c.scale(getWidth()/100f,getHeight()/100f);
   p.setStyle(Paint.Style.FILL);p.setColor(INK);c.drawPath(bloom,p);
   p.setColor(warning?PEACH:MINT);p.setStrokeWidth(7);p.setStyle(Paint.Style.STROKE);
   if(warning){c.drawLine(50,33,50,53,p);c.drawPoint(50,66,p);}else c.drawPath(symbol,p);
   p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);
   for(int i=0;i<2;i++){
    c.save();c.translate(i==0?10:89,i==0?16:82);
    c.drawOval(-2,-9,2,9,p);c.drawOval(-8,-2,8,2,p);c.restore();
   }
  }
 }
}
