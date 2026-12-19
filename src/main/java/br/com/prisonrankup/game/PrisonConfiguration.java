package br.com.prisonrankup.game;

import br.com.prisonrankup.core.Balance;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public final class PrisonConfiguration {
    public static void load(MinecraftServer server) {
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig/prisonrankup-balance.json");
        try {
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) Files.writeString(file, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(new Balance.Config()), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            Balance.Config config = PrisonData.JSON.fromJson(Files.readString(file,StandardCharsets.UTF_8),Balance.Config.class);
            if(!com.google.gson.JsonParser.parseString(Files.readString(file,StandardCharsets.UTF_8)).getAsJsonObject().has("economyRevision")){
                long[] oldRanks=new long[25],oldMines=new long[26];oldRanks[0]=700;oldMines[0]=5;
                for(int i=1;i<25;i++)oldRanks[i]=oldRanks[i-1]*165/100;
                for(int i=1;i<26;i++)oldMines[i]=oldMines[i-1]*140/100;
                boolean legacyRanks=java.util.Arrays.equals(config.rankCosts,oldRanks);oldRanks[0]=300;legacyRanks|=java.util.Arrays.equals(config.rankCosts,oldRanks);
                var defaults=new Balance.Config();
                if(legacyRanks)config.rankCosts=defaults.rankCosts;
                if(java.util.Arrays.equals(config.mineValues,oldMines))config.mineValues=defaults.mineValues;
                Path backup=file.resolveSibling("prisonrankup-balance.before-economy2.json");if(!Files.exists(backup))Files.copy(file,backup);
                config.economyRevision=2;Files.writeString(file,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(config),StandardCharsets.UTF_8);
                System.out.println("Sky Prison economy: old defaults migrated; custom tables preserved. Backup: "+backup);
            }
            if(config.rankCosts.length==25&&config.mineValues.length==26){
                Path backup=file.resolveSibling("prisonrankup-balance.before-ranks06.json");if(!Files.exists(backup))Files.copy(file,backup);
                config.rankCosts=java.util.Arrays.copyOf(config.rankCosts,17);config.mineValues=java.util.Arrays.copyOf(config.mineValues,18);config.economyRevision=6;
                Files.writeString(file,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(config),StandardCharsets.UTF_8);
            }
            if(config.economyRevision<8){
                Path backup=file.resolveSibling("prisonrankup-balance.before-08.json");if(!Files.exists(backup))Files.copy(file,backup);
                long[] oldRanks=new long[17],oldMines=new long[18];oldRanks[0]=5000;oldRanks[1]=30000;oldRanks[2]=75000;
                for(int i=3;i<17;i++)oldRanks[i]=i==3?150000:oldRanks[i-1]*165/100;
                oldMines[0]=10;oldMines[1]=50;oldMines[2]=80;for(int i=3;i<18;i++)oldMines[i]=oldMines[i-1]*140/100;
                var defaults=new Balance.Config();
                if(java.util.Arrays.equals(config.rankCosts,oldRanks))config.rankCosts=defaults.rankCosts;
                if(java.util.Arrays.equals(config.mineValues,oldMines))config.mineValues=defaults.mineValues;
                config.economyRevision=8;Files.writeString(file,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(config),StandardCharsets.UTF_8);
            }
            if(config.economyRevision<9){
                Path backup=file.resolveSibling("prisonrankup-balance.before-091.json");if(!Files.exists(backup))Files.copy(file,backup);
                config.economyRevision=9;Files.writeString(file,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(config),StandardCharsets.UTF_8);
            }
            Balance.install(config);
            Path crates=file.resolveSibling("prisonrankup-crates.json");
            if(!Files.exists(crates)) Files.writeString(crates,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(new br.com.prisonrankup.collection.CrateConfig()),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
            var crateConfig=PrisonData.JSON.fromJson(Files.readString(crates,StandardCharsets.UTF_8),br.com.prisonrankup.collection.CrateConfig.class);
            if(java.util.Arrays.stream(crateConfig.ranks).anyMatch(r->r>17)){
                Path backup=crates.resolveSibling("prisonrankup-crates.before-ranks06.json");if(!Files.exists(backup))Files.copy(crates,backup);
                for(int i=0;i<crateConfig.ranks.length;i++)crateConfig.ranks[i]=Math.min(17,crateConfig.ranks[i]);
                Files.writeString(crates,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(crateConfig),StandardCharsets.UTF_8);
            }
            br.com.prisonrankup.collection.CollectionRules.install(crateConfig);
            Path bossCrate=file.resolveSibling("prisonrankup-boss-crate.json");
            if(!Files.exists(bossCrate))Files.writeString(bossCrate,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(new br.com.prisonrankup.collection.BossCrateRules.Config()),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
            br.com.prisonrankup.collection.BossCrateRules.install(PrisonData.JSON.fromJson(Files.readString(bossCrate,StandardCharsets.UTF_8),br.com.prisonrankup.collection.BossCrateRules.Config.class));
            Path deep=file.resolveSibling("deep-prison-crates.json");
            if(!Files.exists(deep))Files.writeString(deep,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(new br.com.prisonrankup.collection.DeepCrates.Config()),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
            String content=Files.readString(deep,StandardCharsets.UTF_8);var deepConfig=PrisonData.JSON.fromJson(content,br.com.prisonrankup.collection.DeepCrates.Config.class);
            var object=com.google.gson.JsonParser.parseString(content).getAsJsonObject();int revision=object.has("revision")?object.get("revision").getAsInt():1;
            if(br.com.prisonrankup.collection.DeepCrates.migrate(deepConfig,revision)){
                Path backup=deep.resolveSibling("deep-prison-crates.before-092.json");if(!Files.exists(backup))Files.copy(deep,backup);
                Files.writeString(deep,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(deepConfig),StandardCharsets.UTF_8);
            }
            br.com.prisonrankup.collection.DeepCrates.install(deepConfig);
        } catch (Exception e) {
            throw new IllegalStateException("Sky Prison: invalid configuration at " + file + ": " + e.getMessage(), e);
        }
    }
}
