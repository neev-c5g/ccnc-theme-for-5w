package dev.neev.ccnc_media;

/** Decode only the 5W foreground/background combinations observed on the vehicle. */
final class MapButtonVisualState {
    static final int UNKNOWN=-1, DISABLED=0, ENABLED=1;

    static int classify(int ink,int background,int positive,int negative,int samples){
        if(samples!=48)return UNKNOWN;
        // Vehicle observations on 2026-12-06: green channel mean from the
        // matched label samples. Do not infer new palettes from brightness alone.
        if(background>=220 && background<=238 && negative>=44 && positive<=2){
            if(ink>=45 && ink<=75)return ENABLED;
            if(ink>=150 && ink<=172)return DISABLED;
        }
        if(background>=40 && background<=58 && positive>=44 && negative<=2){
            if(ink>=215 && ink<=240)return ENABLED;
            if(ink>=75 && ink<=98)return DISABLED;
        }
        return UNKNOWN;
    }
    private MapButtonVisualState(){}
}
