"""Authored pixel geometry for the Prison RPG UI and equipment; no third-party art."""
from pathlib import Path
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/prisonrankup/textures'
GUI=ASSETS/'gui';GUI.mkdir(parents=True,exist_ok=True)
colors={'money':'#ecc058','tokens':'#58c6ec','gems':'#b582e8','xp':'#f6eaa0','crown':'#efb655','bag':'#bb875b','paw':'#92bf71','key':'#e9c266','crate':'#ae7244','sprout':'#80c269','pickaxe':'#8db8c6','sword':'#d4e2e3'}
for name,color in colors.items():
    im=Image.new('RGBA',(12,12));d=ImageDraw.Draw(im);edge='#24212b'
    if name=='money':
        d.rectangle((3,1,8,10),fill=edge);d.rectangle((1,3,10,8),fill=edge);d.rectangle((3,2,8,9),fill=color);d.rectangle((2,3,9,8),fill=color);d.line((4,3,4,7),fill='#fff0ae');d.line((7,4,7,8),fill='#a46831')
    elif name in ('gems','tokens'):
        d.polygon([(5,0),(10,4),(9,8),(5,11),(1,7),(1,4)],fill=edge);d.polygon([(5,1),(9,4),(8,8),(5,10),(2,7),(2,4)],fill=color);d.polygon([(5,1),(5,8),(2,4)],fill='#dcf4ed');d.line((5,8,8,5),fill='#456092')
    elif name=='xp':d.polygon([(5,0),(7,3),(11,4),(8,7),(9,11),(5,9),(1,11),(2,7),(0,4),(4,3)],fill=edge);d.polygon([(5,2),(7,4),(9,4),(7,6),(7,9),(5,8),(3,9),(3,6),(2,4),(4,4)],fill=color)
    elif name=='crown':d.polygon([(0,2),(3,5),(5,1),(8,5),(11,2),(10,10),(1,10)],fill=edge);d.polygon([(2,4),(3,6),(5,3),(8,6),(9,4),(9,8),(2,8)],fill=color);d.point((5,7),fill='#a75067')
    elif name=='bag':d.rectangle((3,1,8,4),outline=edge);d.rectangle((1,3,10,10),fill=edge);d.rectangle((2,4,9,9),fill=color);d.rectangle((3,4,8,6),fill='#e6c390');d.rectangle((5,5,6,7),fill='#5a626b')
    elif name=='paw':
        d.ellipse((3,5,9,11),fill=edge);d.ellipse((4,6,8,10),fill=color)
        for x,y in [(0,3),(3,0),(7,0),(9,3)]:d.rectangle((x,y,min(11,x+2),y+3),fill=color)
    elif name=='key':d.rectangle((1,1,6,6),fill=edge);d.rectangle((2,2,5,5),fill=color);d.rectangle((3,3,4,4),fill=edge);d.line((6,6,10,10),fill=color,width=2);d.point((10,7),fill=color)
    elif name=='sprout':d.line((5,5,5,11),fill='#5f8251',width=2);d.polygon([(0,1),(4,2),(5,6),(1,5)],fill=color);d.polygon([(6,4),(8,1),(11,0),(10,5),(6,7)],fill=color)
    elif name=='crate':d.rectangle((0,3,11,11),fill=edge);d.rectangle((1,2,10,9),fill=color);d.line((1,6,10,6),fill=edge);d.rectangle((5,5,6,7),fill='#e9cc7b')
    else:
        d.line((2,10,8,3),fill=edge,width=3);d.line((2,10,8,3),fill='#b98757',width=2)
        if name=='pickaxe':d.line([(2,2),(6,1),(10,4),(10,7)],fill=color,width=2)
        else:d.line((6,6,10,1),fill=color,width=3);d.line((4,5,8,9),fill='#dfbc62',width=2)
    im.save(GUI/f'{name}.png')
PALETTE=[('#ad8051','#e1b47a','#684831'),('#8d9eac','#cfdae0','#46576a'),('#bacbd2','#f0f6e9','#576d7b'),('#dcae42','#fff0a2','#986226'),('#52bfd4','#b2f6ee','#285c87'),('#46b37e','#b3f4a0','#24604e'),('#695979','#bfa1d6','#34283f'),('#637685','#b1c0c9','#333a4d'),('#9062c8','#e2b7ff','#392e65'),('#e4c886','#ffffd8','#9c783e')]
SWORDS=['rusty_sword','iron_sword','steel_sword','goblin_slayer','orc_slayer','demon_slayer','dragon_slayer','nether_slayer','void_slayer','god_slayer']
previews=[]
for sword in (False,True):
    for tier,(base,light,dark) in enumerate(PALETTE):
        for prestige in (False,True):
            im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);edge='#242332'
            if sword:
                d.line((6,28,15,18),fill=edge,width=5);d.line((7,27,15,18),fill='#9b6c43',width=3)
                for n in range(3):d.line((7+n*2,25-n*2,10+n*2,26-n*2),fill='#d2aa73')
                d.polygon([(12,17),(25,3),(29,1),(30,5),(16,21)],fill=edge)
                d.polygon([(13,17),(26,4),(29,2),(28,6),(16,19)],fill=base)
                d.line((14,17,28,3),fill=light,width=1);d.line((16,18,28,6),fill=dark)
                d.line((9,15,19,24),fill=edge,width=4);d.line((10,16,18,23),fill='#bc985e',width=2)
                d.rectangle((5,27,8,29),fill=dark);d.point((6,27),fill=light)
                if tier>=3:d.polygon([(12,17),(15,17),(16,20),(13,20)],fill=light)
                if tier>=6:d.line((17,14,25,6),fill='#8ddded',width=1)
                if prestige:d.polygon([(9,14),(8,10),(13,14),(16,16),(21,18),(24,23),(20,22),(15,18)],fill='#f1cc72');d.point((14,16),fill='#fff9bc')
            else:
                d.line((6,28,20,9),fill=edge,width=5);d.line((7,27,20,9),fill='#926139',width=3);d.line((7,26,19,10),fill='#d0a06b')
                for n in (0,3,6):d.line((8+n,24-n,11+n,26-n),fill='#58453f',width=1)
                d.polygon([(2,9),(6,5),(14,3),(21,4),(26,8),(29,14),(29,22),(26,18),(23,12),(20,10),(14,8),(7,9)],fill=edge)
                d.polygon([(4,8),(7,6),(14,4),(21,5),(25,9),(28,15),(28,19),(26,16),(23,10),(19,8),(14,7),(7,8)],fill=base)
                d.line([(5,7),(14,4),(21,5),(25,9)],fill=light,width=1);d.line([(10,7),(17,7),(23,10),(27,16)],fill=dark,width=1)
                d.rectangle((16,7,19,11),fill=dark);d.rectangle((17,8,18,10),fill=light)
                if tier>=3:d.polygon([(7,6),(9,5),(11,7),(9,9),(7,9)],fill=light)
                if tier>=6:d.polygon([(20,5),(22,2),(24,6),(23,8)],fill='#9bdef0')
                if prestige:d.polygon([(10,5),(10,1),(14,3),(17,1),(19,5),(15,6)],fill='#e8c068');d.line([(22,8),(25,10),(27,14)],fill='#fff0b1');d.rectangle((5,26,7,28),fill='#f2d288')
            # Fine material marks stay inside a shared, recognizable silhouette.
            if tier==0 and not sword:d.line((10,6,13,6),fill=dark)
            if tier>=4:d.point((25,8 if sword else 10),fill='#f8ffde')
            name=(SWORDS[tier] if sword else f'pickaxe_{tier}')+('_prestige' if prestige else '')
            im.save(ASSETS/'item'/f'{name}.png');previews.append((name,im))
sheet=Image.new('RGB',(800,4*115),'#292831');d=ImageDraw.Draw(sheet)
for i,(name,im) in enumerate(previews):
    x=(i%10)*80;y=(i//10)*115;sheet.paste(im.resize((64,64),Image.Resampling.NEAREST),(x+8,y+8),im.resize((64,64),Image.Resampling.NEAREST));d.text((x+4,y+79),name.replace('prestige','P')[:13],fill='#efdab1')
(ROOT/'docs/evidence').mkdir(parents=True,exist_ok=True);sheet.save(ROOT/'docs/evidence/equipment-art-04.png')
print('Generated 12 original UI icons and 40 equipment silhouettes.')
