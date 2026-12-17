package dev.neev.ccnc_media;
import java.util.ArrayList;
/** Correlates only the current stock OSD resource with its synchronous notify call. */
final class BluetoothNoticeTracker {
 private final BluetoothConnectionEvents resources;
 private final ThreadLocal<ArrayList<BluetoothConnectionEvents.Event>> stack=new ThreadLocal<ArrayList<BluetoothConnectionEvents.Event>>();
 BluetoothNoticeTracker(BluetoothConnectionEvents resources){this.resources=resources;}
 void enter(int resource){ArrayList<BluetoothConnectionEvents.Event> values=stack.get();if(values==null){values=new ArrayList<BluetoothConnectionEvents.Event>();stack.set(values);}values.add(resources.classify(resource));}
 BluetoothConnectionEvents.Event current(){ArrayList<BluetoothConnectionEvents.Event> values=stack.get();return values==null||values.isEmpty()?null:values.get(values.size()-1);}
 void exit(){ArrayList<BluetoothConnectionEvents.Event> values=stack.get();if(values==null||values.isEmpty())return;values.remove(values.size()-1);if(values.isEmpty())stack.remove();}
}
