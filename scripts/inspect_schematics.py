"""Read-only Sponge schematic inventory. Never executes commands embedded in NBT."""
from pathlib import Path
import gzip, struct, io, json, hashlib, collections

class NbtReader:
    def __init__(self,data): self.f=io.BytesIO(data)
    def read(self,n):
        if n<0 or n>128*1024*1024: raise ValueError('NBT size limit')
        b=self.f.read(n)
        if len(b)!=n: raise ValueError('Truncated NBT')
        return b
    def number(self,fmt): return struct.unpack('>'+fmt,self.read(struct.calcsize(fmt)))[0]
    def string(self): return self.read(self.number('H')).decode('utf-8',errors='replace')
    def value(self,t,depth=0):
        if depth>64: raise ValueError('NBT nesting limit')
        if t in range(1,7): return self.number({1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}[t])
        if t==7: return self.read(self.number('i'))
        if t==8: return self.string()
        if t==9:
            subtype,n=self.number('B'),self.number('i')
            if not 0<=n<=20_000_000: raise ValueError('NBT list limit')
            return [self.value(subtype,depth+1) for _ in range(n)]
        if t==10:
            out={}
            while (subtype:=self.number('B'))!=0:
                name=self.string()
                if name in out: raise ValueError('Duplicate NBT field '+name)
                out[name]=self.value(subtype,depth+1)
            return out
        if t in (11,12):
            n=self.number('i');fmt='i' if t==11 else 'q'
            if not 0<=n<=20_000_000: raise ValueError('NBT array limit')
            return list(struct.unpack('>'+str(n)+fmt,self.read(n*struct.calcsize(fmt))))
        raise ValueError('Unknown NBT tag '+str(t))
    def root(self):
        t=self.number('B');name=self.string();result=self.value(t)
        return result.get('Schematic',result)

def load(path):
    with gzip.open(path,'rb') as stream: raw=stream.read(128*1024*1024+1)
    if len(raw)>128*1024*1024: raise ValueError('Schematic too large')
    root=NbtReader(raw).root()
    if root['Version'] not in (2,3): raise ValueError('Unsupported Sponge version')
    block=root.get('Blocks',root); palette=block['Palette']; data=block.get('Data',block.get('BlockData'))
    dims=[root[k]&65535 for k in ('Width','Height','Length')]; volume=dims[0]*dims[1]*dims[2]
    if not 0<volume<=20_000_000: raise ValueError('Schematic volume limit')
    ids=[];num=shift=0
    for b in data:
        num|=(b&127)<<shift
        if b&128:
            shift+=7
            if shift>28: raise ValueError('Invalid palette varint')
        else: ids.append(num);num=shift=0
    if len(ids)!=volume or shift: raise ValueError('Block data length mismatch')
    names={v:k for k,v in palette.items()}
    if any(i not in names for i in ids): raise ValueError('Missing palette ID')
    entities=block.get('BlockEntities',root.get('BlockEntities',[]))
    return root,dims,ids,names,entities

def text_component(value):
    if isinstance(value,str):
        try: return text_component(json.loads(value))
        except (ValueError,TypeError): return value
    if isinstance(value,dict): return str(value.get('text',''))+''.join(text_component(v) for v in value.get('extra',[]))
    if isinstance(value,list): return ''.join(text_component(v) for v in value)
    return str(value)

def report(path):
    root,dims,ids,names,entities=load(path); signs=[]
    for entity in entities:
        kind=entity.get('Id',entity.get('id',''))
        if 'sign' not in kind: continue
        data=entity.get('Data',entity); pos=entity.get('Pos',[data.get(k,0) for k in ('x','y','z')])
        x,y,z=pos; state=names[ids[x+z*dims[0]+y*dims[0]*dims[2]]]
        lines=data.get('front_text',{}).get('messages',[data.get('Text'+str(i),'') for i in range(1,5)])
        signs.append({'position':pos,'state':state,'front':[text_component(t) for t in lines]})
    counts=collections.Counter(names[i] for i in ids)
    return {'file':path.name,'sha256':hashlib.sha256(path.read_bytes()).hexdigest(),'version':root['Version'],
        'dataVersion':root['DataVersion'],'dimensions':dims,'offset':root.get('Offset'),'volume':len(ids),
        'nonAir':sum(v for k,v in counts.items() if k not in ('minecraft:air','minecraft:cave_air','minecraft:void_air')),
        'paletteSize':len(names),'blockEntities':len(entities),'entities':len(root.get('Entities',[])),
        'signs':signs,'topBlocks':counts.most_common(10)}

if __name__=='__main__':
    root=Path(__file__).resolve().parents[1]; reports=[report(p) for p in sorted((root/'.tools/schematics06').glob('*.schem'))]
    out=root/'docs/SCHEMATIC_INVENTORY_06.json';out.write_text(json.dumps(reports,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
    for r in reports:
        print(r['file'],r['dimensions'],'non-air',r['nonAir'],'data',r['dataVersion'])
        for s in r['signs']:print(' ',s['position'],s['state'],' | '.join(s['front']))
