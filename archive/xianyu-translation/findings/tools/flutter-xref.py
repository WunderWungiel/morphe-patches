import struct,sys
d=open('original/lib/arm64-v8a/libflutter.so','rb').read()
text_off,text_va,text_sz=0x31c340,0x320340,0x5545c8
target=int(sys.argv[1],16)
hits=[]
for i in range(0,text_sz-8,4):
    w=struct.unpack_from('<I',d,text_off+i)[0]
    if (w&0x9f000000)==0x90000000:  # adrp
        rd=w&31; immlo=(w>>29)&3; immhi=(w>>5)&0x7ffff
        imm=((immhi<<2)|immlo); 
        if imm&(1<<20): imm-=1<<21
        pc=text_va+i; page=(pc&~0xfff)+(imm<<12)
        for j in range(4,64,4):
            w2=struct.unpack_from('<I',d,text_off+i+j)[0]
            if (w2&0xff800000)==0x91000000 and ((w2>>5)&31)==rd:
                imm12=(w2>>10)&0xfff; sh=(w2>>22)&1
                if page+(imm12<<(12 if sh else 0))==target: hits.append(pc)
print([hex(h) for h in hits])
