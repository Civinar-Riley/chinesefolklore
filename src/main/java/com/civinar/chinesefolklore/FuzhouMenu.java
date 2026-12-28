package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Fuzhou.*;
import java.util.BitSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

/** The four real slots belong to this viewer. The result is a preview, never stored or dropped. */
public final class FuzhouMenu extends AbstractContainerMenu {
    final SimpleContainer inputs = new SimpleContainer(4);
    private final SimpleContainer preview = new SimpleContainer(1);
    private final ContainerLevelAccess access;
    private final Player owner;
    private final DataSlot learned = DataSlot.standalone(), selected = DataSlot.standalone();
    private final DataSlot failures = DataSlot.standalone(), assisted = DataSlot.standalone();
    private final DataSlot pattern = DataSlot.standalone(), maximum = DataSlot.standalone();
    private final DataSlot locked=DataSlot.standalone();
    boolean locked() { return locked.get()!=0; }
    private boolean settling;

    FuzhouMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }
    FuzhouMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(MENU.get(), id);
        this.access = access;
        owner = inv.player;
        addDataSlot(learned); addDataSlot(selected); addDataSlot(failures); addDataSlot(assisted);
        addDataSlot(pattern); addDataSlot(maximum); addDataSlot(locked);
        selected.set(1);
        if (!owner.level().isClientSide) learned.set(Handbook.knowledge(owner).getInt("patterns"));
        for (int i = 0; i < 4; i++) {
            int n = i;
            addSlot(new Slot(inputs, i, 14, 27 + 24*i) {
                @Override public boolean mayPlace(ItemStack s) {
                    return switch (n) {
                        case 0 -> s.is(PAPER.get());
                        case 1 -> s.is(INK.get());
                        case 2 -> owner.level().getRecipeManager().getAllRecipesFor(RECIPE.get()).stream()
                                .anyMatch(r -> r.value().catalyst().test(s));
                        default -> s.is(BRUSH.get());
                    };
                }
            });
        }
        addSlot(new Slot(preview, 0, 199, 98) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public boolean mayPickup(Player p) { return false; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row * 9 + 9, 50 + col * 18, 138 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 50 + col * 18, 196));
        inputs.addListener(c -> refresh());
    }
    @Override public boolean stillValid(Player player) { return player == owner && stillValid(access, player, TABLE.get()); }
    int pattern() { return pattern.get(); }
    int limit() { return maximum.get(); }
    boolean mastered(int n) { return (learned.get() & (1 << n)) != 0; }
    boolean mayAssist() { return failures.get() >= 3; }
    int mistakes() { return failures.get(); }
    int tolerance() { return assisted.get() == 1 ? 5 : 3; }
    int selected() { return selected.get(); }
    int amount() { return selected() == 0 ? limit() : selected(); }
    private FuzhouRecipe recipe() {
        return owner.level().getRecipeManager().getRecipeFor(RECIPE.get(), new FuzhouRecipe.Input(inputs), owner.level())
                .map(h -> h.value()).orElse(null);
    }
    private void refresh() {
        if (settling || owner.level().isClientSide) return;
        var recipe = recipe();
        var extra = inputs.getItem(2);
        var pen = inputs.getItem(3);
        int next = (recipe == null ? extra.is(Items.GUNPOWDER) : recipe.result().is(BLAST.get())) ? 1 : 0;
        if (recipe==null ? extra.is(Items.GLOWSTONE_DUST) : recipe.result().is(Revelation.CHARM.get())) next=2;
        if (recipe==null ? extra.is(ChineseFolklore.PLANKS.get().asItem()) : recipe.result().is(HouseWard.PAPER.get())) next=3;
        if (recipe==null ? extra.is(Items.FEATHER) : recipe.result().is(Swiftness.CHARM.get())) next=4;
        locked.set(switch (next) {
            case 4 -> Swiftness.known(owner) ? 0 : 1;
            case 2 -> Revelation.known(owner) ? 0 : 1;
            case 3 -> HouseWard.known(owner) ? 0 : 1;
            default -> 0;
        });
        if (next != pattern()) {
            pattern.set(next);
            selected.set(1);
            failures.set(0);
            assisted.set(0);
        }
        int count = 0;
        if (recipe != null && !locked()) {
            int supply = extra.getCount() * (extra.is(DOG_BLOOD.get()) ? portions(extra) : 1);
            count = Math.min(Math.min(inputs.getItem(0).getCount(), inputs.getItem(1).getCount()),
                    Math.min(supply, pen.getMaxDamage() - pen.getDamageValue()));
            count = Math.min(count, recipe.result().getMaxStackSize() / recipe.result().getCount());
        }
        maximum.set(count);
        preview.setItem(0, count > 0 && amount() <= count && mastered(next)
                ? recipe.result().copyWithCount(recipe.result().getCount() * amount()) : ItemStack.EMPTY);
    }
    void submit(BitSet ink) {
        refresh();
        if (owner.level().isClientSide || limit() == 0 || ink.isEmpty()) return;
        if (!Trace.passes(pattern(), ink, tolerance())) {
            failures.set(Math.min(99, failures.get() + 1));
            owner.displayClientMessage(msg("retry"), true);
        } else {
            learned.set(learned.get() | (1 << pattern()));
            Handbook.knowledge(owner).putInt("patterns", learned.get());
            selected.set(1);
            failures.set(0);
            assisted.set(0);
            owner.level().playSound(null, owner.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .45f, 1.3f);
            refresh();
        }
        broadcastChanges();
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player) || player.isSpectator()) return false;
        refresh();
        if (button == 9 && mayAssist()) assisted.set(1 - assisted.get());
        else if ((button == 0 || button == 1 || button == 4 || button == 8) && mastered(pattern()) && limit() >= button) selected.set(button);
        else return false;
        refresh();
        return true;
    }
    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return slot.container != preview; }
    @Override public void clicked(int index, int button, ClickType mode, Player player) {
        if (index != 4) { super.clicked(index, button, mode, player); return; }
        if (player.level().isClientSide || player.isSpectator() || !stillValid(player)) return;
        var before = preview.getItem(0).copy();
        refresh(); // Recheck after a datapack reload or a competing input change.
        if (before.isEmpty() || !ItemStack.matches(before, preview.getItem(0))) return;
        int n = amount();
        if (mode == ClickType.QUICK_MOVE) {
            var inv = owner.getInventory();
            int room = 0;
            for (ItemStack stack : inv.items) {
                if (stack.isEmpty()) room += before.getMaxStackSize();
                else if (ItemStack.isSameItemSameComponents(stack, before)) room += stack.getMaxStackSize() - stack.getCount();
            }
            if (room < before.getCount()) return;
            inv.placeItemBackInInventory(before);
        } else if (mode == ClickType.PICKUP) {
            var cursor = getCarried();
            if (cursor.isEmpty()) setCarried(before);
            else if (ItemStack.isSameItemSameComponents(cursor, before) && cursor.getCount() + before.getCount() <= cursor.getMaxStackSize())
                cursor.grow(before.getCount());
            else return;
        } else return;
        settling = true;
        try {
            inputs.removeItem(0, n);
            inputs.removeItem(1, n);
            var pen = inputs.getItem(3);
            if (pen.getDamageValue() + n >= pen.getMaxDamage()) inputs.removeItem(3, 1);
            else pen.setDamageValue(pen.getDamageValue() + n);
            var extra = inputs.getItem(2);
            if (extra.is(DOG_BLOOD.get())) drain(extra, n);
            else inputs.removeItem(2, n);
        } finally { settling = false; refresh(); }
        owner.level().playSound(null, owner.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, .8f, 1);
    }
    private void drain(ItemStack bottles, int used) {
        int size = portions(bottles), empty = used / size, part = used % size;
        inputs.removeItem(2, empty + (part == 0 ? 0 : 1));
        if (part != 0) {
            var rest = new ItemStack(DOG_BLOOD.get());
            rest.set(PORTIONS.get(), size - part);
            rest.set(DataComponents.MAX_STACK_SIZE, 1);
            if (!inputs.getItem(2).isEmpty()) owner.getInventory().placeItemBackInInventory(inputs.removeItemNoUpdate(2));
            inputs.setItem(2, rest);
        }
        if (empty > 0) owner.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE, empty));
    }
    @Override public ItemStack quickMoveStack(Player player, int i) {
        if (i == 4) return ItemStack.EMPTY;
        Slot source = getSlot(i);
        var stack = source.getItem();
        var old = stack.copy();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (i < 4) {
            if (!moveItemStackTo(stack, 5, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 4, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return old;
    }
    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) clearContainer(player, inputs);
    }
}
