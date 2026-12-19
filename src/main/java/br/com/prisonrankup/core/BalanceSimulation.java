package br.com.prisonrankup.core;

import java.util.Locale;

/** Reproducible design estimate, not a benchmark or a Minecraft playtest. */
public final class BalanceSimulation {
    private BalanceSimulation() {}
    public static void main(String[] args) {
        int blocksPerMinute = args.length > 0 ? Integer.parseInt(args[0]) : 40;
        if (blocksPerMinute < 1 || blocksPerMinute > 100_000) throw new IllegalArgumentException("Blocos/min deve estar entre 1 e 100.000.");
        System.out.println("# Estimativa de regras, NAO playtest: " + blocksPerMinute + " blocos/min; mochila 50; venda 5s; sem enchants/pets; Prestige 0.");
        System.out.println("# Paleta ponderada 65/25/10 com os precos reais dos recursos. Tempo abaixo cobre SOMENTE Money; objetivos e upgrades adicionam tempo.");
        System.out.println("rank,valor_base,custo_proximo_rank,money_min,tokens_min,minutos_money,objetivos_nao_monetarios");
        double effectiveBlocks = 60.0 / (60.0 / blocksPerMinute + 5.0 / Balance.CAPACITIES[0]);
        double totalMinutes = 0;
        for (int rank = 0; rank<br.com.prisonrankup.core.Ranks.COUNT; rank++) {
            long value = Balance.mineValue(rank);
            long cost = Balance.rankCost(rank, 0);
            double moneyMinute = effectiveBlocks * value;
            double minutes = cost / moneyMinute;
            totalMinutes += minutes;
            var profile=new PlayerProfile();profile.rank=rank;profile.highestRank=rank;
            System.out.printf(Locale.ROOT, "%s,%d,%d,%.2f,%.2f,%.2f,%s%n", Balance.rankName(rank), value, cost, moneyMinute, effectiveBlocks, minutes,rank==br.com.prisonrankup.core.Ranks.LAST?"Prestige":String.join(" | ",RankRequirements.missing(profile,rank+1)));
        }
        System.out.printf(Locale.ROOT, "# Piso monetario acumulado: %.2f min. Objetivos nao monetarios tambem limitam os ranks ate R.%n", totalMinutes);
        System.out.printf(Locale.ROOT, "# Primeira habilidade Explosive: Rank B + 250 Tokens; pelo menos %.2f min de mineracao.%n", 250 / effectiveBlocks);
        System.out.printf(Locale.ROOT, "# Gem basica: 1 a cada 500 blocos; intervalo esperado deterministico %.2f min.%n", 500 / effectiveBlocks);
        System.out.printf(Locale.ROOT,"# Primeira Common Key: %.2f min (100 blocos); demais sem enchant: %.2f min (1000 blocos).%n",100/effectiveBlocks,1000/effectiveBlocks);
        System.out.println("\n# Physical spawners: owner online, including outside their Plot/Island. Buy Pack = 64.");
        System.out.println("mob,rank,buy_one,auto_sell_unlock,drops_per_second,payback_minutes");
        for(var type:br.com.prisonrankup.spawner.SpawnerCatalog.ALL) {
            double rate=type.milliRate()/1000.0;
            System.out.printf(Locale.ROOT,"%s,%s,%d,%d,%.3f,%.2f%n",type.id(),Balance.rankName(type.rank()),type.cost(),type.autoSellCost(),rate,type.cost()/(rate*type.dropPrice()*60));
        }
        System.out.println("# Merged output = single rate * count^0.8; maximum 9,999 units. No offline time simulation.");
        System.out.println("# This report does not measure combat, real mining speed or full progression time.");
    }
}
