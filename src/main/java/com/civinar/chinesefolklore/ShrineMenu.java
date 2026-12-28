package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Shrine.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class ShrineMenu extends AbstractContainerMenu {
    static final int COST = 4, TIME = 100;
    static final int BEGIN = 4, CANCEL = 5, STUDY = 6;
    static final int LIT = 0, BALANCE = 1, CHOICE = 2, LEFT = 3, KNOWN = 4, RESULT = 5, STOCK = 6;
    static final int INTERRUPTED = 1, BLESSED = 2, NO_CLUE = 3, SEARCHING = 4, DIRECTION = 5;
    final SimpleContainerData data = new SimpleContainerData(STOCK + 3);
    private final Player viewer;
    private final Level world;
    private final BlockPos tablet;
    private final BlockState original;
    private final BlockPos stand;
    private IncenseEntity reserved;
    private long due, nextCheck;
    private int searches;

    ShrineMenu(int id, Inventory inv) { this(id, inv, null); }
    ShrineMenu(int id, Inventory inv, BlockPos pos) {
        super(MENU.get(), id);
        viewer = inv.player;
        world = viewer.level();
        tablet = pos;
        original = pos == null ? null : world.getBlockState(pos);
        stand = pos == null ? null : pos.below().relative(original.getValue(FACE));
        addDataSlots(data);
        if (pos != null) inspect();
    }
    static Item food(int choice) {
        return switch (choice) {
            case 1 -> Economy.MANTOU.get();
            case 2 -> Economy.RICE_BOWL.get();
            case 3 -> Economy.DUMPLING.get();
            default -> Items.AIR;
        };
    }
    @Override public boolean stillValid(Player p) {
        return p == viewer && (tablet == null || world == p.level() && p.isAlive() && !p.isSpectator()
                && tablet.closerToCenterThan(p.position(), 8) && world.hasChunkAt(tablet) && world.hasChunkAt(stand)
                && original.is(TABLET.get()) && world.getBlockState(tablet) == original
                && world.mayInteract(p, tablet) && world.mayInteract(p, stand));
    }
    @Override public ItemStack quickMoveStack(Player p, int index) { return ItemStack.EMPTY; }
    boolean ready() {
        int choice = data.get(CHOICE);
        return data.get(LIT) > 0 && data.get(BALANCE) >= COST && (choice == 0 || data.get(STOCK + choice - 1) > 0);
    }
    private IncenseEntity inspect() {
        if (!stillValid(viewer)) return null;
        var burner = world.getBlockEntity(stand) instanceof IncenseEntity entity ? entity : null;
        data.set(LIT, burner == null ? 0 : burner.available((ServerLevel)world, true));
        data.set(BALANCE, CoinPouch.balance(viewer));
        data.set(KNOWN, HouseWard.known(viewer) ? 1 : 0);
        for (int i = 1; i <= 3; i++) data.set(STOCK + i - 1, viewer.getInventory().countItem(food(i)));
        return ready() ? burner : null;
    }
    @Override public boolean clickMenuButton(Player p, int button) {
        if (tablet == null || !stillValid(p)) return false;
        if (due != 0) {
            if (button != CANCEL) return false;
            finish(INTERRUPTED);
            return true;
        }
        if (button == STUDY && !HouseWard.known(p)) {
            Handbook.knowledge(p).putBoolean("houseWard", true);
            data.set(KNOWN, 1);
            return true;
        }
        if (button >= 0 && button <= 3) {
            data.set(CHOICE, button);
            data.set(RESULT, 0);
            inspect();
            return true;
        }
        if (button != BEGIN || (reserved = inspect()) == null) return false;
        due = world.getGameTime() + TIME;
        data.set(RESULT, 0);
        data.set(LEFT, TIME);
        return true;
    }
    @Override public void removed(Player p) { finish(0); super.removed(p); }
    private void finish(int result) {
        due = 0;
        reserved = null;
        data.set(LEFT, 0);
        data.set(RESULT, result);
    }
    @Override public void broadcastChanges() {
        if (tablet != null) advance(world.getGameTime());
        super.broadcastChanges();
    }
    void advance(long now) {
        if (due != 0) data.set(LEFT, (int)Math.max(0, due - now));
        if (now < nextCheck && (due == 0 || now < due)) return;
        nextCheck = now + 10;
        var current = inspect();
        if (due == 0) return;
        if (current != reserved) { finish(INTERRUPTED); return; }
        if (now < due) return;
        int choice = data.get(CHOICE);
        var level = (ServerLevel)world;
        if (!current.spend(level, 1, true, () -> pay(choice))) { finish(INTERRUPTED); return; }
        finish(BLESSED);
        Prayer.bless(viewer);
        level.sendParticles(ParticleTypes.WAX_ON, stand.getX()+.5, stand.getY()+1.3, stand.getZ()+.5, 22, .3, .3, .3, .04);
        if (choice != 0) {
            data.set(RESULT, NO_CLUE);
            if (winsClue(level.random.nextInt(100))) {
                int ticket = ++searches;
                data.set(RESULT, SEARCHING);
                ShrineClue.award(level, viewer, tablet, direction -> {
                    if (searches == ticket && data.get(RESULT) == SEARCHING)
                        data.set(RESULT, direction < 0 ? NO_CLUE : DIRECTION + direction);
                });
            }
        }
        inspect();
    }
    static boolean winsClue(int roll) { return roll < 30; }
    private boolean pay(int choice) {
        if (choice == 0) return CoinPouch.pay(viewer, COST);
        var inv = viewer.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (!inv.getItem(i).is(food(choice))) continue;
            if (!CoinPouch.pay(viewer, COST)) return false;
            inv.removeItem(i, 1);
            if (food(choice) == Economy.RICE_BOWL.get()) inv.placeItemBackInInventory(new ItemStack(Items.BOWL));
            return true;
        }
        return false;
    }
}
