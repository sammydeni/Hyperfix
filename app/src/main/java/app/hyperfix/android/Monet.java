package app.hyperfix.android;
import java.util.*;
import java.util.regex.*;

// Monet palette in Settings.Secure theme_customization_overlay_packages.
// The worker writes only values built here from a validated spec
// "source|style|palette|both"; it never forwards JSON or shell text.
final class Monet {
 static final String KEY="theme_customization_overlay_packages";
 static final String P="android.theme.customization.";
 // Styles found in the MiuiSystemUI of HyperOS 4.0.33.
 static final String[] STYLES={"TONAL_SPOT","VIBRANT","EXPRESSIVE","RAINBOW","FRUIT_SALAD","CONTENT","FIDELITY","NEUTRAL"};
 static final String[] STYLE_NAMES={"Tonal spot (default)","Vibrant","Expressive","Rainbow","Fruit salad","Content","Fidelity","Neutral"};
 private static final Pattern FIELD=Pattern.compile("\"([A-Za-z0-9_.]+)\"\\s*:\\s*\"([^\"]*)\"");
 private static final Pattern HEX=Pattern.compile("[0-9A-Fa-f]{6}");

 static Map<String,String> fields(String json){
  Map<String,String> m=new HashMap<>();
  if(json==null)return m;
  Matcher x=FIELD.matcher(json);
  while(x.find())m.put(x.group(1),x.group(2));
  return m;
 }

 // Current setting -> spec, or null when it cannot be represented safely.
 static String spec(String json){
  Map<String,String> m=fields(json);
  String source=m.get(P+"color_source"),style=m.getOrDefault(P+"theme_style","TONAL_SPOT");
  String palette=m.getOrDefault(P+"system_palette",""),both=m.getOrDefault(P+"color_both","1");
  if(source==null)source="home_wallpaper";
  return valid(source,style,palette,both)?source+"|"+style+"|"+palette.toUpperCase(Locale.ROOT)+"|"+both:null;
 }

 static String json(String spec,long now){
  if(spec==null)return null;
  String[] s=(spec+"|||").split("\\|",-1);
  String source=s[0],style=s[1],palette=s[2].toUpperCase(Locale.ROOT),both=s[3].isEmpty()?"1":s[3];
  if(!valid(source,style,palette,both))return null;
  StringBuilder b=new StringBuilder("{");
  b.append('"').append(P).append("color_source\":\"").append(source).append("\",");
  b.append('"').append(P).append("theme_style\":\"").append(style).append("\",");
  b.append('"').append(P).append("color_both\":\"").append(both).append("\",");
  if(source.equals("preset"))b.append('"').append(P).append("system_palette\":\"").append(palette).append("\",");
  return b.append("\"_applied_timestamp\":").append(now).append('}').toString();
 }

 private static boolean valid(String source,String style,String palette,String both){
  if(!Arrays.asList(STYLES).contains(style) || !(both.equals("0")||both.equals("1")))return false;
  if(source.equals("preset"))return HEX.matcher(palette).matches();
  return (source.equals("home_wallpaper")||source.equals("lock_wallpaper")) && palette.isEmpty();
 }

 static String describe(String json){
  String spec=spec(json);
  if(json==null || json.trim().isEmpty() || json.trim().equals("null"))return "Wallpaper colours (system default)";
  if(spec==null)return "Unrecognised setting, it will not be changed.";
  String[] s=spec.split("\\|",-1);
  String style=s[1];
  for(int i=0;i<STYLES.length;i++)if(STYLES[i].equals(style))style=STYLE_NAMES[i];
  String source=s[0].equals("preset")?"Fixed colour #"+s[2]:s[0].equals("lock_wallpaper")?"Lock screen wallpaper colours":"Wallpaper colours";
  return source+" · style "+style;
 }

 static String with(String spec,String source,String style,String palette){
  String[] s=(spec==null?"home_wallpaper|TONAL_SPOT||1":spec+"|||").split("\\|",-1);
  if(source!=null){s[0]=source;s[2]=palette==null?"":palette;}
  if(style!=null)s[1]=style;
  return s[0]+"|"+s[1]+"|"+s[2]+"|"+(s[3].isEmpty()?"1":s[3]);
 }
}
