package kr.blackr.split.core;

/** The climate rail can need the shared media feed even when no widget page is open. */
public final class MediaUsePolicy {
    private MediaUsePolicy() {}
    public static boolean needsFeed(boolean ready,boolean priorityScreen,boolean pageVisible,boolean railVisible){
        return ready && !priorityScreen && (pageVisible || railVisible);
    }
}
