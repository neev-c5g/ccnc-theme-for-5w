package kr.blackr.split.clock;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
/** Formatting is shared by both visual themes. */
final class ClockText {
 private ClockText(){}
 static String time(Date value,Locale locale){return DateFormat.getTimeInstance(DateFormat.SHORT,locale).format(value);}
 static String date(Date value){return new SimpleDateFormat("M월 d일 EEEE",Locale.KOREAN).format(value);}
}
