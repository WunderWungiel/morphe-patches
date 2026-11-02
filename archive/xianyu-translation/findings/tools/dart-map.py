import os,re,sys,collections
root='/home/wunderwungiel/Projects/morphe-patches/.work/xianyu/dart-analysis/asm'
cjk=re.compile('[一-鿿]')
pat=re.compile(r"; \[pp\+0x[0-9a-f]+\] \"((?:[^\"\\\\]|\\\\.)*)\"")
m=collections.defaultdict(lambda:collections.defaultdict(int))
for dp,_,fs in os.walk(root):
    for f in fs:
        p=os.path.join(dp,f); pkg=os.path.relpath(p,root).split('/')[0]
        rel=os.path.relpath(p,root)
        for line in open(p,encoding='utf8',errors='replace'):
            for s in pat.findall(line):
                if cjk.search(s): m[s][rel]+=1
print(len(m),'distinct CJK strings referenced from code',file=sys.stderr)
with open('dart-strings-by-file.tsv','w',encoding='utf8') as o:
    for s,fl in sorted(m.items()):
        o.write(s+'\t'+';'.join(sorted(fl))+'\n')
pk=collections.Counter()
for s,fl in m.items():
    for p in {f.split('/')[0] for f in fl}: pk[p]+=1
for p,c in pk.most_common(40): print(c,p)
