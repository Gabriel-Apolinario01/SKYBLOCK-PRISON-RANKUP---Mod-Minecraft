"""Original block geometry, A–R themes; diagonal silhouettes with vanilla handheld transforms."""
from pathlib import Path
import json,zipfile
R=Path(__file__).resolve().parents[1]
A=R/'src/main/resources/assets/prisonrankup'
V=json.loads(zipfile.ZipFile(R/'.gradle-home/caches/neoformruntime/artifacts/minecraft_26.2_client.jar').read('assets/minecraft/models/item/handheld.json'))['display']
names=['rusty_sword','iron_sword','steel_sword','goblin_slayer','orc_slayer','demon_slayer','dragon_slayer','nether_slayer','void_slayer','god_slayer','netherite_sword','ice_sword','end_sword','chaos_sword','abyss_sword','dragon_sword','rainbow_sword','void_sword']
themes=[('Copper','copper_block','raw_copper_block','orange_stained_glass'),('Iron','iron_block','polished_andesite','white_stained_glass'),('Gold','gold_block','raw_gold_block','yellow_stained_glass'),('Lapis Lazuli','lapis_block','blue_concrete','blue_stained_glass'),('Redstone','redstone_block','red_concrete','red_stained_glass'),('Prismarine','prismarine_bricks','dark_prismarine','cyan_stained_glass'),('Diamond','diamond_block','cyan_concrete','light_blue_stained_glass'),('Emerald','emerald_block','green_concrete','lime_stained_glass'),('Obsidian','obsidian','black_concrete','purple_stained_glass'),('Quartz','quartz_block_top','pink_concrete','pink_stained_glass'),('Netherite','netherite_block','crying_obsidian','purple_stained_glass'),('Ice','blue_ice','packed_ice','light_blue_stained_glass'),('End','purpur_block','obsidian','magenta_stained_glass'),('Chaos','magma','redstone_block','orange_stained_glass'),('Abyss','blue_concrete','black_concrete','blue_stained_glass'),('Dragon','black_concrete','obsidian','purple_stained_glass'),('Rainbow','diamond_block','gold_block','magenta_stained_glass'),('Void','obsidian','black_concrete','purple_stained_glass')]
def save(path,data):path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,indent=2)+'\n',encoding='utf-8')
def model(kind,t,prestige):
 e=[]
 def box(x,y,z,w,h,d,tex='metal',glow=0):
  e.append({'from':[x,y,z],'to':[x+w,y+h,z+d],'rotation':{'origin':[8,8,8],'axis':'z','angle':-45},'faces':{face:{'texture':'#'+tex,'uv':[2,2,14,14]} for face in ['up','down','north','south','east','west']},**({'light_emission':glow} if glow else {})})
 # Long, thin handle: vanilla-like grip position, visible leather and a faceted pommel.
 box(7.45,-1,7.6,1.1,12.9 if kind!='sword' else 7,0.8,'wood')
 for y in [0,1.2,2.4,3.6,4.8]:box(7.25,y,7.45,1.5,.45,1.1,'grip')
 box(7.15,-1.3,7.25,1.7,.8,1.5,'trim');box(7.6,-1.6,7.5,.8,.4,1,'gem',8 if t>7 else 0)
 if kind=='sword':
  box(4.1,5.7,7.45,7.8,.75,1.1,'trim')
  for x in [3.5,10.8]:box(x,6,7.6,1.7,1.1,.8,'metal')
  box(6.9,6.5,7.6,2.2,9.3,.8)
  box(6.6,7.1,7.8,.4,8.2,.4,'edge');box(9,7.1,7.8,.4,8.2,.4,'edge')
  box(7.2,15.8,7.7,1.6,1,.6,'edge');box(7.6,16.8,7.8,.8,.8,.4,'edge')
  for y in [7,9,11,13,15]:box(7.8,y,7.45,.4,1.7,1.1,'gem',min(t,12))
  if t>=8:
   for x in [6.15,9.05]:
    for y in [8,11,14]:box(x,y,7.75,.8,.9,.5,'trim')
 elif kind=='pickaxe':
  box(4,11.3,7.5,8,1.4,1)
  for x,y,w,h in [(2.6,10.8,2,1.4),(1.4,9.8,1.5,1.6),(.5,8.5,1.2,1.8),(11.4,10.8,2,1.4),(13.1,9.8,1.5,1.6),(14.3,8.5,1.2,1.8)]:box(x,y,7.7,w,h,.6,'edge')
  box(6.9,10.8,7.2,2.2,2.4,1.6,'trim')
 else:
  box(2.4,11.2,7.5,8.9,1.4,1)
  box(1.4,9.4,7.6,2.1,2.4,.8,'edge');box(.9,8.6,7.75,1.4,1.4,.5,'edge')
  box(10.5,11.5,7.75,2,1,.5,'trim');box(6.9,10.8,7.2,2.2,2.4,1.6,'trim')
 if kind!='sword' and t>=8:
  for x in [3.8,10.5]:box(x,12.7,7.7,1.1,1.3,.6,'gem',10)
  for y in [6.2,8.2]:box(7.65,y,7.15,.7,.65,1.7,'gem',10)
 y=6 if kind=='sword' else 11.5
 box(7.4,y,7.05,1.2,1.3,1.9,'gem',min(t+2,14))
 if t in [11,12,14,17]:
  for x in [5,10.3]:box(x,y+.7,7.55,.7,1.8,.9,'gem',13)
 if t in [13,15]:
  # Fiery or dragon-wing guards that stay inside the normal tool silhouette.
  for side in [-1,1]:
   for j in range(3):box(8+side*(2+j)-.4,y+1+j*.6,7.5,1.1,1.4,.8,'gem' if t==13 else 'trim',10 if t==13 else 0)
 if t==16:
  for j,tex in enumerate(['red','orange','yellow','green','cyan','blue','purple']):box(7.5,(7 if kind=='sword' else 2)+j*1.3,7.25,1,1.25,1.5,tex,12)
  if kind!='sword':
   for j,tex in enumerate(['red','orange','yellow','green','cyan','blue','purple']):box(3.2+j*1.2,11.8,7.35,1.2,.6,1.3,tex,12)
 if prestige:
  for y in [0.5,2.9,5.2]:box(7.1,y,7.1,1.8,.22,1.8,'gem',14)
 title,metal,trim,gem=themes[t]
 textures={'wood':'minecraft:block/dark_oak_planks','grip':'minecraft:block/brown_wool','metal':'minecraft:block/'+metal,'edge':'minecraft:block/'+(metal if t<8 else trim),'trim':'minecraft:block/'+trim,'gem':'minecraft:block/'+gem,'particle':'minecraft:block/'+metal}
 textures.update({c:'minecraft:block/'+c+'_concrete' for c in ['red','orange','yellow','green','cyan','blue','purple']})
 return {'credit':'Sky Prison original '+title+' '+kind+' geometry','ambientocclusion':False,'gui_light':'front','textures':textures,'elements':e,'display':{**V,'gui':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[1,1,1]},'ground':{'translation':[0,3,0],'scale':[.5,.5,.5]},'fixed':{'rotation':[0,180,0],'scale':[1,1,1]}}}
for kind in ['sword','pickaxe','hoe']:
 entries=[]
 for i in range(36):
  name=f'{kind}_{i}_v8';save(A/'models/item'/f'{name}.json',model(kind,i%18,i>=18));entries.append({'threshold':i,'model':{'type':'minecraft:model','model':'prisonrankup:item/'+name}})
 for item in names if kind=='sword' else ['prison_pickaxe' if kind=='pickaxe' else 'harvest_hoe']:
  save(A/'items'/f'{item}.json',{'model':{'type':'minecraft:range_dispatch','property':'minecraft:custom_model_data','index':0,'entries':entries,'fallback':entries[0]['model']}})
print('108 models: 18 A–R forms + 18 Prestige forms for each tool. Exact vanilla handheld transforms.')
