import sys,struct
from elftools.elf.elffile import ELFFile
from elftools.elf.relocation import RelocationSection
p='original/lib/arm64-v8a/libflutter.so'
d=open(p,'rb').read()
e=ELFFile(open(p,'rb'))
def off2va(o):
    for s in e.iter_segments():
        if s['p_type']=='PT_LOAD' and s['p_offset']<=o<s['p_offset']+s['p_filesz']: return o-s['p_offset']+s['p_vaddr']
def va2off(v):
    for s in e.iter_segments():
        if s['p_type']=='PT_LOAD' and s['p_vaddr']<=v<s['p_vaddr']+s['p_filesz']: return v-s['p_vaddr']+s['p_offset']
rel={}
for sec in e.iter_sections():
    if isinstance(sec,RelocationSection):
        for r in sec.iter_relocations():
            if r['r_info_type']==1027: rel[r['r_offset']]=r['r_addend']   # R_AARCH64_RELATIVE
print('relative relocs',len(rel))
for name in (b'ParagraphBuilder::addText',b'ParagraphBuilder::pushStyle',b'ParagraphBuilder::build'):
    i=d.find(name+b'\0'); va=off2va(i); print(name,hex(i),hex(va))
    hits=[o for o,a in rel.items() if a==va]
    for o in hits:
        fn=rel.get(o+8); print('  table slot',hex(o),'fn',hex(fn) if fn else None,'argc',struct.unpack('<i',d[va2off(o+16):va2off(o+16)+4])[0])
