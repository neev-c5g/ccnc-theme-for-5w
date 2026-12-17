package kr.blackr.split.hook;

/** Exercises centering against the whole display rather than the split navigation area. */
public final class AppsPickerGeometryTest {
    private static void expect(AppsPickerGeometry.Action wanted, AppsPickerGeometry.Action actual) {
        if (wanted!=actual) throw new AssertionError("expected "+wanted+" but was "+actual);
    }
    public static void main(String[] args) {
        // Vehicle's reported 920px dialog centered in a 1280px navigation area.
        expect(AppsPickerGeometry.Action.ADJUST,AppsPickerGeometry.next(1920,720,920,372,180,174,false,true));
        // The first frame after setAttributes can still show the old position.
        expect(AppsPickerGeometry.Action.WAIT,AppsPickerGeometry.next(1920,720,920,372,180,174,true,true));
        // Only the display-centered frame is accepted.
        expect(AppsPickerGeometry.Action.ACCEPT,AppsPickerGeometry.next(1920,720,920,372,500,174,true,true));
        // If the window manager never repositions, fail closed at the deadline.
        expect(AppsPickerGeometry.Action.REJECT,AppsPickerGeometry.next(1920,720,920,372,180,174,true,false));
        expect(AppsPickerGeometry.Action.WAIT,AppsPickerGeometry.next(1920,720,0,0,0,0,false,true));
        expect(AppsPickerGeometry.Action.WAIT,AppsPickerGeometry.next(1920,720,919,372,500,174,true,true));
        expect(AppsPickerGeometry.Action.ACCEPT,AppsPickerGeometry.next(800,720,752,372,24,174,false,true));
        // Both the modal window and its content must be positioned over the whole display.
        expect(AppsPickerGeometry.Action.ACCEPT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,0,0,920,372,500,174,false,true));
        expect(AppsPickerGeometry.Action.ADJUST,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,-640,0,920,372,-140,174,false,true));
        expect(AppsPickerGeometry.Action.WAIT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,-640,0,920,372,-140,174,true,true));
        expect(AppsPickerGeometry.Action.REJECT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,-640,0,920,372,-140,174,true,false));
        expect(AppsPickerGeometry.Action.WAIT,AppsPickerGeometry.nextFullscreen(1920,720,1280,720,0,0,920,372,180,174,false,true));
        expect(AppsPickerGeometry.Action.WAIT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,0,0,920,372,180,174,false,true));
        if(!AppsPickerGeometry.correctionAvailable(0,0,1000))throw new AssertionError("first correction");
        if(AppsPickerGeometry.correctionAvailable(1,1000,1199))throw new AssertionError("retry too soon");
        if(!AppsPickerGeometry.correctionAvailable(1,1000,1200))throw new AssertionError("remaining error must be retried");
        if(AppsPickerGeometry.correctionAvailable(3,1000,1500))throw new AssertionError("bounded corrections");
        // On the vehicle the first move changed x=-640 to -320. Correct once more.
        expect(AppsPickerGeometry.Action.ADJUST,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,-320,0,920,372,180,174,false,true));
        expect(AppsPickerGeometry.Action.ACCEPT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,0,0,920,372,500,174,true,true));
        // Pleos sheet (car 2026-12-16: content=900x344@190,376 in a frame at -320 was rejected).
        expect(AppsPickerGeometry.Action.ADJUST,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,-320,0,900,344,190,376,false,true));
        expect(AppsPickerGeometry.Action.ACCEPT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,0,0,900,344,510,376,true,true));
        expect(AppsPickerGeometry.Action.ACCEPT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,0,0,900,344,510,600,true,true));
        expect(AppsPickerGeometry.Action.WAIT,AppsPickerGeometry.nextFullscreen(1920,720,1920,720,0,0,900,344,190,376,true,true));
        System.out.println("AppsPickerGeometryTest passed");
    }
}
