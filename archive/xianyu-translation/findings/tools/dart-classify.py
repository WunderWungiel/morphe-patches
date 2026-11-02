import re,collections
debug_pk={'idlefish_debug_track','flutter_view_debug','sqflite_common','kun_analyzer','fish_redux','kun','kun_fish','fun_kun','power_media_ext','image','intl','?'}
asc=re.compile(r'[A-Za-z]{3,}')
logy=re.compile(r'[:=：]\s*$|[=]|\bnull\b|errCode|code|\d{3,}|\$\{|%s|\$[a-z]',re.I)
cjk=re.compile('[一-鿿]')
rows=[l.rstrip('\n').split('\t') for l in open('dart-cjk-attributed.tsv',encoding='utf8')]
out=collections.defaultdict(list); seen=set()
for s,p,o in rows:
    if s in seen: continue
    seen.add(s)
    n=len(s)
    if p in debug_pk: b='debug-pkg'
    elif asc.search(s) or logy.search(s) or s.endswith((':','：',',','，',' ')) and n<25: b='log-like'
    elif n<=12: b='label'
    elif n<=60: b='message'
    else: b='long'
    out[b].append((s,p))
print({k:len(v) for k,v in out.items()})
with open('dart-candidates.tsv','w',encoding='utf8') as f:
    for b in ('label','message','long','log-like','debug-pkg'):
        for s,p in sorted(out[b],key=lambda x:(x[1],x[0])): f.write(f'{b}\t{p}\t{s}\n')
c=collections.Counter(p for s,p in out['label']+out['message'])
print(c.most_common(12))
