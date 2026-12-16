package app.hyperfix.android;

// Timing is measured on release. A second DOWN within 300 ms defers the single.
final class Gestures {
 enum Action { NONE, SINGLE, DOUBLE, LONG }
 // HyperOS starts its long press (Do Not Disturb) after 300 ms (MiAiKeyRule.getMiuiLongPressTimeoutMs).
 // Its timer starts when the event reaches system_server, slightly after the kernel time used here:
 // anything held 280 ms or more is left to HyperOS, so one press never runs both actions.
 static final long LONG_US = 280000;
 private long deadline = -1;
 private boolean second;
 private long firstUpUs;
 // False when no double action is set: a single fires on release, without the 300 ms wait.
 boolean doubleEnabled = true;
 long delay(long now) { return deadline < 0 ? Long.MAX_VALUE : Math.max(0,deadline-now); }
 int pollTimeout(long now,long end) {
  long wait=Math.min(Math.max(0,end-now),delay(now));
  return wait>Integer.MAX_VALUE?-1:(int)wait;
 }
 Action expire(long now) {
  if (delay(now) != 0) return Action.NONE;
  reset();
  return Action.SINGLE;
 }
 void reset() { deadline = -1; second = false; }
 void down(long timeUs) {
  if (deadline >= 0 && timeUs >= firstUpUs && timeUs-firstUpUs <= 300000) {
   second = true;
   deadline = -1;
  }
 }
 Action up(long timeUs, long durationUs, long now) {
  boolean twice = second;
  reset();
  if (durationUs < 0) return Action.NONE;
  if (durationUs >= LONG_US) return Action.LONG;
  if (twice) return Action.DOUBLE;
  if (!doubleEnabled) return Action.SINGLE;
  firstUpUs = timeUs;
  deadline = now + 300;
  return Action.NONE;
 }
}
