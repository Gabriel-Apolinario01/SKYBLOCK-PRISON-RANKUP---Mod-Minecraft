package br.com.prisonrankup.game;

import java.util.Objects;

/** A confirmation authorizes one operation on one equipment identity, never another reset. */
public record PrestigeConfirmation(String operation,String identity,long expiresAt) {
    public PrestigeConfirmation {
        Objects.requireNonNull(operation);Objects.requireNonNull(identity);
        if(!java.util.Set.of("rank","pickaxe","sword","hoe","rebirth","deleteplot").contains(operation)||expiresAt<0)
            throw new IllegalArgumentException("Invalid confirmation.");
        if(!operation.equals("rank")&&identity.isEmpty())throw new IllegalArgumentException("Equipment missing.");
    }
    public boolean matches(String operation,String identity,long tick){
        return this.operation.equals(operation)&&this.identity.equals(identity)&&tick>=0&&tick<=expiresAt;
    }
}
