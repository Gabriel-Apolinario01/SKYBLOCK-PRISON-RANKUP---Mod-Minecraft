package br.com.prisonrankup.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecentMiningGainsTest {
    @Test void aggregatesFortuneQuantitiesAndExpiresWithoutChatFlood() {
        var gains=new RecentMiningGains();
        for(int i=0;i<100;i++)gains.add("minecraft:oak_log",3,1000+i*10);
        assertEquals(300,gains.visible(2000).getFirst().amount());
        gains.add("minecraft:oak_log",4,2600);
        assertEquals(4,gains.visible(2600).getFirst().amount());
        assertTrue(gains.visible(5100).isEmpty());
    }
    @Test void mixedBlocksStaySeparateAndRowsAreBounded() {
        var gains=new RecentMiningGains();
        gains.add("oak",1,0);gains.add("birch",2,1);gains.add("spruce",3,2);gains.add("oak",4,3);
        assertEquals(5,gains.visible(4).getLast().amount());
        gains.add("iron",10,4);
        assertEquals(3,gains.visible(5).size());
        assertTrue(gains.visible(5).stream().noneMatch(e->e.item().equals("birch")));
        gains.clear();assertTrue(gains.visible(5).isEmpty());
    }
}
