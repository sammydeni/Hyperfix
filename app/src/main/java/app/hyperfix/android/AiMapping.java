package app.hyperfix.android;

// Only the owner profile and the two values verified on M610BB. Never write global zen_mode.
final class AiMapping {
 static final String KEY="long_press_mi_ai_key", ORIGINAL="zen_mode", FREE="none";
 private static final String SETTINGS="/system/bin/settings";
 static String read(FcmStatus.Query q)throws Exception{
  String value=q.read(SETTINGS,"--user","0","get","system",KEY).trim();
  return ORIGINAL.equals(value)||FREE.equals(value)?value:"unknown";
 }
 static synchronized String handle(FcmStatus.Query q,String op)throws Exception{
  if(!"0".equals(q.read("/system/bin/am","get-current-user").trim()))return "unknown";
  String current=read(q);
  if("read".equals(op))return current;
  boolean release="release".equals(op);
  if(!release && !"restore".equals(op))return "unknown";
  if(!current.equals(release?ORIGINAL:FREE))return "changed";
  String next=release?FREE:ORIGINAL;
  q.read(SETTINGS,"--user","0","put","system",KEY,next);
  return read(q).equals(next)?next:"failed";
 }
}
