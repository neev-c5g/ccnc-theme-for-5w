package dev.neev.ccnc_media;

/** Reports only the actual camera view; it never infers gear or a missing window. */
final class CameraVisibilityPolicy {
    static final int UNKNOWN=-1,HIDDEN=0,VISIBLE=1;
    static int classify(boolean matched,boolean attached,int viewVisibility,int windowVisibility,boolean shown){
        if(!matched || !attached)return UNKNOWN;
        // Android View constants: VISIBLE=0, INVISIBLE=4, GONE=8.
        if((viewVisibility==4 || viewVisibility==8) && !shown)return HIDDEN;
        if(viewVisibility==0 && windowVisibility==0 && shown)return VISIBLE;
        // Inconsistent intermediate values are common during a visibility change.
        return UNKNOWN;
    }
    private CameraVisibilityPolicy(){}
}
