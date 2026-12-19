"""Thirteen original miniature voxel companions, with six persistent rarity accents each."""
from pathlib import Path
import json
R=Path(__file__).resolve().parents[1]/'src/main/resources/assets/prisonrankup'
KINDS=['xp','farms','backpack','mining','money','tokens','combat','fortune','luck','gems','grove_wisp','astral_drake','battle_raven']
ACCENTS=['copper_block','iron_block','lapis_block','emerald_block','gold_block','amethyst_block']
def save(p,v):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(v,indent=2)+'\n',encoding='utf-8')
def model(kind,rarity):
 e=[]
 def box(x,y,z,w,h,d,t='body',glow=0):
  e.append({'from':[x,y,z],'to':[x+w,y+h,z+d],'faces':{f:{'texture':'#'+t,'uv':[0,0,16,16]} for f in ['up','down','north','south','east','west']},**({'light_emission':glow} if glow else {})})
 palette={'xp':('brown_wool','white_wool'),'farms':('moss_block','oak_log'),'backpack':('brown_wool','dark_oak_planks'),'mining':('gray_wool','pink_wool'),'money':('gold_block','iron_block'),'tokens':('light_blue_concrete','light_blue_stained_glass'),'combat':('light_gray_wool','white_wool'),'fortune':('orange_wool','white_wool'),'luck':('black_wool','white_wool'),'gems':('amethyst_block','purple_stained_glass'),'grove_wisp':('moss_block','lime_stained_glass'),'astral_drake':('crying_obsidian','purple_concrete'),'battle_raven':('black_wool','gray_wool')}
 body,light=palette[kind]
 if kind in ['gems','grove_wisp','tokens']:
  box(5.5,5,5.5,5,6,5);box(6.5,3.5,6.5,3,1.5,3,'accent');box(6.8,11,6.8,2.4,2.5,2.4,'light',9)
  for x in [1.5,11]:box(x,6,6,3.5,5,1,'light',6);box(x+1,5,6.5,1.5,1,1,'accent')
  box(6.1,8,5.2,1,1,.4,'eye',10);box(8.9,8,5.2,1,1,.4,'eye',10)
 else:
  box(5,3,5.5,6,5,6);box(4.5,7,3.5,7,6,6)
  for x in [5,9]:box(x,1.5,5,2,2,3,'light');box(x,1.5,10,2,2,2.5,'light')
  for x in [5.3,9]:box(x,9.5,3.15,1.7,1.6,.5,'light');box(x+.5,9.7,2.95,.7,1,.35,'eye')
  if kind in ['xp','battle_raven']:
   box(7.1,7.9,1.8,1.8,1.8,2,'beak');box(3,5,6,1.5,6,5,'light');box(11.5,5,6,1.5,6,5,'light')
   box(5,13,5,1.5,1.3,2,'body');box(9.5,13,5,1.5,1.3,2,'body')
   box(6,5,11,4,1,2,'body')
  elif kind=='money':
   box(2.5,3,5,2.5,7,3);box(11,3,5,2.5,7,3);box(7,7,2.5,2,2.5,2,'light');box(6,5.4,5.15,4,1.6,.5,'accent')
  elif kind=='farms':
   for x,y,z in [(3,11,5),(9,12,5),(5,13,8)]:box(x,y,z,4,2,4,'light')
   box(3,4,7,2,5,2,'accent');box(11,4,7,2,5,2,'accent');box(7,5,5.1,2,1.5,.5,'gem',7)
  elif kind=='astral_drake':
   box(6,7,1.5,4,2,3,'light')
   for x in [4.5,10]:box(x,12,6,1.5,3,1.5,'accent')
   for x in [1,11.5]:box(x,6,7,3.5,5,.6,'light');box(x,10,7,3.5,1,1,'accent')
   for j in range(3):box(7-j*.5,3+j*.6,11+j,2,1.6,2,'body')
  else:
   ear=4 if kind=='backpack' else 2
   for x in [4.8,9.7]:box(x,12,5.1,1.5,ear,1.5);box(x+.3,12.4,4.9,.8,ear-.5,.3,'light')
   box(6,7,2,4,2.4,2.5,'light');box(7.25,8,1.65,1.5,.9,.5,'eye')
   for j in range(3):box(7.2,3.5+j,10.8+j,1.6,1.7,2,'light' if j==2 else 'body')
   if kind=='backpack':box(3.5,4,7,2,3.5,4,'pack');box(10.5,4,7,2,3.5,4,'pack');box(5.5,8,9,5,1,2,'accent')
   if kind=='mining':box(4.2,12,3.2,7.6,.8,6.6,'accent');box(7,11.4,2.9,2,1.7,.6,'gem',14)
  # Rarity collar with an inset crystal, part of the creature instead of a floating generic charm.
  box(4.8,6.4,5.2,6.4,.7,6.6,'accent');box(7.4,6.1,4.8,1.2,1.2,.7,'gem',8+rarity)
 textures={'body':'minecraft:block/'+body,'light':'minecraft:block/'+light,'accent':'minecraft:block/'+ACCENTS[rarity],'eye':'minecraft:block/black_concrete','beak':'minecraft:block/yellow_concrete','gem':'minecraft:block/sea_lantern','pack':'minecraft:block/spruce_planks','particle':'minecraft:block/'+body}
 return {'credit':'Sky Prison original '+kind+' companion','ambientocclusion':False,'gui_light':'front','textures':textures,'elements':e,'display':{'gui':{'rotation':[18,205,0],'scale':[1,1,1]},'ground':{'scale':[1,1,1]},'fixed':{'rotation':[0,180,0],'scale':[1,1,1]}}}
entries=[]
for i,kind in enumerate(KINDS):
 for rarity in range(6):
  name=f'pet_{kind}_{rarity}_v8';save(R/'models/item'/f'{name}.json',model(kind,rarity));entries.append({'threshold':i*6+rarity,'model':{'type':'minecraft:model','model':'prisonrankup:item/'+name}})
save(R/'items/pet_charm.json',{'model':{'type':'minecraft:range_dispatch','property':'minecraft:custom_model_data','index':0,'entries':entries,'fallback':entries[0]['model']}})
print('78 pet models generated: recognizable species and six rarity accents.')
