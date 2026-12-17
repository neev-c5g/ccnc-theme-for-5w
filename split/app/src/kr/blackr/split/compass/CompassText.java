package kr.blackr.split.compass;

/** Bearing in degrees → 8-point Korean direction. */
public final class CompassText {
    private CompassText(){}
    private static final String[] NAMES={"북","북동","동","남동","남","남서","서","북서"};
    public static String direction(int degrees){int d=((degrees%360)+360)%360;return NAMES[((d+22)/45)%8];}
}
