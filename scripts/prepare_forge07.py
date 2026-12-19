"""Generate the Forge source variant from shared game code; loader differences stay explicit here."""
from pathlib import Path
import re,shutil,json
R=Path(__file__).resolve().parents[1];F=R/'forge';F.mkdir(exist_ok=True)
version_match=re.search(r"^version\s*=\s*['\"]([^'\"]+)['\"]",(R/'build.gradle').read_text(encoding='utf-8'),re.MULTILINE)
if version_match is None:raise ValueError('Missing release version in root build.gradle')
VERSION=version_match.group(1)
def out(path,text):p=F/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
for name in ['gradlew','gradlew.bat','gradle/wrapper/gradle-wrapper.jar','gradle/wrapper/gradle-wrapper.properties']:
 p=F/name;p.parent.mkdir(parents=True,exist_ok=True)
 if not p.exists():shutil.copy2(R/'.tools/forge-mdk07'/name,p)
out(Path('settings.gradle'),"pluginManagement { repositories { gradlePluginPortal(); maven { url = 'https://maven.minecraftforge.net/' } } }\nrootProject.name='sky-prison-forge'\n")
out(Path('gradle.properties'),'org.gradle.jvmargs=-Xmx3G\norg.gradle.daemon=false\norg.gradle.java.installations.auto-download=false\n')
out(Path('build.gradle'),'''plugins { id 'java'; id 'net.minecraftforge.gradle' version '7.0.17' }
version='__MOD_VERSION__'
group='br.com.prisonrankup'
base { archivesName='sky-prison-forge-26.2' }
java.toolchain.languageVersion=JavaLanguageVersion.of(25)
sourceSets.main.java.srcDirs=['build/generated/java']
sourceSets.main.resources.srcDirs=['../src/main/resources','src/main/resources']
sourceSets.main.resources.exclude('META-INF/neoforge.mods.toml')
sourceSets.main.resources.exclude('data/prisonrankup/schematics/spawn1.schem')
sourceSets.main.output.resourcesDir=layout.buildDirectory.dir('classes/java/main').get().asFile
sourceSets.test.java.srcDirs=['../src/test/java']
minecraft { runs { configureEach { workingDir=layout.projectDirectory.dir('run'); mods { register('prisonrankup') { source(sourceSets.main) } }; args '--mixin.config','prisonrankup.mixins.json','--mixin.config','prisonrankup.forge.mixins.json'; systemProperty 'eventbus.api.strictRuntimeChecks','true' }; register('client'); register('server') { args '--nogui' }; register('gameTestServer') { args '--packs',file('test-packs').absolutePath; systemProperty 'forge.gameTestServer','true'; systemProperty 'forge.enabledGameTestNamespaces','prisonrankup' } } }
repositories { minecraft.mavenizer(it); maven fg.forgeMaven; maven fg.minecraftLibsMaven; mavenCentral() }
dependencies { implementation minecraft.dependency('net.minecraftforge:forge:26.2-65.1.0'); testImplementation 'org.junit.jupiter:junit-jupiter:5.10.2'; testRuntimeOnly 'org.junit.platform:junit-platform-launcher:1.10.2' }
tasks.named('test'){useJUnitPlatform()}
tasks.named('processResources'){filesMatching('*.mixins.json'){filter { line -> line.replace('JAVA_25','JAVA_21') }}}
tasks.withType(JavaCompile).configureEach { options.encoding='UTF-8'; options.compilerArgs+=['-Xmaxerrs','300'] }
tasks.withType(AbstractArchiveTask).configureEach { preserveFileTimestamps=false; reproducibleFileOrder=true }
tasks.withType(Jar).configureEach { duplicatesStrategy=DuplicatesStrategy.EXCLUDE }
tasks.named('jar'){manifest { attributes 'MixinConfigs':'prisonrankup.mixins.json,prisonrankup.forge.mixins.json','Implementation-Version':project.version };from('../LICENSE','../THIRD_PARTY_NOTICES.md')}
'''.replace('__MOD_VERSION__',VERSION))
out(Path('src/main/resources/META-INF/mods.toml'),'''modLoader="javafml"
loaderVersion="[65,)"
license="MIT"
[[mods]]
modId="prisonrankup"
version="__MOD_VERSION__"
displayName="Sky Prison"
description="Sky Prison: mining, farming, evolving equipment and your own Skyblock island."
[[dependencies.prisonrankup]]
modId="forge"
mandatory=true
versionRange="[65.1.0,66)"
ordering="NONE"
side="BOTH"
[[dependencies.prisonrankup]]
modId="minecraft"
mandatory=true
versionRange="[26.2]"
ordering="NONE"
side="BOTH"
'''.replace('__MOD_VERSION__',VERSION))
for p in (R/'src/main/java').rglob('*.java'):
 if 'GameTest' in p.name and p.name!='ProgressionSevenGameTests.java':continue
 s=p.read_text(encoding='utf-8')
 if p.name=='ProgressionSevenGameTests.java':
  s=s.replace('public final class ProgressionSevenGameTests','@net.minecraftforge.gametest.GameTestNamespace("prisonrankup")\npublic final class ProgressionSevenGameTests')
  s=re.sub(r'@br\.com\.prisonrankup\.compat\.DeepTest\(template="empty",timeoutTicks=(\d+),batch="progression_seven"\)',r'@net.minecraftforge.gametest.GameTest(structure="prisonrankup:empty",maxTicks=\1)\n    @net.minecraftforge.gametest.GameTestDontPrefix',s)
  s=s.replace('new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"island-seven"))','new net.minecraft.server.level.ServerPlayer(level.getServer(),level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"island-seven"),net.minecraft.server.level.ClientInformation.createDefault())')
  s=s.replace('new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"menu-seven"))','new net.minecraft.server.level.ServerPlayer(level.getServer(),level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"menu-seven"),net.minecraft.server.level.ClientInformation.createDefault())')
  s=re.sub(r'new net\.neoforged\.neoforge\.common\.util\.FakePlayer\(level,new com\.mojang\.authlib\.GameProfile\(java\.util\.UUID\.randomUUID\(\),"([^"]+)"\)\)',r'new br.com.prisonrankup.loader.ForgeTestPlayer(level,"\1")',s)
 s=re.sub(r'@net\.neoforged\.fml\.common\.EventBusSubscriber\([^\n]+\)\n','',s)
 for a,b in [
 ('net.neoforged.neoforge','net.minecraftforge'),('net.neoforged.fml','net.minecraftforge.fml'),('net.neoforged.api','net.minecraftforge.api'),
 ('net.neoforged.bus.api.IEventBus','net.minecraftforge.eventbus.api.bus.BusGroup'),('net.neoforged.bus.api.SubscribeEvent','net.minecraftforge.eventbus.api.listener.SubscribeEvent'),('net.neoforged.bus.api.EventPriority','net.minecraftforge.eventbus.api.listener.Priority'),('net.neoforged.bus.api.*','net.minecraftforge.eventbus.api.bus.*;\nimport net.minecraftforge.eventbus.api.listener.*'),
 ('IEventBus','BusGroup'),('EventPriority','Priority'),('common.NeoForge','common.MinecraftForge'),('NeoForge.EVENT_BUS','MinecraftForge.EVENT_BUS'),
 ('net.minecraftforge.event.tick.ServerTickEvent','net.minecraftforge.event.TickEvent.ServerTickEvent'),('net.minecraftforge.client.event.ClientTickEvent','net.minecraftforge.event.TickEvent.ClientTickEvent'),
 ('net.minecraftforge.event.level.block.BreakBlockEvent','net.minecraftforge.event.level.BlockEvent.BreakEvent'),('LivingIncomingDamageEvent','LivingHurtEvent'),
 ('DeferredRegister.Items','br.com.prisonrankup.loader.ForgeItems'),('DeferredRegister.createItems(','new br.com.prisonrankup.loader.ForgeItems('),
 ('ModConfigSpec','ForgeConfigSpec'),('net.minecraftforge.common.util.BlockSnapshot','net.minecraftforge.common.util.BlockSnapshot'),
 ('.setCanceled(true)','.cancel()'),('.isCanceled()','.isCancelled()'),
 ('DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE','DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE'),
 ('@Override public boolean isDamageable(ItemStack stack){return false;}',''),
 ('player instanceof net.minecraftforge.common.util.FakePlayer','player.connection == null'),
 ('CompoundTag.CODEC.xmap(load,save)))','CompoundTag.CODEC.xmap(load,save),null))'),
 ('stack.supportsEnchantment(enchantment)','stack.canApplyAtEnchantingTable(enchantment)'),
 ('barrel.getPersistentData()','((br.com.prisonrankup.loader.PersistentBlockData)barrel).deepPrisonData()')]:s=s.replace(a,b)
 if p.name=='PrisonRankup.java':
  s=s.replace('net.minecraftforge.eventbus.api.bus.BusGroup bus, net.minecraftforge.fml.ModContainer container','net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext container')
  s=s.replace('        container.registerConfig','        var bus=container.getModBusGroup();\n        container.registerConfig').replace('        br.com.prisonrankup.compat.DeepGameTestRegistry.register(bus);','        if(Boolean.getBoolean("forge.gameTestServer"))br.com.prisonrankup.loader.ForgeTests.register(bus);')
  s=s.replace('br.com.prisonrankup.collection.PetVisuals.class);','br.com.prisonrankup.collection.PetVisuals.class);\n        if(net.minecraftforge.fml.loading.FMLEnvironment.dist==net.minecraftforge.api.distmarker.Dist.CLIENT)br.com.prisonrankup.loader.ForgeClient.register();')
 if p.name=='BossManager.java':s=s.replace('modBus.addListener(BossManager::attributes);','').replace('private static void attributes(','@SubscribeEvent public static void attributes(')
 if p.name=='NpcServices.java':s=s.replace('bus.addListener((EntityAttributeCreationEvent e)','EntityAttributeCreationEvent.BUS.addListener((EntityAttributeCreationEvent e)').replace('net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(NpcServices.class);','EntityJoinLevelEvent.BUS.addListener(NpcServices::join);')
 s=s.replace('net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(br.com.prisonrankup.collection.PetVisuals.class);','net.minecraftforge.event.entity.EntityJoinLevelEvent.BUS.addListener(br.com.prisonrankup.collection.PetVisuals::join);')
 if p.name=='GameEvents.java':
  s=s.replace('var server = event.getServer();','var server = event.server();')
  # Forge 26.2's block-break hook checks Result.DENY; cancellation alone only stops listeners.
  a=s.index('public static void breakBlock(');b=s.index('@SubscribeEvent public static void place(',a)
  block=s[a:b].replace('event.cancel();','event.setResult(net.minecraftforge.common.util.Result.DENY);event.cancel();')
  block=block.replace('if (!(event.getLevel()', 'if(event.getResult().isDenied())return;\n        if (!(event.getLevel()',1)
  block=block.replace('if(event.isCancelled()||','if(event.isCancelled()||event.getResult().isDenied()||')
  s=s[:a]+block+s[b:]
 if p.name=='ProgressionSevenGameTests.java':
  s=re.sub(r'new net\.minecraftforge\.event\.level\.BlockEvent\.BreakEvent\(([^;\n]+),player\)',r'new net.minecraftforge.event.level.BlockEvent.BreakEvent(\1,player,net.minecraftforge.common.util.Result.DEFAULT)',s)
  s=re.sub(r'(\w+)\.isCancelled\(\)',r'\1.getResult().isDenied()',s)
 if p.name=='ClientRuntime.java':
  a=s.index('        @SubscribeEvent public static void payloads(');b=s.index('        @SubscribeEvent public static void keys(',a);s=s[:a]+s[b:]
  s=s.replace('e.registerCategory(CATEGORY);','net.minecraft.client.KeyMapping.Category.register(br.com.prisonrankup.compat.Ids.of("prisonrankup","controls"));')
  s=s.replace('RegisterGuiLayersEvent','AddGuiOverlayLayersEvent').replace('e.registerAboveAll(','e.getLayeredDraw().add(')
  s=s.replace('    public static void receive(PrisonNetwork.State state)', '    public static void receiveGain(PrisonNetwork.MiningGain gain){GAINS.add(gain.item(),gain.amount(),System.currentTimeMillis());}\n    public static void receive(PrisonNetwork.State state)')
 if p.name=='MiningNotices.java':s=s.replace('net.minecraftforge.network.PacketDistributor.sendToPlayer(player,','br.com.prisonrankup.network.PrisonNetwork.sendPayload(player,')
 if p.name=='PrisonNetwork.java':
  s=s.replace('import net.minecraftforge.network.event.RegisterPayloadHandlersEvent;','')
  a=s.index('    public static void register(');b=s.index('    public record MiningGain',a);s=s[:a]+s[b:]
  a=s.index('    private static void payloads(');b=s.index('    public static void logout(',a)
  s=s[:a]+'''    private static net.minecraftforge.network.Channel<CustomPacketPayload> channel;
    public static void register(net.minecraftforge.eventbus.api.bus.BusGroup bus){
        channel=net.minecraftforge.network.ChannelBuilder.named("prisonrankup:main").networkProtocolVersion(8).payloadChannel().play()
            .serverbound().addMain(Request.TYPE,Request.CODEC.cast(),(request,ctx)->{
                ServerPlayer player=ctx.getSender();if(player==null||request.sequence<1||!player.isAlive())return;
                int previous=SEQUENCE.getOrDefault(player.getUUID(),0);if(request.sequence<=previous)return;
                SEQUENCE.put(player.getUUID(),request.sequence);GameActions.execute(player,request.action,request.argument);
            }).clientbound().addMain(State.TYPE,State.CODEC.cast(),(state,ctx)->br.com.prisonrankup.client.ClientRuntime.receive(state))
            .addMain(MiningGain.TYPE,MiningGain.CODEC.cast(),(gain,ctx)->br.com.prisonrankup.client.ClientRuntime.receiveGain(gain)).build();
    }
    public static void request(String action,String argument){channel.send(new Request(++clientSequence,action,argument),PacketDistributor.SERVER.noArg());}
    public static void sendPayload(ServerPlayer player,CustomPacketPayload payload){if(player.connection!=null)channel.send(payload,PacketDistributor.PLAYER.with(player));}
    public static void send(ServerPlayer player,View view,boolean open){sendPayload(player,new State(PrisonData.JSON.toJson(view),open));}
''' +s[b:]
 # EventBus 7 cancellation is the listener's boolean return value, not mutable event state.
 s=s.replace('event.isCancelled()','false')
 s=re.sub(r'@Override public boolean isDamageable\(ItemStack stack\)\s*\{\s*return false;\s*\}','',s)
 methods=list(re.finditer(r'(@SubscribeEvent(?:\([^\n]*?\))?\s+public static )void (\w+)\([^)]*\)\s*\{',s))
 for method in reversed(methods):
  start=method.end();depth=1;end=start
  while depth:
   if s[end]=='{':depth+=1
   elif s[end]=='}':depth-=1
   end+=1
  body=s[start:end-1]
  if '.cancel()' not in body:continue
  body=re.sub(r'\b(?:event|e)\.cancel\(\)','deepCancelled=true',body)
  body=re.sub(r'\breturn\s*;', 'return deepCancelled;',body)
  header=s[method.start():start].replace('static void','static boolean')
  s=s[:method.start()]+header+'boolean deepCancelled=false;'+body+'\nreturn deepCancelled;\n}'+s[end:]
 out(Path('build/generated/java')/p.relative_to(R/'src/main/java'),s)
out(Path('build/generated/java/br/com/prisonrankup/loader/ForgeItems.java'),'''package br.com.prisonrankup.loader;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.registries.DeferredRegister;
public final class ForgeItems {
 private final DeferredRegister<Item> items;
 public ForgeItems(String namespace){items=DeferredRegister.create(Registries.ITEM,namespace);}
 public <I extends Item> java.util.function.Supplier<I> registerItem(String id,java.util.function.Function<Item.Properties,I> factory){return items.register(id,()->factory.apply(new Item.Properties().setId(items.key(id))));}
 public void register(net.minecraftforge.eventbus.api.bus.BusGroup bus){items.register(bus);}
}
''')
out(Path('build/generated/java/br/com/prisonrankup/loader/ForgeClient.java'),'''package br.com.prisonrankup.loader;
public final class ForgeClient {
 public static void register(){
  net.minecraftforge.event.TickEvent.ClientTickEvent.Post.BUS.addListener(br.com.prisonrankup.client.ClientRuntime::tick);
  net.minecraftforge.client.event.RegisterKeyMappingsEvent.BUS.addListener(br.com.prisonrankup.client.ClientRuntime.Registration::keys);
  net.minecraftforge.client.event.AddGuiOverlayLayersEvent.BUS.addListener(br.com.prisonrankup.client.ClientRuntime.Registration::overlays);
  net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers.BUS.addListener(br.com.prisonrankup.boss.BossClient::renderers);
 }
}
''')
print('Forge variant generated from shared sources.')
out(Path('src/main/resources/prisonrankup.forge.mixins.json'),'''{"required":true,"minVersion":"0.8.5","package":"br.com.prisonrankup.mixin","compatibilityLevel":"JAVA_25","mixins":["ForgeBlockDataMixin"],"injectors":{"defaultRequire":1}}''')
out(Path('build/generated/java/br/com/prisonrankup/loader/PersistentBlockData.java'),'''package br.com.prisonrankup.loader;
public interface PersistentBlockData { net.minecraft.nbt.CompoundTag deepPrisonData(); }
''')
out(Path('build/generated/java/br/com/prisonrankup/mixin/ForgeBlockDataMixin.java'),'''package br.com.prisonrankup.mixin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.world.level.block.entity.BlockEntity.class)
public abstract class ForgeBlockDataMixin implements br.com.prisonrankup.loader.PersistentBlockData {
 @Unique private CompoundTag deepPrison$persisted=new CompoundTag();
 public CompoundTag deepPrisonData(){return deepPrison$persisted;}
 @Inject(method="loadAdditional",at=@At("TAIL")) private void deepPrison$load(ValueInput input,CallbackInfo ci){deepPrison$persisted=input.read("NeoForgeData",CompoundTag.CODEC).orElseGet(CompoundTag::new);}
 @Inject(method="saveAdditional",at=@At("TAIL")) private void deepPrison$save(ValueOutput output,CallbackInfo ci){if(!deepPrison$persisted.isEmpty())output.store("NeoForgeData",CompoundTag.CODEC,deepPrison$persisted.copy());}
}
''')

out(Path('build/generated/java/br/com/prisonrankup/loader/ForgeTestPlayer.java'),'''package br.com.prisonrankup.loader;
public class ForgeTestPlayer extends net.minecraft.server.level.ServerPlayer {
 public ForgeTestPlayer(net.minecraft.server.level.ServerLevel level,String name){super(level.getServer(),level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),name),net.minecraft.server.level.ClientInformation.createDefault());}
 @Override public void sendSystemMessage(net.minecraft.network.chat.Component message){}
 @Override public void sendSystemMessage(net.minecraft.network.chat.Component message,boolean overlay){}
 @Override public void closeContainer(){doCloseContainer();}
 @Override public boolean teleportTo(net.minecraft.server.level.ServerLevel level,double x,double y,double z,java.util.Set<net.minecraft.world.entity.Relative> relatives,float yaw,float pitch,boolean reset){snapTo(x,y,z,yaw,pitch);return true;}
}
''')

for p in (R/'test-packs/deep-test-dimension').rglob('*'):
 if p.is_file(): out(Path('test-packs/deep-test-dimension')/p.relative_to(R/'test-packs/deep-test-dimension'),p.read_text(encoding='utf-8'))
tests=re.findall(r'@br\.com\.prisonrankup\.compat\.DeepTest\(template="empty",timeoutTicks=(\d+),batch="progression_seven"\)\s+public static void (\w+)',(R/'src/main/java/br/com/prisonrankup/world/ProgressionSevenGameTests.java').read_text(encoding='utf-8'))
registrations=[]
for ticks,name in tests:
 key=name.lower()
 registrations.append('r.register("'+key+'",()->br.com.prisonrankup.world.ProgressionSevenGameTests::'+name+');')
 out(Path('test-packs/deep-test-dimension/data/prisonrankup/test_instance/'+key+'.json'),json.dumps({'type':'minecraft:function','function':'prisonrankup:'+key,'environment':'minecraft:default','structure':'prisonrankup:empty','max_ticks':int(ticks)}))
out(Path('build/generated/java/br/com/prisonrankup/loader/ForgeTests.java'),'package br.com.prisonrankup.loader; public final class ForgeTests {public static void register(net.minecraftforge.eventbus.api.bus.BusGroup bus){net.minecraftforge.registries.DeferredRegister<java.util.function.Consumer<net.minecraft.gametest.framework.GameTestHelper>> r=net.minecraftforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.TEST_FUNCTION,"prisonrankup");'+''.join(registrations)+'r.register(bus);}}')
