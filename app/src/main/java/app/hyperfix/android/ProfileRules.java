package app.hyperfix.android;

import java.util.*;

// A profile only grants selected protections. An unchecked option never revokes a manual grant.
final class ProfileRules {
 static final int WAKE=1,AURO=2,AUTO=4,POWER=8,ALL=15;
 static final int NEW=1,UPDATE=2,OTA=4;
 static final String[] LABELS={"Auto unstop","Aurogon FCM","Autostart","No battery restrictions"};
 static String describe(int mask){
  List<String> s=new ArrayList<>();
  for(int i=0;i<4;i++)if((mask&(1<<i))!=0)s.add(LABELS[i]);
  return s.isEmpty()?"No protections selected":String.join(" · ",s);
 }
 static final class Candidate {
  final String pkg,label;
  final long installed,updated;
  Candidate(String p,String l,long i,long u){pkg=p;label=l;installed=i;updated=u;}
  String stamp(int mask,String build){return mask+"|"+installed+"|"+updated+"|"+build;}
 }
 // Never interpret an absent baseline, a reinstall or a previously invisible app as an update.
 static int due(Candidate a,String saved,int flags,long since,int defaults,String build,boolean manual){
  if(manual||!FcmPolicy.valid(a.pkg)||a.installed<=0||a.updated<a.installed)return 0;
  if(saved==null)return (flags&NEW)!=0&&since>0&&a.installed>since&&defaults>0&&defaults<=ALL?defaults:0;
  String[] s=saved.split("[|]",4);
  if(s.length!=4||s[3].isEmpty())return 0;
  try{
   int mask=Integer.parseInt(s[0]);
   if(mask<=0||mask>ALL||Long.parseLong(s[1])!=a.installed)return 0;
   boolean update=(flags&UPDATE)!=0&&a.updated>Long.parseLong(s[2]);
   boolean ota=(flags&OTA)!=0&&!build.isEmpty()&&!build.equals(s[3]);
   return update||ota?mask:0;
  }catch(NumberFormatException e){return 0;}
 }
 static boolean fits(List<String> list,Collection<String> additions){
  Set<String> all=new HashSet<>(list);
  all.addAll(additions);
  return all.size()<=50;
 }
 interface Control {String call(String request)throws Exception;}
 // Unknown fields are never written. Verify the actual status returned by the worker.
 static boolean system(String pkg,int mask,Control control)throws Exception{
  if(!FcmPolicy.valid(pkg)||mask<=0||mask>ALL)return false;
  if((mask&(AUTO|POWER))==0)return true;
  String[] v=control.call("read:"+pkg).split("[|]",-1);
  if(v.length!=3||!"OK".equals(v[0]))return false;
  if((mask&AUTO)!=0&&!v[1].equals("allow")){
   if(!v[1].matches("ignore|mixed|deny|default|foreground"))return false;
   if(!control.call("autoOn:"+pkg).startsWith("OK|allow|"))return false;
  }
  if((mask&POWER)!=0&&!v[2].matches("system|exempt")){
   if(!v[2].equals("optimised"))return false;
   String result=control.call("powerOn:"+pkg);
   if(!result.startsWith("OK|")||!result.endsWith("|exempt"))return false;
  }
  return true;
 }
}
