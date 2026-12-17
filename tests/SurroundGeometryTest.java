package dev.neev.ccnc_media;

public final class SurroundGeometryTest {
    public static void main(String[] args) {
        SurroundGeometry box=SurroundGeometry.create(1920,720,1280,0,1920,720);
        if (box==null || box.x!=1280 || box.y!=0 || box.width!=640 || box.height!=720) throw new AssertionError("right panel geometry");
        if (SurroundGeometry.create(1920,720,-1,0,640,720)!=null) throw new AssertionError("negative origin");
        if (SurroundGeometry.create(1920,720,1280,0,1921,720)!=null) throw new AssertionError("outside display");
        if (SurroundGeometry.create(1920,720,1280,0,1280,720)!=null) throw new AssertionError("empty panel");
        if (SurroundGeometry.create(0,720,0,0,1,1)!=null) throw new AssertionError("unknown display");
        System.out.println("surround geometry checks passed");
    }
}
