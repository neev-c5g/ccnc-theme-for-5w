#include "../research/surround_gate.h"
#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

#define START "direct_display_if_start - START\n"
#define ADDRS "direct_display_start - addrPreview[0] = 0x86500000\n" \
              "direct_display_start - addrPreview[1] = 0x86a46000\n" \
              "direct_display_start - addrPreview[2] = 0x86f8c000\n" \
              "direct_display_start - addrPreview[3] = 0x874d2000\n"
#define WDMA "direct_display_set_wdma - WDMA[5] = 0xf3002d00, size = 1920 * 720, FMT = 12\n"
#define RDMA "direct_display_set_rdma - RDMA[1] = 0xf3000500, size = 1920 * 720, FMT = 12\n"
#define DONE "direct_display_start - FINISH\n" "direct_display_if_start - FINISH\n"
static int valid(const char *s) { uint64_t base = 99; int r=ccnc_surround_log_valid(s,strlen(s),&base); assert(r ? base==UINT64_C(0x86500000) : base==0); return r; }
int main(void) {
    assert(valid(START ADDRS WDMA RDMA DONE));
    assert(!valid(ADDRS WDMA RDMA DONE));
    assert(!valid(START ADDRS WDMA RDMA));
    assert(!valid(START ADDRS WDMA RDMA "direct_display_start - FINISH\ndirect_display_if_start - FINISH"));
    assert(valid(START ADDRS WDMA RDMA "direct_display_start - FINISH\ndirect_display_if_start - \ndirect_display_monitor_thread - START\nFINISH\n"));
    assert(!valid(START ADDRS WDMA RDMA DONE "direct_display_if_stop - START\n"));
    assert(!valid(START ADDRS WDMA RDMA DONE "direct_display_if_terminate - START\n"));
    assert(!valid(START ADDRS WDMA RDMA DONE START ADDRS WDMA));
    assert(valid(START ADDRS WDMA RDMA DONE "direct_display_if_stop - START\n" START ADDRS WDMA RDMA DONE));
    assert(!valid(START ADDRS "direct_display_set_wdma - size = 1280 * 720, FMT = 12\n" RDMA DONE));
    assert(!valid(START "direct_display_start - addrPreview[0] = 0x86501000\n" ADDRS WDMA RDMA DONE));
    assert(!valid(START ADDRS WDMA DONE));
    puts("surround gate tests passed");
    return 0;
}
