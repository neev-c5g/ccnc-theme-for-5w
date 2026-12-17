package kr.blackr.split.clock;
import java.util.Calendar;import java.util.Date;import java.util.Locale;import java.util.TimeZone;import org.junit.Test;import static org.junit.Assert.*;
public class ClockTextTest {
 @Test public void showsCorrectDateAcrossMidnightInVehicleTimezone(){TimeZone old=TimeZone.getDefault();try{TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));Calendar c=Calendar.getInstance();c.clear();c.set(2026,Calendar.NOVEMBER,26,23,59);Date before=c.getTime();c.add(Calendar.MINUTE,1);assertEquals("11월 26일 목요일",ClockText.date(before));assertEquals("11월 27일 금요일",ClockText.date(c.getTime()));}finally{TimeZone.setDefault(old);}}
 @Test public void showsTimeUsingCurrentLocale(){TimeZone old=TimeZone.getDefault();try{TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));Calendar c=Calendar.getInstance();c.clear();c.set(2026,Calendar.NOVEMBER,26,16,15);assertTrue(ClockText.time(c.getTime(),Locale.KOREA).contains("4:15"));}finally{TimeZone.setDefault(old);}}
}
