package dev.neev.ccnc_media;

/** Classifies only identified stock Bluetooth OSD resources; no device data is stored. */
final class BluetoothConnectionEvents {
    enum Event {
        A2DP_CONNECTED("bt_device_a2dp_connected", true, "audio"),
        A2DP_DISCONNECTED("bt_device_a2dp_disconnected", false, "audio"),
        DEVICE_CONNECTED("bt_device_connected", true, "device"),
        DEVICE_DISCONNECTED("bt_device_disconnected", false, "device"),
        HFP_CONNECTED("hf_connection_status", true, "handsfree"),
        HFP_DISCONNECTED("hf_disconnection_status", false, "handsfree"),
        AUDIO_CONNECTED("audio_connection_status", true, "audio"),
        AUDIO_DISCONNECTED("audio_disconnection_status", false, "audio"),
        COMBINED_CONNECTED("hf_audio_connection_status", true, "handsfree_audio"),
        COMBINED_DISCONNECTED("hf_audio_disconnection_status", false, "handsfree_audio");
        final String resourceName,profile;
        final boolean connected;
        Event(String name,boolean connected,String profile){this.resourceName=name;this.connected=connected;this.profile=profile;}
    }
    private final int[] ids;
    BluetoothConnectionEvents(int[] ids) {
        if(ids == null || ids.length != Event.values().length)throw new IllegalArgumentException("resource map");
        this.ids=ids.clone();
    }
    /** Unknown, missing, or ambiguous resources are never guessed. */
    Event classify(int id) {
        if(id==0)return null;
        Event found=null;
        Event[] events=Event.values();
        for(int i=0;i<ids.length;i++)if(ids[i]!=0 && ids[i]==id){
            if(found!=null)return null;
            found=events[i];
        }
        return found;
    }
    static boolean entryCanBeSkipped(Event event,int resource) {
        // In the inspected firmware these two A2DP branches have no
        // connection-state post-processing after the notification.
        return (event==Event.A2DP_CONNECTED && resource==0x7f07044c)
                || (event==Event.A2DP_DISCONNECTED && resource==0x7f07037b);
    }
}
