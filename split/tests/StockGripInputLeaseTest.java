package kr.blackr.split.hook;

public final class StockGripInputLeaseTest {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    private static final class Window implements StockGripInputLease.Target {
        boolean valid=true,attached=true,failBefore,failAfter;
        int flags=0x308;
        float alpha=1f;
        public boolean valid(){return valid;}
        public boolean attached(){return attached;}
        public float alpha(){return alpha;}
        public void alpha(float value){
            if(failBefore){failBefore=false;throw new IllegalStateException();}
            alpha=value;
            if(failAfter){failAfter=false;throw new IllegalStateException();}
        }
    }
    public static void main(String[] args){
        Window invalid=new Window();invalid.valid=false;
        StockGripInputLease skipped=new StockGripInputLease(invalid);
        check(!skipped.acquire()&&invalid.flags==0x308&&invalid.alpha==1f);

        Window stock=new Window();StockGripInputLease lease=new StockGripInputLease(stock);
        check(lease.acquire()&&stock.alpha==0f&&stock.flags==0x308);
        stock.flags|=0x2000;
        check(lease.release()&&stock.alpha==1f&&stock.flags==0x2308);

        Window externallyChanged=new Window();StockGripInputLease changed=new StockGripInputLease(externallyChanged);
        check(changed.acquire());externallyChanged.alpha=.4f;
        check(changed.release()&&externallyChanged.alpha==.4f);

        Window partial=new Window();partial.failAfter=true;
        StockGripInputLease failedAcquire=new StockGripInputLease(partial);
        check(!failedAcquire.acquire()&&!failedAcquire.pending());
        check(partial.flags==0x308&&partial.alpha==1f);

        Window retry=new Window();StockGripInputLease failedRelease=new StockGripInputLease(retry);
        check(failedRelease.acquire());retry.failBefore=true;
        check(!failedRelease.release()&&failedRelease.pending()&&retry.alpha==0f);
        check(failedRelease.release()&&!failedRelease.pending()&&retry.alpha==1f);

        Window detached=new Window();StockGripInputLease detachLease=new StockGripInputLease(detached);
        check(detachLease.acquire());detached.attached=false;
        check(detachLease.release()&&detached.alpha==1f);

        Window replaced=new Window();StockGripInputLease replacedLease=new StockGripInputLease(replaced);
        check(replacedLease.acquire());replaced.valid=false;float oldAlpha=replaced.alpha;
        check(replacedLease.release()&&replaced.flags==0x308&&replaced.alpha==oldAlpha);

        int screen=1920,stockLeft=1840,stockWidth=80;
        check(StockGripGeometry.atRightEdge(1920,720,1840,264,80,192));
        check(!StockGripGeometry.atRightEdge(1920,720,1839,264,80,192));
        check(!StockGripGeometry.atRightEdge(1920,720,1840,600,80,192));
        int closedRight=StockGripGeometry.right(screen,stockLeft,stockWidth,0);
        int closedLeft=screen-closedRight-StockGripGeometry.width(false);
        check(closedLeft==1840&&screen-closedRight==1920);
        int openRight=StockGripGeometry.right(screen,stockLeft,stockWidth,76);
        int openEdge=screen-openRight;
        check(openEdge==1844&&openEdge-StockGripGeometry.width(true)<=1840);
        check(openEdge+76==1920);
    }
}
