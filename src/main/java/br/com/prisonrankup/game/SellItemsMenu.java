package br.com.prisonrankup.game;

import br.com.prisonrankup.compat.ItemStacks;
import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;

/** Real chest slots with persistent escrow. Currency is credited only by the confirmation slot. */
public final class SellItemsMenu extends ChestMenu {
    private static final int INPUTS=45, CONFIRM=49, CANCEL=53;
    private final ServerPlayer owner;
    private boolean settled;
    public static long unitPrice(ItemStack stack) {
        if(stack.isEmpty())return 0;
        if(br.com.prisonrankup.spawner.SpawnerStorageMenu.earnedDrop(stack))return br.com.prisonrankup.spawner.SpawnerStorage.price(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if(br.com.prisonrankup.compat.ItemData.has(stack))return 0;
        return InventorySales.PRICES.getOrDefault(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),0L);
    }
    public SellItemsMenu(int id,Inventory inventory,ServerPlayer owner) {
        super(MenuType.GENERIC_9x6,id,inventory,new SimpleContainer(54),6);this.owner=owner;
        for(int i=0;i<54;i++) {
            int at=i;var previous=slots.get(i);
            var slot=new Slot(getContainer(),i,previous.x,previous.y) {
                @Override public boolean mayPlace(ItemStack stack){return at<INPUTS&&unitPrice(stack)>0;}
                @Override public boolean mayPickup(Player player){return at<INPUTS;}
            };
            slot.index=i;slots.set(i,slot);
        }
        refresh();
    }
    public static void open(ServerPlayer player) {
        if(player.containerMenu instanceof SellItemsMenu)return;
        recover(player);
        player.openMenu(new SimpleMenuProvider((id,inventory,p)->new SellItemsMenu(id,inventory,player),Component.literal("Sell Items - add items, then confirm")));
    }
    /** A disconnected or crashed session returns its full item components through the normal pending queue. */
    public static void recover(ServerPlayer player) {
        if(player.containerMenu instanceof SellItemsMenu)return;
        var data=PrisonData.get(player.level());var p=data.profile(player);
        if(p.saleEscrow.isEmpty())return;
        p.pendingStacks.addAll(p.saleEscrow);p.saleEscrow.clear();data.setDirty();
    }
    @Override public boolean stillValid(Player player){return player==owner&&player.isAlive()&&!settled;}
    @Override public void clicked(int slot,int button,ContainerInput input,Player player) {
        if(player!=owner||settled)return;
        if(slot>=INPUTS&&slot<54) {
            if(input==ContainerInput.PICKUP&&button==0){if(slot==CONFIRM)confirm();else if(slot==CANCEL)owner.closeContainer();}
            broadcastChanges();return;
        }
        if(input==ContainerInput.THROW||input==ContainerInput.CLONE||slot==-999&&input==ContainerInput.PICKUP)return;
        super.clicked(slot,button,input,player);snapshot();refresh();broadcastChanges();
    }
    @Override public ItemStack quickMoveStack(Player player,int index) {
        if(index<0||index>=slots.size()||index>=INPUTS&&index<54)return ItemStack.EMPTY;
        var slot=slots.get(index);var stack=slot.getItem();if(stack.isEmpty())return ItemStack.EMPTY;
        if(index>=54&&unitPrice(stack)<=0)return ItemStack.EMPTY;
        var original=stack.copy();
        if(!moveItemStackTo(stack,index<INPUTS?54:0,index<INPUTS?slots.size():INPUTS,index<INPUTS))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();
        snapshot();return original;
    }
    private void snapshot() {
        var values=new ArrayList<String>();for(int i=0;i<INPUTS;i++)if(!getContainer().getItem(i).isEmpty())values.add(ItemStacks.save(getContainer().getItem(i)));
        var data=PrisonData.get(owner.level());data.profile(owner).saleEscrow=values;data.setDirty();
    }
    private long total() {
        long total=0;
        for(int i=0;i<INPUTS;i++){var stack=getContainer().getItem(i);if(stack.isEmpty())continue;long price=unitPrice(stack);if(price<=0)throw new IllegalArgumentException("An item is not eligible for sale. Cancel to recover it.");total=Balance.add(total,Balance.multiply(price,stack.getCount(),"Item subtotal"),"Sale total");}
        long earned=0;
        for(int i=0;i<INPUTS;i++){var stack=getContainer().getItem(i);if(br.com.prisonrankup.spawner.SpawnerStorageMenu.earnedDrop(stack))earned=Balance.add(earned,Balance.multiply(unitPrice(stack),stack.getCount(),"Spawner subtotal"),"Spawner subtotal");}
        var p=PrisonData.get(owner.level()).profile(owner);
        return Balance.add(total-earned,Balance.earningsValue(p,earned),"Sale with spawner bonuses");
    }
    private void confirm() {
        try {
            long value=total();if(value==0)return;
            var data=PrisonData.get(owner.level());var p=data.profile(owner);
            Economy.reward(p,value,0,0); // Validates balance limits before consuming escrow.
            for(int i=0;i<INPUTS;i++)getContainer().setItem(i,ItemStack.EMPTY);
            p.saleEscrow.clear();settled=true;data.setDirty();owner.closeContainer();GameActions.tell(owner,"Items sold for $"+value+".");
        }catch(IllegalArgumentException failure){GameActions.tell(owner,failure.getMessage());}
    }
    private void refresh() {
        for(int i=INPUTS;i<54;i++)getContainer().setItem(i,control(item("gray_stained_glass_pane"),"Place sale items in the five rows above",List.of()));
        var lines=new ArrayList<Component>();long value=0;
        for(int i=0;i<INPUTS;i++) {var stack=getContainer().getItem(i);if(stack.isEmpty())continue;long price=unitPrice(stack),subtotal=price*stack.getCount();value+=subtotal;lines.add(Component.literal(stack.getHoverName().getString()+" x"+stack.getCount()+" | $"+price+" each | $"+subtotal));}
        value=total();lines.add(Component.literal("Earned spawner drops include your Money bonuses; purchased items use base prices."));
        getContainer().setItem(CONFIRM,control(item("lime_dye"),"Confirm Sale - $"+value,lines));
        getContainer().setItem(CANCEL,control(item("red_dye"),"Cancel - Return All Items",List.of(Component.literal("Closing this menu also returns every unsold item."))));
    }
    private static Item item(String id){return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of("minecraft",id));}
    private static ItemStack control(Item item,String name,List<Component> lore){var stack=new ItemStack(item);stack.set(DataComponents.CUSTOM_NAME,Component.literal(name));stack.set(DataComponents.LORE,new ItemLore(lore));return stack;}
    @Override public void removed(Player player) {
        if(!settled) {
            snapshot();var data=PrisonData.get(owner.level());var p=data.profile(owner);
            p.pendingStacks.addAll(p.saleEscrow);p.saleEscrow.clear();
            for(int i=0;i<INPUTS;i++)getContainer().setItem(i,ItemStack.EMPTY);
            settled=true;data.setDirty();
        }
        if(!getCarried().isEmpty()){var data=PrisonData.get(owner.level());MenuStar.queue(data.profile(owner),getCarried());setCarried(ItemStack.EMPTY);data.setDirty();}
        super.removed(player);if(owner.isAlive())MenuStar.deliver(owner);
    }
}
