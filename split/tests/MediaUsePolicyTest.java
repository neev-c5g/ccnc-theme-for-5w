package kr.blackr.split.core;

/** A folded panel must not stop the independently visible rail's media control. */
public final class MediaUsePolicyTest {
    private static void expect(boolean actual,boolean expected){if(actual!=expected)throw new AssertionError();}
    public static void main(String[] args){
        expect(MediaUsePolicy.needsFeed(true,false,false,true),true); // standalone rail
        expect(MediaUsePolicy.needsFeed(true,false,true,false),true); // selected media page
        expect(MediaUsePolicy.needsFeed(true,false,true,true),true);
        expect(MediaUsePolicy.needsFeed(true,false,false,false),false);
        expect(MediaUsePolicy.needsFeed(true,true,false,true),false); // call/priority screen
        expect(MediaUsePolicy.needsFeed(false,false,true,true),false); // disabled or stale config
    }
}
