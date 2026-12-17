package kr.blackr.split.hook;
import kr.blackr.split.climate.ClimateCard;
/** Exercise actual close runnable and ownership against cancel/reopen order. */
public final class ClimatePopupFinishTest {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        StockPanelEntry owner=new StockPanelEntry(); ClimateCard first=new ClimateCard(); owner.current=first;
        owner.ownership.openedForPopup(1000);
        long firstToken=owner.ownership.requestClose(1100,true,true);
        Runnable animation=new ClimatePopupFinish(owner,first,firstToken);
        Runnable fallback=new ClimatePopupFinish(owner,first,firstToken);
        check(!owner.ownership.shouldClose(1350,1,false));
        owner.now=1400;fallback.run();check(owner.cleaned==1 && owner.ownership.shouldClose(1400,1,false));
        animation.run();check(owner.cleaned==1);
        owner.ownership.release();

        owner.ownership.openedForPopup(2000);
        long old=owner.ownership.requestClose(2100,true,true);
        Runnable oldCallback=new ClimatePopupFinish(owner,first,old);
        owner.ownership.keepForNewPopup();owner.request=10;
        ClimateCard newer=new ClimateCard();owner.current=newer;
        oldCallback.run();check(owner.cleaned==1);
        owner.request=0;long next=owner.ownership.requestClose(2200,true,true);
        oldCallback.run();check(owner.cleaned==1 && !owner.ownership.shouldClose(2500,1,false));
        owner.now=2500;new ClimatePopupFinish(owner,newer,next).run();
        check(owner.cleaned==2 && owner.ownership.shouldClose(2500,1,false));
        owner.ownership.release();

        // An already-open widget has no ownership and remains open.
        long unowned=owner.ownership.requestClose(3000,true,true);
        owner.now=3300;new ClimatePopupFinish(owner,newer,unowned).run();
        check(owner.cleaned==3 && !owner.ownership.shouldClose(3500,1,false));
        System.out.println("ClimatePopupFinishTest passed");
    }
}
