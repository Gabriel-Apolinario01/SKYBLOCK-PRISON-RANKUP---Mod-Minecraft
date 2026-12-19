package br.com.prisonrankup.game;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PrestigeConfirmationTest {
    @Test void rebirthHoeAndDeletionConfirmationsOpenAndStayIsolated(){
        for(String operation:java.util.List.of("rebirth","hoe","deleteplot")){
            var c=new PrestigeConfirmation(operation,"0",600);assertTrue(c.matches(operation,"0",20));assertFalse(c.matches("rank","",20));assertFalse(c.matches(operation,"1",20));assertFalse(c.matches(operation,"0",601));
        }
    }
    @Test void equipmentConfirmationCannotAuthorizeAccountReset(){var c=new PrestigeConfirmation("pickaxe","tool-1",600);assertTrue(c.matches("pickaxe","tool-1",100));assertFalse(c.matches("rank","",100));assertFalse(c.matches("sword","tool-1",100));}
    @Test void anotherSwordOrRecoveredPickaxeNeedsItsOwnConfirmation(){var c=new PrestigeConfirmation("sword","sword-1",900);assertFalse(c.matches("sword","sword-2",500));assertTrue(c.matches("sword","sword-1",500));}
    @Test void expiredConfirmationAndInvalidTimeFail(){var c=new PrestigeConfirmation("rank","",600);assertTrue(c.matches("rank","",600));assertFalse(c.matches("rank","",601));assertFalse(c.matches("rank","",-1));}
    @Test void equipmentIdentityCannotBeOmitted(){assertThrows(IllegalArgumentException.class,()->new PrestigeConfirmation("pickaxe","",600));assertThrows(IllegalArgumentException.class,()->new PrestigeConfirmation("unknown","tool",600));}
}
