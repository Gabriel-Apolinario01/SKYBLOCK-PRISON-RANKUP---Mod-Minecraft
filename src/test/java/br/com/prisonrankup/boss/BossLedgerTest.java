package br.com.prisonrankup.boss;

import java.util.UUID;

/** Dependency-free tests; deliberately exercise duplicate/invalid transitions and overflow. */
public final class BossLedgerTest {
    @org.junit.jupiter.api.Test public void completeCatalogHasReachableRewardsAndOneWayDeath(){
        var p=new br.com.prisonrankup.core.PlayerProfile();p.rank=17;p.highestRank=17;p.prestige=3;
        org.junit.jupiter.api.Assertions.assertEquals(11,BossCatalog.ALL.size());
        for(var kind:BossCatalog.ALL){
            org.junit.jupiter.api.Assertions.assertTrue(BossCatalog.unlocked(p,kind));
            var ledger=new BossLedger();var owner=UUID.randomUUID();var id=UUID.randomUUID();var e=ledger.create(id,owner,0,kind.id());
            org.junit.jupiter.api.Assertions.assertEquals(kind.health(),e.health);
            org.junit.jupiter.api.Assertions.assertEquals(kind.money(),e.reward.money());
            org.junit.jupiter.api.Assertions.assertTrue(ledger.beginDefeat(id,owner));
            org.junit.jupiter.api.Assertions.assertFalse(ledger.claim(id,owner));
            org.junit.jupiter.api.Assertions.assertNull(ledger.create(UUID.randomUUID(),owner,0,kind.id()));
            org.junit.jupiter.api.Assertions.assertTrue(ledger.finishDefeat(id));
            org.junit.jupiter.api.Assertions.assertTrue(ledger.claim(id,owner));
            org.junit.jupiter.api.Assertions.assertFalse(ledger.finishDefeat(id));
        }
        p.prestige=0;org.junit.jupiter.api.Assertions.assertFalse(BossCatalog.unlocked(p,BossCatalog.get("void_king")));
    }
    @org.junit.jupiter.api.Test public void ledgerTransactionsAndLootDistribution() { main(new String[0]); }
    public static void main(String[] args) {
        int checks = 0;
        BossLedger ledger = new BossLedger();
        UUID owner = UUID.fromString("b11f1ec0-1111-4444-8888-111111111111");
        UUID other = UUID.fromString("b11f1ec0-2222-4444-8888-111111111111");
        UUID id = UUID.fromString("b11f1ec0-3333-4444-8888-111111111111");
        BossLedger.Encounter e = ledger.create(id, owner, 0);
        require(e != null && e.state == BossLedger.State.ACTIVE, "creates active encounter"); checks++;
        require(ledger.create(UUID.randomUUID(), owner, 0) == null, "active slot blocks second ticket"); checks++;
        require(!ledger.claim(id, owner), "cannot claim active boss"); checks++;
        require(!ledger.defeat(id, other), "different player cannot defeat"); checks++;
        require(ledger.defeat(id, owner), "owner defeat creates pending loot"); checks++;
        require(!ledger.defeat(id, owner), "second kill cannot create duplicate loot"); checks++;
        require(ledger.create(UUID.randomUUID(), owner, 0) == null, "loot occupies slot"); checks++;
        require(!ledger.claim(id, other), "different owner cannot claim"); checks++;
        require(ledger.claim(id, owner), "owner claims pending loot"); checks++;
        require(!ledger.claim(id, owner), "duplicate claim refused"); checks++;
        require(ledger.pending(owner) == null, "claimed slot becomes available"); checks++;
        require(ledger.create(id, owner, 0) == null, "old UUID cannot be reused"); checks++;
        require(ledger.create(UUID.randomUUID(), owner, 0) != null, "new ticket can create new UUID"); checks++;
        require(e.reward.equals(BossLedger.roll(id)), "loot roll is deterministic for UUID"); checks++;
        require(e.reward.fits(0, 0, 0), "reward fits empty balances"); checks++;
        require(!e.reward.fits(BossLedger.MAX_BALANCE, 0, 0), "money overflow refused"); checks++;
        require(!e.reward.fits(0, BossLedger.MAX_BALANCE, 0), "token overflow refused"); checks++;
        require(!e.reward.fits(0, 0, Long.MAX_VALUE), "corrupt gem balance refused"); checks++;
        require(!e.reward.fits(-1, 0, 0), "negative balance refused"); checks++;
        require(e.reward.fits(BossLedger.MAX_BALANCE - e.reward.money(),
                BossLedger.MAX_BALANCE - e.reward.tokens(), BossLedger.MAX_BALANCE - e.reward.gems()),
                "exact cap accepted without overflow"); checks++;
        int rare = 0;
        for (int i = 0; i < 10000; i++) {
            BossLedger.Reward reward = BossLedger.roll(new UUID(1000L + i, i * 131L));
            require(reward.money() == 750 && reward.tokens() == 40 && reward.gems() == 1,
                    "guaranteed rewards do not vary");
            require(reward.iron() == 0 || reward.iron() >= 2 && reward.iron() <= 5, "iron quantity bounds");
            if (reward.iron() > 0) rare++;
        }
        require(rare > 2200 && rare < 2800, "independent 25% drop is statistically plausible"); checks++;
        System.out.println("BossLedgerTest: " + checks + " checks + 20,000 reward assertions passed; iron drops=" + rare + "/10000");
    }
    private static void require(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
