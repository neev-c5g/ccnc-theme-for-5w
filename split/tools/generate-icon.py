#!/usr/bin/env python3
"""Draw the app's split-screen icon without external image libraries."""
import math, os, struct, zlib
SIZE, SCALE = 192, 3

def rounded(x, y, left, top, right, bottom, radius):
    cx=max(left+radius,min(x,right-radius));cy=max(top+radius,min(y,bottom-radius))
    return (x-cx)**2+(y-cy)**2 <= radius**2 and left<=x<=right and top<=y<=bottom

def pixel(x,y):
    if not rounded(x,y,4,4,188,188,40): return (0,0,0,0)
    color=(19,31,42,255)
    if rounded(x,y,28,42,164,150,13): color=(222,236,238,255)
    if rounded(x,y,34,48,158,144,8): color=(42,61,73,255)
    if 115<=x<=118 and 48<=y<=144: color=(222,236,238,255)
    if rounded(x,y,128,60,149,80,4): color=(100,214,195,255)
    if rounded(x,y,128,87,149,105,4): color=(161,185,190,255)
    if rounded(x,y,128,112,149,132,4): color=(161,185,190,255)
    if rounded(x,y,48,66,102,72,3): color=(130,156,166,255)
    if rounded(x,y,48,82,91,88,3): color=(130,156,166,255)
    if rounded(x,y,48,116,100,122,3): color=(100,214,195,255)
    return color

rows=[]
for y in range(SIZE):
    row=bytearray([0])
    for x in range(SIZE):
        samples=[pixel(x+(i+.5)/SCALE,y+(j+.5)/SCALE) for i in range(SCALE) for j in range(SCALE)]
        row.extend(round(sum(s[c] for s in samples)/len(samples)) for c in range(4))
    rows.append(bytes(row))
def chunk(name,data): return struct.pack('!I',len(data))+name+data+struct.pack('!I',zlib.crc32(name+data)&0xffffffff)
out=os.path.join(os.path.dirname(__file__),'..','app','res','drawable-nodpi','ic_launcher.png')
with open(out,'wb') as f:
    f.write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('!IIBBBBB',SIZE,SIZE,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(rows),9))+chunk(b'IEND',b''))
