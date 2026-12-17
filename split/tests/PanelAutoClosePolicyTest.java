package kr.blackr.split.core;
import org.junit.Test;import static org.junit.Assert.*;
public class PanelAutoClosePolicyTest {
 @Test public void closesOnlyOnceOnBootWhenOpen(){PanelAutoClosePolicy p=new PanelAutoClosePolicy();assertTrue(p.onBoot(true,true,false));assertFalse(p.onBoot(true,true,false));assertFalse(new PanelAutoClosePolicy().onBoot(false,true,false));assertFalse(new PanelAutoClosePolicy().onBoot(true,false,false));assertFalse(new PanelAutoClosePolicy().onBoot(true,true,true));}
 @Test public void closesOnceWhenLeavingMapAndRespectsStockPriority(){PanelAutoClosePolicy p=new PanelAutoClosePolicy();assertFalse(p.onForeground(true,true,false));assertFalse(p.onForeground(null,true,false));assertTrue(p.onForeground(false,true,false));assertFalse(p.onForeground(false,true,false));assertFalse(p.onForeground(true,true,false));assertFalse(p.onForeground(false,true,true));assertFalse(p.onForeground(false,true,false));}
}
