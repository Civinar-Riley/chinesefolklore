package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Economy.*;
import static com.civinar.chinesefolklore.Fuzhou.COIN;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.*;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import top.theillusivec4.curios.api.CuriosApi;

@EventBusSubscriber(modid = ID)
public final class CoinPouch extends Item {
    private static final String KEY = ID + ".pouch";
    CoinPouch() { super(new Properties().stacksTo(1)); }

    static ItemStack equipped(Player player) {
        var belt = CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.getStacksHandler("belt")).orElse(null);
        if (belt != null) for (int i = 0; i < belt.getSlots(); i++) {
            ItemStack stack = belt.getStacks().getStackInSlot(i);
            if (stack.is(POUCH.get()) && belt.getActiveStates().get(i)) return stack;
        }
        return ItemStack.EMPTY;
    }
    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(label("balance", data(stack).getInt("Balance")));
        lines.add(label("hint"));
    }
    static SimpleContainer read(Player p, ItemStack stack) {
        var slots = new SimpleContainer(9);
        ContainerHelper.loadAllItems(data(stack), slots.getItems(), p.registryAccess());
        slots.addListener(changed -> {
            var tag = new CompoundTag();
            tag.putInt("Version", 1);
            tag.putInt("Balance", slots.countItem(COIN.get()));
            ContainerHelper.saveAllItems(tag, slots.getItems(), p.registryAccess());
            CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(KEY, tag));
            p.getInventory().setChanged();
        });
        return slots;
    }
    // Use the live slots while the pouch is open, so a pickup cannot be undone by a later click.
    private static SimpleContainer wornContents(Player p) {
        ItemStack stack = equipped(p);
        if (stack.isEmpty()) return null;
        if (p.containerMenu instanceof PouchMenu menu && menu.pouch == stack) return (SimpleContainer)menu.contents;
        return read(p, stack);
    }
    static int balance(Player p) {
        var worn = wornContents(p);
        return p.getInventory().countItem(COIN.get()) + (worn == null ? 0 : worn.countItem(COIN.get()));
    }
    static boolean pay(Player p, int amount) {
        if (p.level().isClientSide || amount < 0 || p.isSpectator()) return false;
        if (amount == 0) return true;
        var worn = wornContents(p);
        int stored = worn == null ? 0 : worn.countItem(COIN.get());
        if (stored + p.getInventory().countItem(COIN.get()) < amount) return false;
        if (stored > 0) amount -= worn.removeItemType(COIN.get(), Math.min(amount, stored)).getCount();
        for (int i = 0; amount > 0 && i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(COIN.get())) amount -= p.getInventory().removeItem(i, amount).getCount();
        }
        return true;
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pickup(ItemEntityPickupEvent.Pre event) {
        var drop = event.getItemEntity();
        var player = event.getPlayer();
        var stack = drop.getItem();
        if (!stack.is(COIN.get()) || player.isSpectator() || !player.isAlive() || event.canPickup().isFalse()) return;
        if (!event.canPickup().isTrue() && (drop.hasPickUpDelay() ||
                drop.getTarget() != null && !drop.getTarget().equals(player.getUUID()))) return;
        var slots = wornContents(player);
        if (slots == null) return;
        int moved = stack.getCount() - slots.addItem(stack).getCount();
        if (moved <= 0) return;
        player.take(drop, moved);
        player.awardStat(Stats.ITEM_PICKED_UP.get(COIN.get()), moved);
        player.onItemPickup(drop);
        stack.shrink(moved);
        if (stack.isEmpty()) {
            drop.discard();
            event.setCanPickup(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }
    static void open(ServerPlayer p, int index) {
        if (!p.isAlive() || p.isSpectator() || p.containerMenu != p.inventoryMenu || !p.containerMenu.getCarried().isEmpty()) return;
        ItemStack stack = index < 0 ? equipped(p) : p.getInventory().getItem(index);
        if (!stack.is(POUCH.get())) return;
        p.openMenu(new SimpleMenuProvider((id, inv, user) -> new PouchMenu(id, inv, stack, index), stack.getHoverName()));
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (p instanceof ServerPlayer sp) open(sp, hand == InteractionHand.MAIN_HAND ? p.getInventory().selected : Inventory.SLOT_OFFHAND);
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
    }
    @Override public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack cursor, Slot slot, ClickAction action, Player p, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !cursor.isEmpty() || p.containerMenu != p.inventoryMenu
                || slot.container != p.getInventory() || !slot.mayPickup(p)) return false;
        int index = slot.getContainerSlot();
        // Finish processing the inventory click before opening a different menu.
        if (p instanceof ServerPlayer sp) sp.server.tell(new TickTask(sp.server.getTickCount(), () -> {
            if (sp.getInventory().getItem(index) == stack) open(sp, index);
        }));
        return true;
    }
    record Open() implements CustomPacketPayload {
        static final Type<Open> TYPE = new Type<>(id("open_pouch"));
        @Override public Type<Open> type() { return TYPE; }
        static void register(PayloadRegistrar registrar) {
            registrar.playToServer(TYPE, StreamCodec.unit(new Open()), (request, context) -> {
                if (context.player() instanceof ServerPlayer p) open(p, -1);
            });
        }
    }
}
