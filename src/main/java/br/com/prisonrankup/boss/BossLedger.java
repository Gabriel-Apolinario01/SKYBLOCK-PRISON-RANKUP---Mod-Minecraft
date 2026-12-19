package br.com.prisonrankup.boss;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Server-thread ledger. State advances in one direction and is serialized by BossSavedData. */
public final class BossLedger {
    public static final long MAX_BALANCE = 9_000_000_000_000_000_000L;
    public enum State { ACTIVE, DYING, LOOT, CLAIMED }
    public record Reward(long money, long tokens, long gems, int iron) {
        public Reward {
            if (money < 0 || tokens < 0 || gems < 0 || money > MAX_BALANCE
                    || tokens > MAX_BALANCE || gems > MAX_BALANCE || iron < 0 || iron > 64) {
                throw new IllegalArgumentException("Invalid boss reward");
            }
        }
        public boolean fits(long moneyBalance, long tokenBalance, long gemBalance) {
            return canCredit(moneyBalance, money) && canCredit(tokenBalance, tokens)
                    && canCredit(gemBalance, gems);
        }
    }
    public static final class Encounter {
        public final UUID id;
        public final UUID owner;
        public final int plot;
        public final Reward reward;
        public State state;
        public String kind="goblin_king";
        public float health=100,maxHealth=100;
        public int trialTier,attackCycles;
        public int deathTicks,attackTicks;
        public int arenaRevision=8;
        public long lastHitTick=-20;
        public Encounter(UUID id, UUID owner, int plot, Reward reward, State state) {
            if (id == null || owner == null || plot < 0 || reward == null || state == null)
                throw new IllegalArgumentException("Invalid boss encounter");
            this.id = id;
            this.owner = owner;
            this.plot = plot;
            this.reward = reward;
            this.state = state;
        }
    }
    final Map<UUID, Encounter> encounters = new LinkedHashMap<>();
    // Bit 0 = sword delivered, bit 1 = ticket delivered. Inventory-full delivery is retried.
    final Map<UUID, Integer> starter = new LinkedHashMap<>();

    public Encounter pending(UUID owner) {
        return encounters.values().stream().filter(e -> e.owner.equals(owner) && e.state != State.CLAIMED)
                .findFirst().orElse(null);
    }
    public Encounter create(UUID id, UUID owner, int plot) {
        return create(id,owner,plot,"goblin_king");
    }
    public Encounter create(UUID id,UUID owner,int plot,String kind) {
        return create(id,owner,plot,kind,0,null);
    }
    public Encounter create(UUID id,UUID owner,int plot,String kind,int trial,br.com.prisonrankup.equipment.SwordData sword) {
        var type=BossCatalog.get(kind);float maxHealth=BossTrials.health(type,trial,sword);
        if (pending(owner) != null || encounters.containsKey(id)
                || encounters.values().stream().anyMatch(e -> e.plot == plot && e.state != State.CLAIMED)) return null;
        var base=roll(id,type);var reward=new Reward(base.money()*(trial+1),base.tokens()*(trial+1),base.gems()*(trial+1),base.iron());
        Encounter encounter = new Encounter(id, owner, plot, reward, State.ACTIVE);
        encounter.kind=kind;encounter.health=maxHealth;encounter.maxHealth=maxHealth;encounter.trialTier=trial;
        encounters.put(id, encounter);
        return encounter;
    }
    public boolean defeat(UUID id, UUID attacker) {
        Encounter encounter = encounters.get(id);
        if (encounter == null || encounter.state != State.ACTIVE || !encounter.owner.equals(attacker)) return false;
        encounter.state = State.LOOT;
        return true;
    }
    public boolean beginDefeat(UUID id,UUID attacker){var e=encounters.get(id);if(e==null||e.state!=State.ACTIVE||!e.owner.equals(attacker))return false;e.health=0;e.state=State.DYING;e.deathTicks=0;return true;}
    public boolean finishDefeat(UUID id){var e=encounters.get(id);if(e==null||e.state!=State.DYING)return false;e.state=State.LOOT;return true;}
    public boolean claim(UUID id, UUID claimant) {
        Encounter encounter = encounters.get(id);
        if (encounter == null || encounter.state != State.LOOT || !encounter.owner.equals(claimant)) return false;
        encounter.state = State.CLAIMED;
        return true;
    }
    public static Reward roll(UUID id) {
        return roll(id,BossCatalog.get("goblin_king"));
    }
    public static Reward roll(UUID id,BossCatalog.Kind kind) {
        Random random = new Random(id.getMostSignificantBits() ^ Long.rotateLeft(id.getLeastSignificantBits(), 23));
        return new Reward(kind.money(),kind.tokens(),kind.gems(),random.nextInt(4)==0?2+random.nextInt(4):0);
    }
    private static boolean canCredit(long balance, long amount) {
        return balance >= 0 && balance <= MAX_BALANCE && amount <= MAX_BALANCE - balance;
    }
}
