"""Assemble private review artifacts. Passing these checks does not grant distribution rights."""
from pathlib import Path
import hashlib, json, re, shutil, zipfile

ROOT = Path(__file__).resolve().parents[1]
VERSION = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text(encoding='utf-8')).group(1)
OUT = ROOT / 'dist' / VERSION
if OUT.exists() and any(OUT.iterdir()):
    raise SystemExit('Output directory is not empty. Use a fresh checkout to preserve existing artifacts.')
JARS = {loader: ROOT / directory / f'sky-prison-{loader}-26.2-{VERSION}.jar' for loader,directory in [('neoforge','build/libs'),('forge','forge/build/libs')]}

def zip_files(destination, entries):
    with zipfile.ZipFile(destination, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
        for name, path in sorted(entries):
            info=zipfile.ZipInfo(name, (2026,9,8,0,0,0))
            info.compress_type=zipfile.ZIP_DEFLATED
            info.external_attr=(0o755 if name.endswith('gradlew') else 0o644)<<16
            archive.writestr(info,path.read_bytes())
    with zipfile.ZipFile(destination) as archive:
        if archive.testzip() is not None: raise RuntimeError(f'Corrupt archive: {destination}')

for loader,JAR in JARS.items():
    if not JAR.is_file(): raise SystemExit(f'Build {loader} before packaging.')
    with zipfile.ZipFile(JAR) as archive:
        names=archive.namelist()
        metadata='META-INF/neoforge.mods.toml' if loader=='neoforge' else 'META-INF/mods.toml'
        required=[metadata,'prisonrankup.mixins.json','br/com/prisonrankup/PrisonRankup.class','br/com/prisonrankup/core/Rebirth.class','br/com/prisonrankup/farm/HoeEnchants.class','br/com/prisonrankup/farm/CropPurchases.class','br/com/prisonrankup/farm/PlantedCrops.class','br/com/prisonrankup/world/PlotDeletion.class','br/com/prisonrankup/equipment/HarvestHoe.class','data/prisonrankup/dimension/prison.json','data/prisonrankup/schematics/manifest.json']
        required += [f'assets/prisonrankup/models/item/{kind}_{tier}_v8.json' for kind in ['pickaxe','sword','hoe'] for tier in range(36)]
        required += ['br/com/prisonrankup/core/QuestChains.class','br/com/prisonrankup/spawner/PlacedSpawners.class','br/com/prisonrankup/spawner/SpawnerCatalog.class','br/com/prisonrankup/game/MenuNavigation.class','br/com/prisonrankup/client/CrateRewardScreen.class']
        required += ['br/com/prisonrankup/core/ActiveContracts.class','br/com/prisonrankup/spawner/SpawnerStorage.class','br/com/prisonrankup/spawner/SpawnerStorageMenu.class']
        required += ['br/com/prisonrankup/collection/PetCare.class','br/com/prisonrankup/collection/TraitMilestones.class','br/com/prisonrankup/collection/PhysicalKeys.class','br/com/prisonrankup/boss/BossTrials.class']
        required += ['br/com/prisonrankup/data/PlayerProgressFiles.class','br/com/prisonrankup/mixin/AzaleaGrowthMixin.class']
        required += ['br/com/prisonrankup/game/BoundItems.class','br/com/prisonrankup/mixin/BoundDropMixin.class','br/com/prisonrankup/mixin/BoundActionMixin.class','br/com/prisonrankup/mixin/CreativeBoundItemsMixin.class','br/com/prisonrankup/world/IslandRespawn.class','br/com/prisonrankup/mixin/IslandRespawnMixin.class']
        required += [p.relative_to(ROOT/'src/main/resources').as_posix() for p in (ROOT/'src/main/resources/assets/prisonrankup/models/item').glob('pet_*_v8.json')]
        if sum(n.startswith('assets/prisonrankup/models/item/pet_') and n.endswith('_v8.json') for n in names)!=78:raise SystemExit('Expected 78 pet model variants.')
        if loader=='forge': required += ['prisonrankup.forge.mixins.json','br/com/prisonrankup/mixin/ForgeBlockDataMixin.class']
        missing=[name for name in required if name not in names]
        if missing: raise SystemExit(f'{loader} JAR incomplete: {missing}')
        metadata_text=archive.read(metadata).decode()
        if VERSION not in metadata_text: raise SystemExit('Rebuild: mismatching version.')
        if 'displayName="Sky Prison"' not in metadata_text or 'modId="prisonrankup"' not in metadata_text:raise SystemExit('Incorrect public brand or registry identity.')
        if loader=='forge' and json.loads(archive.read('prisonrankup.mixins.json'))['compatibilityLevel']!='JAVA_21': raise SystemExit('Incorrect Forge Mixin compatibility.')
        mixins=json.loads(archive.read('prisonrankup.mixins.json'))
        if 'IslandRespawnMixin' not in mixins['mixins']:raise SystemExit('Missing island respawn registration.')
        if 'AzaleaGrowthMixin' not in mixins['mixins']:raise SystemExit('Missing island tree rank check.')
        if not {'BoundDropMixin','BoundActionMixin','MenuClickMixin','MenuInventoryMixin'}.issubset(mixins['mixins']) or 'CreativeBoundItemsMixin' not in mixins.get('client',[]):raise SystemExit('Missing bound-item protection registration.')
        for name in names:
            if name.endswith('.json'):json.loads(archive.read(name))
        manifest=json.loads(archive.read('data/prisonrankup/schematics/manifest.json'))
        if manifest!=json.loads((ROOT/'src/main/resources/data/prisonrankup/schematics/manifest.json').read_text(encoding='utf-8')):raise SystemExit('Rebuild: embedded schematic manifest differs from current sources.')
        if len(manifest)!=22:raise SystemExit('Expected all 22 supplied schematics.')
        expected = {'data/prisonrankup/schematics/' + entry['file'] for entry in manifest}
        if {n for n in names if n.endswith('.schem')} != expected:
            raise SystemExit('JAR must contain exactly the active schematics. Rebuild both loaders.')
        if any(n.startswith(('docs/evidence/', 'logs/', 'saves/')) or n.endswith(('.log', '.bak', '.backup', '.tmp', '.zip', '.jar', '.env', '.key', '.pem')) for n in names):
            raise SystemExit('Unexpected private or nested file in the JAR.')
        for entry in manifest:
            if hashlib.sha256(archive.read('data/prisonrankup/schematics/'+entry['file'])).hexdigest()!=entry['sha256']:raise SystemExit('Schematic hash mismatch: '+entry['file'])
        if any(name.startswith(('net/minecraft/','net/minecraftforge/','net/neoforged/')) for name in names):raise SystemExit('Runtime dependencies must not be bundled.')
        if archive.testzip() is not None:raise SystemExit('Corrupt JAR.')

roots = [
    'README.md', 'CREDITS.md', 'STATUS.md', 'CHANGELOG.md', 'LICENSE', 'THIRD_PARTY_NOTICES.md',
    'licenses/GRADLE-LICENSE.txt', 'licenses/GRADLE-NOTICE.txt',
    'docs/INSTALLATION.md', 'docs/ARCHITECTURE_10.md', 'docs/DEPENDENCIES.md',
    'docs/BALANCE_091.md', 'docs/BALANCE_092.md', 'docs/CURSEFORGE-UPDATE-1.0.0.md',
    'docs/CURSEFORGE-UPDATE-0.9.2.md', 'docs/ASSET_ORIGINS.md',
    'config-examples/deep-prison-crates.json', 'config-examples/prisonrankup-balance.json',
    'config-examples/prisonrankup-boss-crate.json', 'config-examples/prisonrankup-crates.json',
]
source_paths = ['.gitignore', 'scripts/build.ps1', 'scripts/prepare_forge07.py', 'scripts/package_release.py',
                'scripts/generate_resources.py', 'scripts/generate_rpg_art.py', 'scripts/pet_models08.py',
                'scripts/tool_models08.py', 'scripts/inspect_schematics.py']
for prefix in ('', 'forge/'):
    source_paths += [prefix + name for name in ('build.gradle', 'settings.gradle', 'gradle.properties',
                     'gradlew', 'gradlew.bat', 'gradle/wrapper/gradle-wrapper.jar',
                     'gradle/wrapper/gradle-wrapper.properties')]
for folder, extensions in {
    'src/main/java': {'.java'}, 'src/test/java': {'.java'},
    'src/main/resources': {'.png', '.json', '.nbt', '.toml', '.mcmeta'},
    'forge/src/main/resources': {'.json', '.toml'},
    'test-packs': {'.json', '.mcmeta'}, 'forge/test-packs': {'.json', '.mcmeta'},
}.items():
    source_paths.extend(p.relative_to(ROOT).as_posix() for p in (ROOT / folder).rglob('*')
                        if p.is_file() and p.suffix in extensions)
source_paths.extend('src/main/resources/' + name for name in expected)
def gather(paths):
    files=[]
    for entry in paths:
        path=ROOT/entry
        if not path.is_file() or path.resolve() != path or not path.resolve().is_relative_to(ROOT):
            raise SystemExit(f'Missing or redirected package input: {entry}')
        files.append((entry,path))
    return files

docs=gather(roots)
source=docs+gather(source_paths)
OUT.mkdir(parents=True,exist_ok=True)
outputs=[]
for loader,JAR in JARS.items():
    target=OUT/JAR.name;shutil.copy2(JAR,target);outputs.append(target)
    playable=OUT/f'SKY-PRISON-{VERSION}-{loader}-play.zip'
    zip_files(playable,[(f'mods/{JAR.name}',JAR)]+docs);outputs.append(playable)
sources=OUT/f'SKY-PRISON-{VERSION}-sources.zip';zip_files(sources,source);outputs.append(sources)
for name in ['README.md','STATUS.md','CHANGELOG.md']:
    target=OUT/name;shutil.copy2(ROOT/name,target);outputs.append(target)
manifest={p.name:{'bytes':p.stat().st_size,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in outputs}
(OUT/f'SHA256-{VERSION}.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
print(json.dumps(manifest,indent=2))
