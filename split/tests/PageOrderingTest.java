package kr.blackr.split.addons;

import java.util.Arrays;
import java.util.Collections;

public final class PageOrderingTest {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        java.util.List<String> pages=Arrays.asList("addon:clock","addon:taxi","builtin:media","builtin:climate");
        check(PageOrdering.positions(pages,null).equals(Arrays.asList(0,1,2,3)));
        check(PageOrdering.positions(pages,Arrays.asList("builtin:climate","addon:clock","builtin:media")).equals(Arrays.asList(3,0,2,1)));
        check(PageOrdering.positions(pages,Arrays.asList("missing","builtin:media","builtin:media")).equals(Arrays.asList(2,0,1,3)));
        check(PageOrdering.positions(Collections.<String>emptyList(),pages).isEmpty());
        check(PageOrdering.next(0,4,1)==1);
        check(PageOrdering.next(3,4,1)==0);
        check(PageOrdering.next(0,4,-1)==3);
        check(PageOrdering.next(3,4,-1)==2);
        check(PageOrdering.next(0,1,1)==-1);
        check(PageOrdering.next(0,0,1)==-1);
        check(PageOrdering.next(-1,4,1)==-1);
        check(PageOrdering.next(4,4,-1)==-1);
        check(PageOrdering.next(1,4,0)==-1);
    }
}
