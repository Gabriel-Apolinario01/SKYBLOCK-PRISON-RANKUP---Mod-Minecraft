package br.com.prisonrankup.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class DeepGameTestRegistry {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS=DeferredRegister.create(Registries.TEST_FUNCTION,"prisonrankup");
    private static final Map<String,DeepTest> TESTS=new TreeMap<>();
    private static final List<Class<?>> CLASSES=List.of(
        br.com.prisonrankup.world.ProgressionSevenGameTests.class,
        br.com.prisonrankup.world.PlotBoundaryGameTests.class,
        br.com.prisonrankup.game.ServicesSixGameTests.class,
        br.com.prisonrankup.world.SchematicSmokeGameTests.class,
        br.com.prisonrankup.boss.BossGameTests.class,
        br.com.prisonrankup.boss.LegacyArenaGameTests.class,
        br.com.prisonrankup.equipment.SwordGameTests.class,
        br.com.prisonrankup.farm.CropEconomyGameTests.class,
        br.com.prisonrankup.farm.FarmGameTests.class,
        br.com.prisonrankup.game.PrestigeGameTests.class,
        br.com.prisonrankup.world.AllMinesGameTests.class,
        br.com.prisonrankup.world.DeepGameTests.class,
        br.com.prisonrankup.world.FantasyGameTests.class,
        br.com.prisonrankup.world.HubUpgradeGameTests.class,
        br.com.prisonrankup.world.MigrationGameTests.class,
        br.com.prisonrankup.world.PolishGameTests.class,
        br.com.prisonrankup.world.WorldGameTests.class);
    static {
        for(var type:CLASSES)for(Method method:type.getDeclaredMethods()) {
            var metadata=method.getAnnotation(DeepTest.class);
            if(metadata==null)continue;
            String name=(type.getSimpleName()+"_"+method.getName()).toLowerCase(Locale.ROOT);
            TESTS.put(name,metadata);
            FUNCTIONS.register(name,()->helper->{
                try { method.invoke(null,helper); }
                catch(InvocationTargetException ex) {
                    if(ex.getCause() instanceof RuntimeException failure)throw failure;
                    if(ex.getCause() instanceof Error error)throw error;
                    throw new IllegalStateException("GameTest failed: "+name,ex.getCause());
                } catch(ReflectiveOperationException ex) { throw new IllegalStateException("Cannot run GameTest "+name,ex); }
            });
        }
    }
    public static void register(IEventBus bus){FUNCTIONS.register(bus);bus.addListener(DeepGameTestRegistry::tests);}
    private static void tests(RegisterGameTestsEvent event){
        var environments=new HashMap<String,net.minecraft.core.Holder<TestEnvironmentDefinition<?>>>();
        for(var entry:TESTS.entrySet()){
            String filter=System.getProperty("prisonrankup.testFilter", "");
            if(!filter.isEmpty()&&!entry.getKey().contains(filter))continue;
            var spec=entry.getValue();var id=Ids.of("prisonrankup",entry.getKey());
            var environment=environments.computeIfAbsent(spec.batch(),batch->event.registerEnvironment(Ids.of("prisonrankup",batch)));
            var data=new TestData<>(environment,Ids.of("prisonrankup",spec.template()),spec.timeoutTicks(),0,true);
            event.registerTest(id,new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION,id),data));
        }
    }
}
