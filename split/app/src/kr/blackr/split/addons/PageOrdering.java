package kr.blackr.split.addons;

import java.util.ArrayList;
import java.util.List;

/** Combine the user's order with any newly discovered pages. */
final class PageOrdering {
    private PageOrdering() {}

    static List<Integer> positions(List<String> available,List<String> requested){
        List<Integer> result=new ArrayList<Integer>();
        if(requested!=null)for(String key:requested)if(key!=null)for(int i=0;i<available.size();i++){
            if(key.equals(available.get(i))&&!result.contains(i))result.add(i);
        }
        for(int i=0;i<available.size();i++)if(!result.contains(i))result.add(i);
        return result;
    }

    /** The simulator cycles between the last and first enabled pages. */
    static int next(int current,int count,int delta){
        if(count<2 || current<0 || current>=count || delta==0)return -1;
        if(delta>0)return current==count-1?0:current+1;
        return current==0?count-1:current-1;
    }
}
