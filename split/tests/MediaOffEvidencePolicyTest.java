package kr.blackr.split.hook;

public final class MediaOffEvidencePolicyTest {
    public static void main(String[] args){
        boolean[] input=new boolean[15];java.util.Arrays.fill(input,true);
        if(!call(input))throw new AssertionError("complete evidence should pass");
        for(int i=0;i<input.length;i++){
            input[i]=false;
            if(call(input))throw new AssertionError("missing condition "+i+" must keep stock");
            input[i]=true;
        }
        System.out.println("MediaOffEvidencePolicy tests passed");
    }
    private static boolean call(boolean[] v){return MediaOffEvidencePolicy.permitted(v[0],v[1],v[2],v[3],
            v[4],v[5],v[6],v[7],v[8],v[9],v[10],v[11],v[12],v[13],v[14]);}
}
