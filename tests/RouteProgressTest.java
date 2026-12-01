package dev.neev.ccnc_media;
public class RouteProgressTest {
    public static void main(String[] args) {
        if(RouteProgress.fresh(0,1000) || RouteProgress.fresh(100,99)
                || !RouteProgress.fresh(100,4099) || RouteProgress.fresh(100,4100))
            throw new AssertionError("source reception expiry");
        String sample="[NEngRG][P][TBT][Items] typ:0 1 rd:942 sd:29 rt:3 ico:103 way:0 item:1 dn: rotExit:0 soc:74 charging:0";
        RouteProgress.Point p=RouteProgress.parse(sample,1);
        if(p==null||p.meters!=942||p.minutes!=3||p.soc!=74)throw new AssertionError("destination");
        p=RouteProgress.parse(sample.replace("rt:3","rt:unknown").replace("soc:74",""),1);
        if(p==null || p.meters!=942 || p.minutes!=-1 || p.soc!=-1)throw new AssertionError("partial record");
        if(RouteProgress.parse(sample.replace("ico:103","ico:2"),1)!=null)throw new AssertionError("turn");
        if(RouteProgress.parse(sample.replace("soc:74","soc:255"),1).soc!=-1)throw new AssertionError("unknown SOC");
    }
}
