package br.com.prisonrankup.game;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MenuNavigationTest {
    private final UUID player=UUID.randomUUID();

    @AfterEach void cleanup(){MenuNavigation.clear(player);}

    @Test void enchantmentDetailsReturnToTheTabThatOpenedThemEvenAfterPurchasing(){
        MenuNavigation.opened(player,"pickaxe");
        MenuNavigation.opened(player,"pickaxe_skills");
        MenuNavigation.opened(player,"enchant_explosive");
        MenuNavigation.opened(player,"enchant_explosive");
        assertEquals("pickaxe_skills",MenuNavigation.back(player,"enchant_explosive"));
        MenuNavigation.opened(player,"enchants");
        MenuNavigation.opened(player,"enchant_explosive");
        assertEquals("enchants",MenuNavigation.back(player,"enchant_explosive"));
    }

    @Test void eachToolTabReturnsToItsOwnTool(){
        for(String page:new String[]{"enchants","pickaxe_skills","pickaxe_prestige","pickaxe_recover"})
            assertEquals("pickaxe",MenuNavigation.back(player,page));
        for(String page:new String[]{"sword_enchants","sword_skills","sword_prestige"})
            assertEquals("sword",MenuNavigation.back(player,page));
        for(String page:new String[]{"hoe_enchants","hoe_prestige"})
            assertEquals("hoe",MenuNavigation.back(player,page));
    }

    @Test void openingAToolAfterAnNpcDoesNotReturnToThatNpc(){
        MenuNavigation.npc(player,"farms");
        MenuNavigation.opened(player,"farms");
        MenuNavigation.opened(player,"hoe");
        MenuNavigation.opened(player,"hoe_enchants");
        assertEquals("hoe",MenuNavigation.back(player,"hoe_enchants"));
        assertEquals("home",MenuNavigation.back(player,"hoe"));
    }

    @Test void equipmentHelpReturnsToTheToolTab(){
        MenuNavigation.opened(player,"sword_enchants");
        MenuNavigation.opened(player,"help");
        assertEquals("sword_enchants",MenuNavigation.back(player,"help"));
    }

    @Test void directlyOpenedEnchantmentUsesTheEnchantmentsTab(){
        MenuNavigation.opened(player,"enchant_fortune");
        assertEquals("enchants",MenuNavigation.back(player,"enchant_fortune"));
    }

    @Test void npcServicesKeepTheirExistingBackRoutes(){
        MenuNavigation.npc(player,"shop");
        MenuNavigation.opened(player,"shop");
        MenuNavigation.opened(player,"shop_blocks");
        assertEquals("shop",MenuNavigation.back(player,"shop_blocks"));
        assertEquals("shop",MenuNavigation.back(player,"shop"));
        MenuNavigation.npc(player,"farms");
        MenuNavigation.opened(player,"crop_wheat");
        assertEquals("farms",MenuNavigation.back(player,"crop_wheat"));
    }

    @Test void logoutClearsTheRememberedToolTab(){
        MenuNavigation.opened(player,"pickaxe_skills");
        MenuNavigation.opened(player,"enchant_explosive");
        MenuNavigation.clear(player);
        assertEquals("enchants",MenuNavigation.back(player,"enchant_explosive"));
        assertEquals("home",MenuNavigation.back(player,"help"));
    }

    @Test void toolContextIsSeparateForEachPlayer(){
        UUID second=UUID.randomUUID();
        try{
            MenuNavigation.opened(player,"pickaxe_skills");
            MenuNavigation.opened(player,"enchant_explosive");
            MenuNavigation.opened(second,"enchants");
            MenuNavigation.opened(second,"enchant_explosive");
            assertEquals("pickaxe_skills",MenuNavigation.back(player,"enchant_explosive"));
            assertEquals("enchants",MenuNavigation.back(second,"enchant_explosive"));
        }finally{MenuNavigation.clear(second);}
    }
}
