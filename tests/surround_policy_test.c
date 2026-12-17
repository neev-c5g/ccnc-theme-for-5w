#include "../research/surround_policy.h"
#include <assert.h>
#include <stdio.h>

int main(void) {
    struct ccnc_surround_input i = {0};
    struct ccnc_surround_result r = ccnc_surround_decide(&i);
    assert(r.content == CCNC_WAIT && r.panel == CCNC_PANEL_NONE);
    i.gear=CCNC_GEAR_PARK;
    assert(ccnc_surround_decide(&i).content == CCNC_DRIVING_MESSAGE);
    i.gear=CCNC_GEAR_REVERSE; i.front_obstacle=CCNC_YES; i.auto_owned=1;
    r=ccnc_surround_decide(&i);
    assert(r.content == CCNC_STOCK_REVERSE && r.panel == CCNC_PANEL_NONE);
    i.gear=CCNC_GEAR_DRIVE; i.panel_open=CCNC_NO; i.auto_owned=0;
    r=ccnc_surround_decide(&i);
    assert(r.content == CCNC_WAIT && r.panel == CCNC_PANEL_OPEN_AUTO);
    i.frame_valid=1; i.picture=CCNC_PICTURE_FRONT_GUIDED;
    assert(ccnc_surround_decide(&i).content == CCNC_FRONT_VIDEO);
    i.fullscreen_requested=1;
    r=ccnc_surround_decide(&i);
    assert(r.content == CCNC_STOCK_MANUAL && r.panel == CCNC_PANEL_NONE);
    i.gear=CCNC_GEAR_REVERSE;
    assert(ccnc_surround_decide(&i).content == CCNC_STOCK_REVERSE);
    i.fullscreen_requested=0; i.gear=CCNC_GEAR_NEUTRAL;
    r=ccnc_surround_decide(&i);
    assert(r.content == CCNC_FRONT_VIDEO && r.panel == CCNC_PANEL_OPEN_AUTO);
    i.gear=CCNC_GEAR_DRIVE;
    i.panel_open=CCNC_YES;
    assert(ccnc_surround_decide(&i).panel == CCNC_PANEL_NONE);
    i.auto_owned=1; i.front_obstacle=CCNC_NO;
    r=ccnc_surround_decide(&i);
    assert(r.content == CCNC_WAIT && r.panel == CCNC_PANEL_CLOSE_AUTO);
    i.auto_owned=0; i.speed_known=CCNC_YES; i.speed_kmh=9;
    assert(ccnc_surround_decide(&i).content == CCNC_DRIVING_MESSAGE);
    i.speed_kmh=10; i.picture=CCNC_PICTURE_DRIVING;
    assert(ccnc_surround_decide(&i).content == CCNC_DRIVING_VIDEO);
    i.frame_valid=0; assert(ccnc_surround_decide(&i).content == CCNC_WAIT);
    i.frame_valid=1; i.front_obstacle=CCNC_UNKNOWN;
    assert(ccnc_surround_decide(&i).content == CCNC_WAIT);
    i.gear=CCNC_GEAR_UNKNOWN; i.auto_owned=1;
    r=ccnc_surround_decide(&i);
    assert(r.content == CCNC_WAIT && r.panel == CCNC_PANEL_CLOSE_AUTO);
    assert(ccnc_surround_zoom(CCNC_FRONT_VIDEO,0,CCNC_ZOOM_PLUS)==2);
    assert(ccnc_surround_zoom(CCNC_FRONT_VIDEO,0,CCNC_ZOOM_MINUS)==1);
    assert(ccnc_surround_zoom(CCNC_DRIVING_VIDEO,1,CCNC_ZOOM_PLUS)==-1);
    assert(ccnc_surround_zoom(CCNC_DRIVING_VIDEO,1,CCNC_ZOOM_MINUS)==1);
    assert(ccnc_surround_zoom(CCNC_DRIVING_VIDEO,2,CCNC_ZOOM_PLUS)==2);
    assert(ccnc_surround_zoom(CCNC_DRIVING_VIDEO,2,CCNC_ZOOM_MINUS)==-1);
    assert(ccnc_surround_zoom(CCNC_FRONT_VIDEO,3,CCNC_ZOOM_PLUS)==-1);
    assert(ccnc_surround_zoom(CCNC_WAIT,0,CCNC_ZOOM_PLUS)==-1);
    assert(ccnc_surround_zoom(CCNC_STOCK_REVERSE,0,CCNC_ZOOM_PLUS)==-1);
    assert(ccnc_surround_zoom(CCNC_FRONT_VIDEO,0,(enum ccnc_zoom_choice)7)==-1);
    puts("surround policy tests passed");
    return 0;
}
