package dev.neev.ccnc_media;

import java.util.ArrayList;

/** Tracks the stock OSD currently being posted on each thread, without keeping its text. */
final class BluetoothDisconnectNoticePolicy {
    private static final String TAG = "BT_SETTINGS_OSD";
    private final int notificationId;
    private final int[] disconnectIds;
    private final ThreadLocal<ArrayList<Boolean>> active = new ThreadLocal<ArrayList<Boolean>>();

    BluetoothDisconnectNoticePolicy(int notificationId, int[] disconnectIds) {
        this.notificationId = notificationId;
        this.disconnectIds = disconnectIds.clone();
    }

    void enter(int resource) {
        ArrayList<Boolean> stack = active.get();
        if (stack == null) { stack = new ArrayList<Boolean>(); active.set(stack); }
        stack.add(Boolean.valueOf(isDisconnectResource(resource)));
    }

    /** Restrict the stock OSD-only entry point to the exact disconnect strings. */
    boolean isDisconnectResource(int resource) {
        for (int id : disconnectIds) if (id != 0 && id == resource) return true;
        return false;
    }

    /** Only A2DP's separate OSD has no disconnect post-processing in the inspected firmware. */
    boolean canSkipOsdEntry(int resource) {
        return disconnectIds.length > 0 && disconnectIds[0] == 0x7f07037b
                && resource == disconnectIds[0];
    }

    void exit() {
        ArrayList<Boolean> stack = active.get();
        if (stack == null || stack.isEmpty()) return;
        stack.remove(stack.size() - 1);
        if (stack.isEmpty()) active.remove();
    }

    boolean suppress(String tag, int id) {
        ArrayList<Boolean> stack = active.get();
        return notificationId != 0 && id == notificationId && TAG.equals(tag)
                && stack != null && !stack.isEmpty() && stack.get(stack.size() - 1).booleanValue();
    }
}
