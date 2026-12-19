"""Generate original pixel art and a tiny GameTest NBT template; no downloaded assets."""
from pathlib import Path
import gzip, json, struct, zlib

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
def text(value):
    data=value.encode('utf-8'); return struct.pack('>H',len(data))+data
def tag(kind,name,value): return bytes([kind])+text(name)+value
def integer(value): return struct.pack('>i',value)
def write_json(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')

nbt = b'\x0a\x00\x00' + tag(3,'DataVersion',integer(3465))
nbt += tag(9,'size',b'\x03'+integer(3)+integer(1)*3)
nbt += tag(9,'palette',b'\x0a'+integer(1)+tag(8,'Name',text('minecraft:air'))+b'\x00')
nbt += tag(9,'blocks',b'\x0a'+integer(0))+tag(9,'entities',b'\x0a'+integer(0))+b'\x00'
target=ROOT/'data/prisonrankup/structures/empty.nbt'; target.parent.mkdir(parents=True,exist_ok=True)
target.write_bytes(gzip.compress(nbt,mtime=0))

grid = [[(0,0,0,0) for _ in range(16)] for _ in range(16)]
for n in range(3,14):
    for dx in range(2): grid[15-n][n-dx]=(111,67,40,255)
for x in range(2,12):
    grid[2][x]=(59,206,176,255); grid[3][x]=(25,105,111,255)
for y in range(3,8): grid[y][11]=(89,236,210,255); grid[y][12]=(29,138,133,255)
grid[2][1]=(153,255,226,255)
def chunk(kind,data): return struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data)&0xffffffff)
raw=b''.join(b'\x00'+bytes(c for pixel in row for c in pixel) for row in grid)
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b'')
target=ROOT/'assets/prisonrankup/textures/item/prison_pickaxe.png'; target.parent.mkdir(parents=True,exist_ok=True); target.write_bytes(png)
write_json(ROOT/'assets/prisonrankup/models/item/prison_pickaxe.json',{'parent':'minecraft:item/handheld','textures':{'layer0':'prisonrankup:item/prison_pickaxe'}})
translations={
 'item.prisonrankup.prison_pickaxe':'Picareta do Preso',
 'item.prisonrankup.pet_charm':'Companheiro do Preso',
 'item.prisonrankup.goblin_slayer':'Goblin Slayer',
 'item.prisonrankup.goblin_king_ticket':'Ticket do Goblin King',
 'entity.prisonrankup.goblin_king':'Goblin King',
 'key.prisonrankup.menu':'Abrir menu PRISON',
 'key.prisonrankup.hud':'Mostrar/ocultar HUD PRISON',
 'key.categories.prisonrankup':'PRISON: RANKUP'
}
for lang in ['pt_br','en_us']: write_json(ROOT/f'assets/prisonrankup/lang/{lang}.json',translations)
pet_colors=[(126,224,132),(75,170,250),(185,110,245),(255,189,57),(255,87,137),(115,255,239)]
for tier,color in enumerate(pet_colors):
    pixels=[]
    for y in range(16):
        row=[]
        for x in range(16):
            if (3<=x<=12 and 4<=y<=12) or (4<=x<=6 and y in (2,3)) or (10<=x<=12 and y in (2,3)):
                rgba=(*color,255)
                if x in (5,10) and y in (6,7):rgba=(18,29,43,255)
                if y==11 and 6<=x<=9:rgba=(245,255,250,255)
            else:rgba=(0,0,0,0)
            row.extend(rgba)
        pixels.append(b'\x00'+bytes(row))
    data=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(pixels)))+chunk(b'IEND',b'')
    (ROOT/f'assets/prisonrankup/textures/item/pet_{tier}.png').write_bytes(data)
    write_json(ROOT/f'assets/prisonrankup/models/item/pet_{tier}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'prisonrankup:item/pet_{tier}'}})
write_json(ROOT/'assets/prisonrankup/models/item/pet_charm.json',{'parent':'minecraft:item/generated','textures':{'layer0':'prisonrankup:item/pet_0'},'overrides':[{'predicate':{'custom_model_data':i},'model':f'prisonrankup:item/pet_{i}'} for i in range(6)]})
print('Generated original pickaxe sprite, model, languages and empty GameTest structure.')

# Original evolving equipment sprites: distinct silhouettes and materials, twenty variants each.
equipment_colors=[(139,91,48),(120,132,140),(206,220,225),(240,183,42),(65,222,235),(42,208,110),(69,45,89),(83,83,95),(128,65,225),(249,230,134)]
sword_ids=['rusty_sword','iron_sword','steel_sword','goblin_slayer','orc_slayer','demon_slayer','dragon_slayer','nether_slayer','void_slayer','god_slayer']
def equipment_sprite(tier,prestige,sword=False):
    px=[[(0,0,0,0) for _ in range(32)] for _ in range(32)]
    c=equipment_colors[tier]
    def dot(x,y,color):
        if 0<=x<32 and 0<=y<32:px[y][x]=(*color,255)
    for n in range(5,26):
        for k in range(3):dot(n,31-n+k,(92,60,41))
    if sword:
        for n in range(12,29):
            for k in range(-2,3):dot(n,31-n+k,c if k else tuple(min(255,v+35) for v in c))
        for n in range(-4,5):dot(13+n,19+n,(213,160,60))
        if tier>=4:
            for n in range(16,28,4):dot(n-3,31-n,c);dot(n+3,31-n,c)
    else:
        for x in range(4,25):
            for y in range(4,8):dot(x,y,c if y>4 else tuple(min(255,v+30) for v in c))
        for y in range(6,15+tier//3):
            for x in range(23,26):dot(x,y,c)
        if tier>=3:
            for n in range(4):dot(5+n,8+n,c)
        if tier>=6:
            for n in range(7):dot(15+n,8+n,c)
    if prestige:
        for x,y in [(4,2),(27,6),(22,18),(7,23),(14,5)]:
            dot(x,y,(255,244,179));dot(x+1,y,(225,197,65));dot(x,y+1,(225,197,65))
        for n in range(8,22):dot(n,29-n,(255,217,87))
    raw=b''.join(b'\x00'+bytes(v for pixel in row for v in pixel) for row in px)
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',32,32,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b'')

for sword in [False,True]:
    for tier in range(10):
        for prestige in [False,True]:
            name=(sword_ids[tier] if sword else f'pickaxe_{tier}')+('_prestige' if prestige else '')
            (ROOT/f'assets/prisonrankup/textures/item/{name}.png').write_bytes(equipment_sprite(tier,prestige,sword))
            model={'parent':'minecraft:item/handheld','textures':{'layer0':f'prisonrankup:item/{name}'}}
            if sword and not prestige:model['overrides']=[{'predicate':{'custom_model_data':tier+10},'model':f'prisonrankup:item/{name}_prestige'}]
            write_json(ROOT/f'assets/prisonrankup/models/item/{name}.json',model)
write_json(ROOT/'assets/prisonrankup/models/item/prison_pickaxe.json',{'parent':'minecraft:item/handheld','textures':{'layer0':'prisonrankup:item/pickaxe_0'},'overrides':[{'predicate':{'custom_model_data':i},'model':f'prisonrankup:item/pickaxe_{i%10}'+('_prestige' if i>=10 else '')} for i in range(20)]})
translations.update({f'item.prisonrankup.{name}':name.replace('_',' ').title() for name in sword_ids})
translations['entity.prisonrankup.service_npc']='Serviço da prisão'
for lang in ['pt_br','en_us']:write_json(ROOT/f'assets/prisonrankup/lang/{lang}.json',translations)
print('Generated 40 evolving equipment sprites and model overrides.')

# Original humanoid boss skins. UV layout follows Minecraft's standard 64px humanoid.
boss_ids=['goblin','goblin_king','goblin_overlord','orc_king','orc_warlord','bone_king','demon_king','ancient_dragon','nether_boss','void_boss','void_king']
boss_colors=[0x69aa48,0x43964b,0x257057,0x839037,0x72763c,0xd7d0b2,0xbe4742,0x429891,0xdc7038,0x8550c9,0xbe74f4]
for i,(name,color) in enumerate(zip(boss_ids,boss_colors)):
    color=((color>>16)&255,(color>>8)&255,color&255)
    px=[[(0,0,0,0) for x in range(64)] for y in range(64)]
    for y in range(64):
        for x in range(64):
            if y<16 and x<32 or 16<=y<32 and x<56 or 48<=y<64 and 16<=x<48:
                shade=10 if (x+y)%4==0 else -8
                c=color if y<16 else tuple(v//3 for v in color)
                if 20<=y<=23:c=(154+i*6,119+i*4,61+i*5)
                px[y][x]=(*(max(0,min(255,v+shade)) for v in c),255)
    for x in [9,10,13,14]:px[11][x]=(250,224 if i<6 else 90,75,255)
    for x in range(10,14):px[14][x]=(35,25,29,255)
    for x in range(8,16):px[8][x]=(239,189,63,255)
    if i>=2:
        for x in [8,11,15]:px[7][x]=(255,214,92,255)
    raw=b''.join(b'\x00'+bytes(v for pixel in row for v in pixel) for row in px)
    data=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',64,64,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b'')
    target=ROOT/f'assets/prisonrankup/textures/entity/{name}.png';target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(data)
    # Each physical ticket receives its own registered item/model and color.
    ticket=name+'_ticket'
    card=[[(0,0,0,0) for _ in range(16)] for _ in range(16)]
    for y in range(2,14):
        for x in range(1,15):
            if x in (1,14) and y in (6,9):continue
            c=(108,70,35) if x in (1,14) or y in (2,13) else (238,218,162)
            if 5<=x<=10 and 5<=y<=10:c=color
            if y==7 and x in (6,9):c=(255,244,185)
            card[y][x]=(*c,255)
    raw=b''.join(b'\x00'+bytes(v for pixel in row for v in pixel) for row in card)
    ticket_png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b'')
    (ROOT/f'assets/prisonrankup/textures/item/{ticket}.png').write_bytes(ticket_png)
    write_json(ROOT/f'assets/prisonrankup/models/item/{ticket}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'prisonrankup:item/{ticket}'}})
    translations[f'item.prisonrankup.{ticket}']='Boss Ticket • '+name.replace('_',' ').title()
for lang in ['pt_br','en_us']:write_json(ROOT/f'assets/prisonrankup/lang/{lang}.json',translations)
print('Generated eleven original boss skins and registered ticket models.')
