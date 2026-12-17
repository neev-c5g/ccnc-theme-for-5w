package kr.blackr.split.hook;

/** Owns only the stock handle's visibility while a replacement covers its input area. */
final class StockGripInputLease {
    interface Target {
        boolean valid();
        boolean attached();
        float alpha();
        void alpha(float value);
    }
    private final Target target;
    private final float originalAlpha;
    private boolean pending;
    private boolean acquired;

    StockGripInputLease(Target target){
        this.target=target;
        originalAlpha=target.alpha();
    }
    boolean acquire(){
        if(!target.valid()||!target.attached()||originalAlpha<=0f)return false;
        pending=true;
        try{
            target.alpha(0f);
            acquired=true;
            return true;
        }catch(RuntimeException failure){
            release();
            return false;
        }
    }
    boolean release(){
        if(!pending)return true;
        if(!target.valid()){
            pending=false;acquired=false;
            return true;
        }
        try{if(target.alpha()==0f)target.alpha(originalAlpha);}
        catch(RuntimeException failure){return false;}
        pending=false;acquired=false;
        return true;
    }
    boolean pending(){return pending;}
    boolean acquired(){return acquired;}
}
