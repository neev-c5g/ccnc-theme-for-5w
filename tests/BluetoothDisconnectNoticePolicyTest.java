package dev.neev.ccnc_media;

public final class BluetoothDisconnectNoticePolicyTest {
    private static void require(boolean value) { if (!value) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        final BluetoothDisconnectNoticePolicy p = new BluetoothDisconnectNoticePolicy(10, new int[]{20, 21, 0});
        require(p.isDisconnectResource(20));
        require(p.isDisconnectResource(21));
        require(!p.isDisconnectResource(0));
        require(!p.isDisconnectResource(99));
        require(!p.canSkipOsdEntry(20));
        BluetoothDisconnectNoticePolicy exact = new BluetoothDisconnectNoticePolicy(10, new int[]{0x7f07037b, 21});
        require(exact.canSkipOsdEntry(0x7f07037b));
        require(!exact.canSkipOsdEntry(21));
        require(!exact.canSkipOsdEntry(0));
        require(!p.suppress("BT_SETTINGS_OSD", 10));
        p.enter(20);
        require(p.suppress("BT_SETTINGS_OSD", 10));
        require(!p.suppress("OTHER", 10));
        require(!p.suppress("BT_SETTINGS_OSD", 11));
        final boolean[] otherThread = new boolean[1];
        Thread t = new Thread(new Runnable() { public void run() { otherThread[0] = p.suppress("BT_SETTINGS_OSD", 10); } });
        t.start(); t.join(); require(!otherThread[0]);
        p.enter(99); require(!p.suppress("BT_SETTINGS_OSD", 10));
        p.exit(); require(p.suppress("BT_SETTINGS_OSD", 10));
        p.exit(); require(!p.suppress("BT_SETTINGS_OSD", 10));
        p.enter(0); require(!p.suppress("BT_SETTINGS_OSD", 10)); p.exit();
        p.enter(21); require(p.suppress("BT_SETTINGS_OSD", 10)); p.exit();
        System.out.println("Bluetooth disconnect notice policy passed");
    }
}
