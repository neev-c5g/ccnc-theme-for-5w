package kr.blackr.split.hook;
/** Lifecycle policy for an opt-in panel reservation. Not connected to live state. */
public final class PanelLeaseCoordinator {
 public interface Window { boolean acquire(); boolean release(); }
 public interface Clock { long now(); }
 public enum State { IDLE, WAIT_VERIFY, SAFE, RESTORING }
 private final Window window;private final Clock clock;private final long timeout;
 private State state=State.IDLE;private long deadline;
 public PanelLeaseCoordinator(Window window,Clock clock,long timeout){if(window==null||clock==null||timeout<=0)throw new IllegalArgumentException();this.window=window;this.clock=clock;this.timeout=timeout;}
 public State state(){return state;}
 public boolean begin(boolean themeReady,boolean panelOpen,boolean stockPriority){
  if(state!=State.IDLE||!themeReady||!panelOpen||stockPriority)return false;
  if(!window.acquire())return false;deadline=clock.now()+timeout;state=State.WAIT_VERIFY;return true;
 }
 public boolean verified(boolean screenAndInputSafe){
  if(state!=State.WAIT_VERIFY)return false;
  if(!screenAndInputSafe||clock.now()>=deadline){restore();return false;}
  state=State.SAFE;deadline=clock.now()+timeout;return true;
 }
 public boolean renew(boolean themeReady,boolean panelOpen,boolean stockPriority,boolean screenAndInputSafe){
  if(state!=State.SAFE)return false;
  if(!themeReady||!panelOpen||stockPriority||!screenAndInputSafe||clock.now()>=deadline){restore();return false;}
  deadline=clock.now()+timeout;return true;
 }
 public void tick(){if(state==State.RESTORING||(state!=State.IDLE&&clock.now()>=deadline))restore();}
 public void stop(){if(state!=State.IDLE)restore();}
 private void restore(){state=State.RESTORING;if(window.release()){state=State.IDLE;deadline=0;}}
}
