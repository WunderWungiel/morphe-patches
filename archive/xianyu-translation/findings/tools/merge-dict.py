import sys,re
dict_path='patches/src/main/resources/xianyu/translations/en.tsv'
cjk=re.compile('[一-鿿]')
lines=open(dict_path,encoding='utf8').read().split('\n')
have={l.split('\t')[0] for l in lines if l and not l.startswith('#') and '\t' in l}
section=sys.argv[1]
added=[];skipped=[]
for f in sys.argv[2:]:
    for l in open(f,encoding='utf8'):
        l=l.rstrip('\n')
        if ' => ' not in l: continue
        zh,en=l.split(' => ',1)
        if not cjk.search(zh) or cjk.search(en) or not en.strip(): skipped.append(l); continue
        key=zh.replace('\\','\\\\')
        if key in have: continue
        have.add(key); added.append(key+'\t'+en.replace('\t',' '))
while lines and lines[-1]=='': lines.pop()
lines+=['# '+section]+added
open(dict_path,'w',encoding='utf8').write('\n'.join(lines)+'\n')
print('added',len(added),'skipped',len(skipped)); [print(' skip:',s) for s in skipped[:5]]
