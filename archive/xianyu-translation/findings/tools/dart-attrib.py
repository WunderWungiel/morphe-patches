import re,collections,sys
cjk=re.compile('[一-鿿]')
ent=re.compile(r'^\[pp\+0x([0-9a-f]+)\] (.*)$')
pk=re.compile(r'package:([A-Za-z0-9_]+)/')
cur='?'; rows=[]
for l in open('/home/wunderwungiel/Projects/morphe-patches/.work/xianyu/dart-analysis/pp.txt',encoding='utf8'):
    m=ent.match(l.rstrip('\n'))
    if not m: continue
    off,body=m.groups()
    p=pk.search(body)
    if p and not body.startswith('String:'): cur=p.group(1)
    if body.startswith('String: "') and cjk.search(body):
        s=body[len('String: "'):-1]
        rows.append((int(off,16),cur,s))
c=collections.Counter(r[1] for r in rows)
print(len(rows),'rows')
for p,n in c.most_common(30): print(n,p)
with open('dart-cjk-attributed.tsv','w',encoding='utf8') as o:
    for off,p,s in rows: o.write(f'{s}\t{p}\t0x{off:x}\n')
