package app.hyperfix.android;

class FcmCheck {
 public static void main(String[] args)throws Exception{
  System.out.println(FcmStatus.report(command -> {
   String[] full=new String[command.length+4];
   full[0]="adb";full[1]="-s";full[2]=args[0];full[3]="shell";
   System.arraycopy(command,0,full,4,command.length);
   return Report.read(full);
  }));
 }
}
