package kr.blackr.split.climate;

import java.lang.reflect.Method;

public final class StockClimateFeedTest {
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }

    public static final class Status {
        boolean failHeat,failUnit,failAir;
        int unit=1;
        public int getTempUnit(){if(failUnit)throw new IllegalStateException();return unit;}
        public float getPsTempC(){return 21f;}
        public float getPsTempF(){return 70f;}
        public int getHeatOnOff(){if(failHeat)throw new IllegalStateException();return 1;}
        public int getArClnIND(){if(failAir)throw new IllegalStateException();return 2;}
        public int getAuto(){return 1;}
        public int getAutoStep(){return 3;}
        public int getModeDrive(){return 4;}
        public int getIntake(){return 2;}
    }
    private static float normalRaw(int flag){
        switch(flag){case 13:return 1f;case 2:return 22f;case 5:return 2f;case 9:return 1f;case 22:return 0f;case 10:return 0f;default:return -1f;}
    }
    private static void partialSampleTests(){
        Status status=new Status();
        StockClimateFeed.Values v=new StockClimateFeed.Values();
        StockClimateFeed.sampleFields(v,flag->{if(flag==2||flag==9)throw new IllegalStateException();return normalRaw(flag);},status);
        check(Float.isNaN(v.driver)&&v.ac==-1);
        check(v.unit==1&&v.fan==1&&v.passenger==21f&&v.heat==1&&v.air==1&&v.autoLevel==2&&v.outlet==4&&v.intake==2);
        status.failHeat=true;status.failUnit=true;status.failAir=true;
        v=new StockClimateFeed.Values();
        StockClimateFeed.sampleFields(v,StockClimateFeedTest::normalRaw,status);
        check(v.driver==22f&&v.ac==1&&Float.isNaN(v.passenger)&&v.heat==-1&&v.air==-1);
        check(v.auto==1&&v.autoLevel==2&&v.outlet==4&&v.intake==2);
        status.failHeat=false;status.failUnit=false;status.failAir=false;status.unit=2;
        v=new StockClimateFeed.Values();
        StockClimateFeed.sampleFields(v,StockClimateFeedTest::normalRaw,status);
        check(Float.isNaN(v.passenger)&&v.heat==1&&v.air==1&&v.outlet==4);
        v=new StockClimateFeed.Values();
        StockClimateFeed.sampleFields(v,flag->{throw new IllegalStateException();},status);
        check(v.unit==-1&&v.fan==-1&&v.ac==-1&&v.heat==-1&&v.air==-1&&v.auto==-1&&v.outlet==-1&&v.intake==-1);
    }

    public static void main(String[] args) throws Exception {
        partialSampleTests();
        Method allowed=StockClimateFeed.class.getDeclaredMethod("allowed",int.class,int.class,StockClimateFeed.Values.class,long.class);
        allowed.setAccessible(true);
        StockClimateFeed.Values value=new StockClimateFeed.Values();
        check(StockClimateFeed.fanLevel(0)==0);
        check(StockClimateFeed.fanLevel(1)==0);
        for(int i=1;i<=8;i++)check(StockClimateFeed.fanLevel(i+1)==i);
        check(StockClimateFeed.fanLevel(10)==-1);
        check(StockClimateFeed.fanLevel(2.5f)==-1);
        check(StockClimateFeed.fanLevel(Float.NaN)==-1);
        check(StockClimateFeed.fanCommandFlag(4,2,1)==51);
        check(StockClimateFeed.fanCommandFlag(4,2,2)==4);
        check(StockClimateFeed.fanCommandFlag(4,1,1)==4);
        check(StockClimateFeed.fanCommandFlag(9,2,1)==9);
        value.sampledAt=1000;
        value.fan=8;
        value.ac=1;
        check(!(Boolean)allowed.invoke(null,4,1,value,1100L));
        check((Boolean)allowed.invoke(null,4,2,value,1100L));
        check((Boolean)allowed.invoke(null,9,0,value,1100L));
        check(!(Boolean)allowed.invoke(null,9,0,value,3501L));
        check(!(Boolean)allowed.invoke(null,9,0,value,999L));
        check(!(Boolean)allowed.invoke(null,50,1,value,1100L));
        value.driver=22f;value.passenger=22f;value.unit=1;value.fan=2;
        for(int flag:new int[]{50,49,4}) {
            check((Boolean)allowed.invoke(null,flag,1,value,1100L));
            check((Boolean)allowed.invoke(null,flag,2,value,1100L));
            check(!(Boolean)allowed.invoke(null,flag,3,value,1100L));
            check(!(Boolean)allowed.invoke(null,flag,1,value,3501L));
        }
        // At the confirmed Celsius minimum, the down hit target and command
        // guard share one policy. Up remains available, including at 30 °C:
        // stock upper limits depend on model and market.
        value.driver=17f;value.passenger=17f;
        for(int flag:new int[]{50,49}) {
            check(!(Boolean)allowed.invoke(null,flag,2,value,1100L));
            check((Boolean)allowed.invoke(null,flag,1,value,1100L));
        }
        value.driver=17.5f;value.passenger=30f;
        check((Boolean)allowed.invoke(null,50,2,value,1100L));
        check((Boolean)allowed.invoke(null,49,1,value,1100L));
        value.unit=2;value.driver=60f;
        check((Boolean)allowed.invoke(null,50,2,value,1100L));
        check(!StockClimateFeed.temperatureStepAllowed(1,Float.NaN,1));
        check(!StockClimateFeed.temperatureStepAllowed(1,Float.POSITIVE_INFINITY,1));
        check(!StockClimateFeed.temperatureStepAllowed(1,22f,3));
        value.unit=1;value.driver=22f;value.passenger=22f;
        value.fan=0;
        check((Boolean)allowed.invoke(null,4,1,value,1100L));
        check(!(Boolean)allowed.invoke(null,4,2,value,1100L));
        check(ClimateRail.insideHit(0,0,80,35));
        check(ClimateRail.insideHit(79,34,80,35));
        check(!ClimateRail.insideHit(80,34,80,35));
        check(!ClimateRail.insideHit(40,35,80,35));
        check(!ClimateRail.insideHit(-1,10,80,35));
        check(!(Boolean)allowed.invoke(null,22,3,value,1100L));
        check(!(Boolean)allowed.invoke(null,7,1,value,1100L));
        value.air=0;
        check((Boolean)allowed.invoke(null,7,1,value,1100L));
        check(!(Boolean)allowed.invoke(null,7,2,value,1100L));
        check(!(Boolean)allowed.invoke(null,7,1,value,3501L));
        check(!(Boolean)allowed.invoke(null,8,1,value,1100L));
        value.auto=1;
        check((Boolean)allowed.invoke(null,8,1,value,1100L));
        check(!(Boolean)allowed.invoke(null,8,0,value,1100L));
        check(!(Boolean)allowed.invoke(null,8,1,value,3501L));
        check(StockClimateFeed.autoLevel(1,4)==1);
        check(StockClimateFeed.autoLevel(1,3)==2);
        check(StockClimateFeed.autoLevel(1,2)==3);
        check(StockClimateFeed.autoLevel(0,4)==0);
        check(StockClimateFeed.autoLevel(1,1)==-1);
        check(StockClimateFeed.autoLevel(-1,4)==-1);
        check(!(Boolean)allowed.invoke(null,6,1,value,1100L));
        value.outlet=1;
        check((Boolean)allowed.invoke(null,6,3,value,1100L));
        check(!(Boolean)allowed.invoke(null,6,5,value,1100L));
        check(!(Boolean)allowed.invoke(null,6,3,value,3501L));
        check(ClimateRail.nextOutlet(1)==3);
        check(ClimateRail.nextOutlet(3)==2);
        check(ClimateRail.nextOutlet(2)==4);
        check(ClimateRail.nextOutlet(4)==1);
        check(ClimateRail.nextOutlet(10)==4);
        check(ClimateRail.nextOutlet(-1)==-1);
        // Every ordinary transition uses the OEM outlet command range; the
        // separate FRONT defroster is never a member of the direction cycle.
        int direction=1;
        for(int expected:new int[]{3,2,4,1}){
            int target=ClimateRail.nextOutlet(direction);
            check(target==expected);
            value.outlet=direction;
            check((Boolean)allowed.invoke(null,6,target,value,1100L));
            direction=target;
        }
        // An externally activated FRONT mode can return to a normal outlet by
        // the outlet API without explicitly sending a FRONT toggle.
        value.outlet=10;
        check((Boolean)allowed.invoke(null,6,ClimateRail.nextOutlet(10),value,1100L));
        check(!(Boolean)allowed.invoke(null,11,1,value,1100L));
        value.intake=1;
        check((Boolean)allowed.invoke(null,11,0,value,1100L));
        check(!(Boolean)allowed.invoke(null,11,1,value,1100L));
        value.intake=2;
        check((Boolean)allowed.invoke(null,11,1,value,1100L));
        check(!(Boolean)allowed.invoke(null,11,0,value,1100L));
        check(!(Boolean)allowed.invoke(null,11,1,value,3501L));
        value.intake=3;
        check(!(Boolean)allowed.invoke(null,11,0,value,1100L));
        value.rear=0;
        check(StockClimateFeed.canSetRear(value,value,0,1100,false,true));
        check(!StockClimateFeed.canSetRear(value,value,1,1100,false,true));
        check(!StockClimateFeed.canSetRear(value,value,0,1100,true,true));
        check(!StockClimateFeed.canSetRear(value,value,0,1100,false,false));
        check(!StockClimateFeed.canSetRear(value,value,0,3501,false,true));
        value.rear=-1;
        check(!StockClimateFeed.canSetRear(value,value,-1,1100,false,true));
    }
}
