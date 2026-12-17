#include "../research/surround_frame.h"
#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>

int main(void) {
    const size_t n = 1920u * 720u, m = 320u * 360u;
    uint32_t *in = malloc(n * sizeof(*in)), *out = malloc((m + 1) * sizeof(*out));
    assert(in && out);
    for (size_t y=0; y<720; y++) for (size_t x=0; x<1920; x++) in[y*1920+x]=(uint32_t)((y<<12)|x);
    out[m]=UINT32_C(0x12345678);
    assert(!ccnc_surround_crop(NULL,n,out,m));
    assert(!ccnc_surround_crop(in,n-1,out,m));
    assert(!ccnc_surround_crop(in,n,NULL,m));
    assert(!ccnc_surround_crop(in,n,out,m-1));
    assert(ccnc_surround_crop(in,n,out,m));
    assert(out[0] == (UINT32_C(0xff000000) | 1280));
    assert(out[319] == (UINT32_C(0xff000000) | 1918));
    assert(out[359*320] == (UINT32_C(0xff000000) | (718u<<12) | 1280));
    assert(out[m-1] == (UINT32_C(0xff000000) | (718u<<12) | 1918));
    assert(out[m] == UINT32_C(0x12345678));
    free(in); free(out); puts("surround frame tests passed"); return 0;
}
