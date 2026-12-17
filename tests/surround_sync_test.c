#include "../research/surround_sync.h"
#include <assert.h>
#include <stdint.h>
#include <stdio.h>

int main(void) {
    ccnc_sync s = {0};
    assert(ccnc_sync_begin(NULL, 0x86500000, 0) == -1);
    assert(ccnc_sync_begin(&s, 0x864fffff, 0) == -1);
    assert(ccnc_sync_begin(&s, 0x87a18000, 0) == -1);
    assert(ccnc_sync_begin(&s, 0x86500000, -1) == -1);
    assert(ccnc_sync_begin(&s, 0x86500000, 1) == -2);
    assert(ccnc_sync_begin(&s, 0x86500001, 2) == -2);
    assert(ccnc_sync_begin(&s, 0x86a46000, 3) == 0);
    assert(ccnc_sync_begin(&s, 0x86a46000, 300000003) == 0);
    assert(ccnc_sync_begin(&s, 0x86f8c000, 300000004) == -1);
    s = (ccnc_sync){0};
    assert(ccnc_sync_begin(&s, 0x86a46000, 1) == -2);
    assert(ccnc_sync_begin(&s, 0x86f8c000, 2) == 1);
    assert(ccnc_sync_begin(&s, 0x874d2000, 3) == 2);
    assert(ccnc_sync_begin(&s, 0x86500000, 4) == 3);
    assert(ccnc_sync_begin(&s, 0x86f8c000, 5) == -2);
    assert(ccnc_sync_begin(&s, 0x86f8c001, 6) == -2);
    assert(ccnc_sync_begin(&s, 0x874d2000, 7) == 2);
    assert(ccnc_sync_begin(&s, 0x86500000, 3) == -1);
    assert(ccnc_sync_begin(&s, 0x874d2000, 0) == -1);
    assert(ccnc_sync_end(0x86500000, 0x86a45fff, 40000000));
    assert(!ccnc_sync_end(0x86500000, 0x86a46000, 1));
    assert(!ccnc_sync_end(0x86500000, 0x86500001, 40000001));
    assert(!ccnc_sync_end(0x86500000, 0x86500001, -1));
    assert(!ccnc_sync_end(0x86500000, 0x87a18000, 1));
    puts("surround sync tests passed");
    return 0;
}
