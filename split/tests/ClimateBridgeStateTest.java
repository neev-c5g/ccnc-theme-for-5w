import kr.blackr.split.core.ClimateBridgeState;

public final class ClimateBridgeStateTest {
    private static void require(boolean condition) {
        if (!condition) throw new AssertionError();
    }
    public static void main(String[] args) {
        ClimateBridgeState bridge = new ClimateBridgeState();
        int[] state = new int[12];
        state[0] = 6;
        bridge.publish(100, 7, state);
        state[0] = 0;
        require(bridge.snapshot(101)[0] == 6);
        require(bridge.openPanel(101) == 0);
        bridge.host(101,true,0);
        long panel=bridge.openPanel(102);
        require(panel>0&&bridge.panelWanted(102));
        bridge.host(103,true,panel);
        require(bridge.panelShown(103,panel));
        bridge.closePanel(panel);
        require(!bridge.panelWanted(104));
        bridge.host(105,true,0);
        require(bridge.panelClosed(panel));
        long second=bridge.openPanel(106);
        require(second>panel);
        bridge.host(107,true,second);
        require(bridge.panelShown(107,second));
        bridge.host(108,true,0);
        require(bridge.panelClosed(second)&&!bridge.panelWanted(108));
        require(bridge.enqueue(109, 8, 1) == 0);
        require(bridge.enqueue(110, 7, 1) > 0);
        require(bridge.enqueue(111, 7, 2) == 0);
        require(bridge.take(112, 6) == 0);
        require(bridge.take(112, 7) == 1);
        require(bridge.take(113, 7) == 0);
        require(bridge.enqueue(113, 8, 10) == 0);
        require(bridge.enqueue(113, 7, 11) == 0);
        require(bridge.enqueue(113, 7, 10) > 0);
        require(bridge.take(113, 7) == 10);
        require(bridge.take(113, 7) == 0);
        require(bridge.enqueue(114, 7, 9) > 0);
        bridge.publish(115, 8, new int[12]);
        require(bridge.take(116, 8) == 0);
        require(bridge.snapshot(2116) == null);
        require(bridge.enqueue(2116, 8, 1) == 0);
        require(bridge.enqueue(2116, 8, 10) == 0);
        bridge.publish(2200, 0, null);
        require(bridge.session(2200) == 0);
    }
}
