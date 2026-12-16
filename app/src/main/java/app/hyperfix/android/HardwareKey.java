package app.hyperfix.android;

import java.nio.ByteBuffer;
import java.util.regex.Pattern;

final class HardwareKey {
 private static final Pattern NAME = Pattern.compile("(?m)^\\s*name:\\s*\"gpio-keys\"\\s*$");
 private static final Pattern LOCATION = Pattern.compile("(?m)^\\s*location:\\s*\"gpio-keys/input0\"\\s*$");
 private static final Pattern KEY = Pattern.compile("(?im)^\\s*KEY \\(0001\\):[^\\n]*\\b02b1\\b");

 static String physicalNode(String capabilities) {
  String found = null;
  for (String block : capabilities.split("(?m)^add device [0-9]+: ")) {
   String path = block.split("\\s", 2)[0];
   if (!path.matches("/dev/input/event[0-9]+") || !NAME.matcher(block).find()
       || !LOCATION.matcher(block).find() || !KEY.matcher(block).find()) continue;
   if (found != null) return null;
   found = path;
  }
  return found;
 }

 // Linux arm64 input_event: timeval (16 bytes), type, code, value.
 static final int SIZE = 24;
 static boolean remapping(String capabilities) {
  return capabilities.contains("xiaomi-ai-remapper/pass-through");
 }
 private boolean down;
 private long startUs, elapsedUs = -1;
 long durationUs() { return elapsedUs; }
 boolean isDown() { return down; }
 boolean shortPress() { return elapsedUs >= 0 && elapsedUs < Gestures.LONG_US; }
 boolean completed(ByteBuffer event) {
  if (event.remaining() != SIZE || event.getShort(16) != 1 || event.getShort(18) != 689) return false;
  int value = event.getInt(20);
  long timeUs = event.getLong(0) * 1000000L + event.getLong(8);
  if (value == 1 && !down) {
   startUs = timeUs;
   elapsedUs = -1;
   down = true;
  }
  if (value != 0 || !down) return false;
  elapsedUs = timeUs - startUs;
  down = false;
  return true;
 }
}
