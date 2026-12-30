package app.hyperfix.android;

// Timing is measured on release. A second DOWN within 300 ms defers the single.
// Hold (KeyActions.Config.hold other than "system"): a timer armed at DOWN fires at 300 ms while the
// key is still down. The reader wakes for it through the poll timeout: no timer, no wakeup while idle.
final class Gestures {
 // HOLD: one-shot hold action. HOLD_START/HOLD_STOP: voice, STOP only after a START.
 // LONG: long press with no Hyperfix action (HyperOS, hold "none", or a voice hold read too late).
 enum Action { NONE, SINGLE, DOUBLE, LONG, HOLD, HOLD_START, HOLD_STOP }
 // Long press owner for one press, fixed at DOWN so a settings change never splits a gesture.
 enum Hold {
  SYSTEM, NONE, VOICE, ACTION;
  // Anything but "system" only when the AI key long press is free (AiPolicy.free()).
  static Hold of(String id, boolean free) {
   if (id == null || id.equals(Gestures.SYSTEM) || !free) return SYSTEM;
   if (id.equals("none")) return NONE;
   return id.equals(Gestures.VOICE) ? VOICE : ACTION;
  }
  boolean timed() { return this == VOICE || this == ACTION; }
 }
 static final String SYSTEM = "system", VOICE = "voice";
 // HyperOS starts its long press (Do Not Disturb) after 300 ms (MiAiKeyRule.getMiuiLongPressTimeoutMs).
 // Its timer starts when the event reaches system_server, slightly after the kernel time used here:
 // anything held 280 ms or more is left to HyperOS, so one press never runs both actions.
 static final long LONG_US = 280000;
 // Native hold threshold when Hyperfix owns the long press.
 static final long HOLD_MS = 300, HOLD_US = HOLD_MS * 1000;
 private long deadline = -1;
 private boolean second;
 private long firstUpUs;
 private Hold hold = Hold.SYSTEM;
 private long holdAt = -1;   // elapsedRealtime ms of the hold timer, -1 when not armed
 private boolean fired;      // the hold timer fired for the current press
 private boolean voice;      // a voice START was issued and still needs its STOP
 // False when no double action is set: a single fires on release, without the 300 ms wait.
 boolean doubleEnabled = true;

 long delay(long now) {
  long d = deadline < 0 ? Long.MAX_VALUE : Math.max(0, deadline - now);
  return holdAt < 0 ? d : Math.min(d, Math.max(0, holdAt - now));
 }
 int pollTimeout(long now,long end) {
  long wait=Math.min(Math.max(0,end-now),delay(now));
  return wait>Integer.MAX_VALUE?-1:(int)wait;
 }
 // Call until NONE after the pending events were read: a due single comes before a due hold.
 Action expire(long now) {
  if (deadline >= 0 && now >= deadline) { deadline = -1; second = false; return Action.SINGLE; }
  if (holdAt >= 0 && now >= holdAt) {
   holdAt = -1;
   fired = true;
   if (hold == Hold.VOICE) { voice = true; return Action.HOLD_START; }
   return Action.HOLD;
  }
  return Action.NONE;
 }
 // Drops the pending single and the hold timer (an ignored press). A started voice is kept: see cancel.
 void reset() { deadline = -1; second = false; holdAt = -1; }
 void down(long timeUs) {
  if (deadline >= 0 && timeUs >= firstUpUs && timeUs-firstUpUs <= 300000) {
   second = true;
   deadline = -1;
  }
 }
 // New press. Returns SINGLE when a pending single can no longer become a double, so it runs
 // before anything this press does.
 Action press(long timeUs, long now, Hold mode) {
  Action a = Action.NONE;
  if (deadline >= 0 && !(timeUs >= firstUpUs && timeUs - firstUpUs <= 300000)) {
   deadline = -1;
   second = false;
   a = Action.SINGLE;
  }
  down(timeUs);
  hold = mode == null ? Hold.SYSTEM : mode;
  fired = false;
  holdAt = hold.timed() ? now + HOLD_MS : -1;
  return a;
 }
 Action up(long timeUs, long durationUs, long now) {
  holdAt = -1;
  boolean twice = second, done = fired;
  fired = false;
  reset();
  if (voice) { voice = false; return Action.HOLD_STOP; }
  if (done) return Action.NONE;
  if (durationUs < 0) return Action.NONE;
  if (durationUs >= (hold == Hold.SYSTEM ? LONG_US : HOLD_US)) return hold == Hold.ACTION ? Action.HOLD : Action.LONG;
  if (twice) return Action.DOUBLE;
  if (!doubleEnabled) return Action.SINGLE;
  firstUpUs = timeUs;
  deadline = now + 300;
  return Action.NONE;
 }
 // The voice START was not sent (policy, lock, stop): the release then needs no STOP.
 void notStarted() { voice = false; }
 boolean voiceActive() { return voice; }
 Hold mode() { return hold; }
 // Forgets everything (lost events, listener stopped, error). True when a voice STOP is still owed.
 boolean cancel() {
  deadline = -1; second = false; holdAt = -1; fired = false;
  boolean v = voice;
  voice = false;
  return v;
 }

 // AI key (689) state from raw input events, with SYN_DROPPED: after a drop every key event is
 // ignored until SYN_REPORT, and a release without a known press is ignored (key held across the
 // drop or across a listener restart). Repeats (value 2) and other keys are ignored, never stored.
 static final class Key {
  static final int IGNORE = 0, PRESS = 1, RELEASE = 2, DROPPED = 3;
  static final int EV_SYN = 0, EV_KEY = 1, SYN_REPORT = 0, SYN_DROPPED = 3, CODE = 689;
  private boolean down, dropping;
  private long startUs, durationUs = -1;
  long startUs() { return startUs; }
  long durationUs() { return durationUs; }
  boolean isDown() { return down; }
  boolean shortPress() { return durationUs >= 0 && durationUs < LONG_US; }
  int feed(int type, int code, int value, long timeUs) {
   if (type == EV_SYN) {
    if (code == SYN_DROPPED) { dropping = true; down = false; durationUs = -1; return DROPPED; }
    if (code == SYN_REPORT) dropping = false;
    return IGNORE;
   }
   if (type != EV_KEY || code != CODE || dropping) return IGNORE;
   if (value == 1 && !down) { down = true; startUs = timeUs; durationUs = -1; return PRESS; }
   if (value == 0 && down) { down = false; durationUs = timeUs - startUs; return RELEASE; }
   return IGNORE;
  }
 }
}
