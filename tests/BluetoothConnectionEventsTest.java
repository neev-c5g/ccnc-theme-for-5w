package dev.neev.ccnc_media;

public final class BluetoothConnectionEventsTest {
    private static void require(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        BluetoothConnectionEvents.Event[] values=BluetoothConnectionEvents.Event.values();
        int[] ids=new int[values.length];
        ids[0]=0x7f07044c; ids[1]=0x7f07037b;
        for(int i=2;i<ids.length;i++)ids[i]=100+i;
        BluetoothConnectionEvents map=new BluetoothConnectionEvents(ids);
        for(int i=0;i<ids.length;i++)require(map.classify(ids[i])==values[i]);
        require(map.classify(0)==null && map.classify(99)==null);
        require(map.classify(ids[0]).connected && !map.classify(ids[1]).connected);
        require(BluetoothConnectionEvents.entryCanBeSkipped(values[0],ids[0]));
        require(BluetoothConnectionEvents.entryCanBeSkipped(values[1],ids[1]));
        for(int i=2;i<ids.length;i++)require(!BluetoothConnectionEvents.entryCanBeSkipped(values[i],ids[i]));
        require(!BluetoothConnectionEvents.entryCanBeSkipped(values[0],123));
        ids[2]=ids[3];
        BluetoothConnectionEvents ambiguous=new BluetoothConnectionEvents(ids);
        require(ambiguous.classify(ids[2])==null);
        boolean rejected=false;
        try{new BluetoothConnectionEvents(new int[0]);}catch(IllegalArgumentException expected){rejected=true;}
        require(rejected);
        System.out.println("Bluetooth connection event classification passed");
    }
}
