package dev.neev.ccnc_media;

public final class CameraVisibilityPolicyTest {
    static void check(int actual,int expected,String detail){if(actual!=expected)throw new AssertionError(detail+": "+actual);}
    public static void main(String[] args){
        check(CameraVisibilityPolicy.classify(true,true,8,0,false),CameraVisibilityPolicy.HIDDEN,"observed hidden view");
        check(CameraVisibilityPolicy.classify(true,true,4,0,false),CameraVisibilityPolicy.HIDDEN,"invisible view");
        check(CameraVisibilityPolicy.classify(true,true,0,0,true),CameraVisibilityPolicy.VISIBLE,"shown view");
        check(CameraVisibilityPolicy.classify(false,true,8,0,false),CameraVisibilityPolicy.UNKNOWN,"unmatched window");
        check(CameraVisibilityPolicy.classify(true,false,8,0,false),CameraVisibilityPolicy.UNKNOWN,"detached window");
        check(CameraVisibilityPolicy.classify(true,true,0,0,false),CameraVisibilityPolicy.UNKNOWN,"visibility transition");
        check(CameraVisibilityPolicy.classify(true,true,0,8,false),CameraVisibilityPolicy.UNKNOWN,"hidden window with visible view");
        check(CameraVisibilityPolicy.classify(true,true,8,0,true),CameraVisibilityPolicy.UNKNOWN,"inconsistent hidden view");
        System.out.println("CameraVisibilityPolicy tests passed");
    }
}
