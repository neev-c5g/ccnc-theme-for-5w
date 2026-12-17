#include "../research/surround_wire.h"
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
int main(void){
 unsigned char header[CCNC_WIRE_HEADER_SIZE];
 unsigned char *wire=malloc(CCNC_WIRE_BYTES);uint32_t *pixels=malloc(CCNC_WIRE_BYTES);
 if(!wire || !pixels)return 1;
 for(size_t i=0;i<CCNC_WIRE_PIXELS;i++)pixels[i]=UINT32_C(0xff123456);
 ccnc_wire_header(header,1,7,1000);ccnc_wire_pixels(wire,pixels);
 int ok=fwrite(header,1,sizeof(header),stdout)==sizeof(header) && fwrite(wire,1,CCNC_WIRE_BYTES,stdout)==CCNC_WIRE_BYTES;
 free(wire);free(pixels);return ok?0:1;
}
