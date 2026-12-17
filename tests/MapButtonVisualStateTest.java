package dev.neev.ccnc_media;

public final class MapButtonVisualStateTest {
    private static void expect(int expected,int ink,int bg,int pos,int neg,int n){
        int actual=MapButtonVisualState.classify(ink,bg,pos,neg,n);
        if(actual!=expected)throw new AssertionError("state="+actual+" ink="+ink+" bg="+bg);
    }
    public static void main(String[] args){
        // Actual four-slot samples: all disabled during loading, then three
        // become enabled while waypoint remains unavailable.
        expect(0,161,229,0,48,48); expect(1,58,229,0,48,48);
        expect(1,60,228,0,48,48); expect(0,162,229,0,48,48);
        expect(0,84,48,48,0,48); expect(1,229,49,48,0,48);
        expect(1,227,50,48,0,48); expect(0,87,52,48,0,48);
        // In-between animation, unsupported palettes, incorrect label pattern,
        // and missing samples must not be interpreted as enabled.
        expect(-1,115,229,0,48,48); expect(-1,150,48,48,0,48);
        expect(-1,58,200,0,48,48); expect(-1,58,229,4,42,48);
        expect(-1,58,229,0,47,47); expect(-1,229,49,1,44,48);
        MapButtonPending pending=new MapButtonPending(1200);
        if(pending.active(50))throw new AssertionError("initially absent");
        pending.start(50);
        if(!pending.active(50)||!pending.active(1249)||pending.active(1250))throw new AssertionError("bounded pending");
        pending.clear();if(pending.active(60))throw new AssertionError("clear pending on scene exit");
        System.out.println("PASS: calibrated map button states and unknown fallback");
    }
}
