package kr.blackr.split.core;
/** Short-lived coordination state; access is serialized by the provider. */
public final class PhoneBridgeState {
 public static final long TTL_MS=2500;
 private long phoneAt=-1,panelAt=-1,hostAt=-1,commandAt=-1,sequence;
 private int capabilities,command;
 private String caller="";
 private int privacy=-1;
 private long session;
 private static boolean fresh(long now,long at){return at>=0&&now>=at&&now-at<=TTL_MS;}
 public void phoneHeartbeat(long now,int mask,String displayedCaller,int privacyState,long callSession){phoneAt=now;int newCaps=callSession>0?mask&15:0;long nextSession=newCaps==0?0:callSession;if(nextSession!=session){panelAt=-1;command=0;commandAt=-1;session=nextSession;}capabilities=newCaps;caller=capabilities!=0&&displayedCaller!=null&&displayedCaller.length()<=80?displayedCaller:"";privacy=capabilities!=0&&(privacyState==0||privacyState==1)?privacyState:-1;if(capabilities==0){panelAt=-1;command=0;}}
 public void phoneHeartbeat(long now,int mask,String displayedCaller,int privacyState){phoneHeartbeat(now,mask,displayedCaller,privacyState,mask==0?0:1);}
 public void phoneHeartbeat(long now,int mask,String displayedCaller){phoneHeartbeat(now,mask,displayedCaller,-1);}
 public void phoneHeartbeat(long now,int mask){phoneHeartbeat(now,mask,null);}
 public String caller(long now){if(capabilities(now)==0){caller="";return "";}return caller;}
 public int privacy(long now){if(capabilities(now)==0){privacy=-1;return -1;}return privacy;}
 public void panelHeartbeat(long now,boolean ready,long callSession){boolean accepted=ready&&callSession>0&&callSession==session&&capabilities(now)!=0;panelAt=accepted?now:-1;if(!accepted)command=0;}
 public void panelHeartbeat(long now,boolean ready){panelHeartbeat(now,ready,session);}
 public void hostHeartbeat(long now,boolean willing){hostAt=willing?now:-1;}
 public boolean hostAvailable(long now){return fresh(now,hostAt);}
 public int capabilities(long now){return fresh(now,phoneAt)?capabilities:0;}
 public long session(long now){return capabilities(now)==0?0:session;}
 public boolean panelReady(long now){return capabilities(now)!=0&&fresh(now,panelAt);}
 /** Action is 1..4, corresponding to capability bit 0..3. */
 public long enqueue(long now,int action,long callSession){if(callSession<=0||callSession!=session(now)||action<1||action>4||!panelReady(now)||(capabilities(now)&(1<<(action-1)))==0||command!=0)return 0;command=action;commandAt=now;return ++sequence;}
 public long enqueue(long now,int action){return enqueue(now,action,session);}
 public int take(long now){int result=panelReady(now)&&fresh(now,commandAt)&&command>0&&(capabilities(now)&(1<<(command-1)))!=0?command:0;command=0;commandAt=-1;return result;}
}
