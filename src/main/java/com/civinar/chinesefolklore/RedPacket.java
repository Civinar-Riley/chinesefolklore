package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.COIN;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/** Money moves only after a server-owned preview, with a complete inventory plan. */
final class RedPacket {
    static final String DATA=ID+".red_packet";
    static final int PREVIEW=0,SEAL=1,CLAIM=2,BACK=3;
    static final DeferredItem<Item> EMPTY=ITEMS.register("red_packet",()->new Envelope(false));
    static final DeferredItem<Item> FILLED=ITEMS.register("sealed_red_packet",()->new Envelope(true));
    static final Supplier<MenuType<Menu>> MENU=Fuzhou.MENUS.register("red_packet",()->IMenuTypeExtension.create(Menu::new));

    static Component label(String key,Object... args) {return Component.translatable("red_packet."+ID+"."+key,args);}
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event)->{
            var registrar=event.registrar("1");
            registrar.playToServer(Action.TYPE,Action.CODEC,(request,ctx)->ctx.enqueueWork(()->{
                if(ctx.player() instanceof ServerPlayer p && p.containerMenu instanceof Menu menu
                        && menu.containerId==request.menuId && menu.session.equals(request.session)) {
                    String error=menu.act(p,request.action,request.amount,request.greeting);
                    if(menu.finished) {
                        p.displayClientMessage(label(menu.openedSealed?"received":"sealed",menu.amount),true);
                        p.closeContainer();
                    } else {
                        menu.error=error;
                        PacketDistributor.sendToPlayer(p,new Update(menu.containerId,menu.session,menu.mode,menu.amount,menu.greeting,
                                CoinPouch.balance(p),stored(p),error));
                    }
                }
            }));
            registrar.playToClient(Update.TYPE,Update.CODEC,(update,ctx)->ctx.enqueueWork(()->{
                if(ctx.player().containerMenu instanceof Menu menu && menu.containerId==update.menuId && menu.session.equals(update.session)) {
                    menu.mode=update.mode;menu.amount=update.amount;menu.greeting=update.greeting;
                    menu.balance=update.balance;menu.stored=update.stored;menu.error=update.error;menu.revision++;
                }
            }));
        });
    }
    static boolean validGreeting(String text) {
        return text!=null && text.codePointCount(0,text.length())<=20 && text.codePoints().noneMatch(c->
                Character.isISOControl(c) || Character.getType(c)==Character.FORMAT || c=='§' || c>=0xd800 && c<=0xdfff);
    }
    record Info(UUID id,UUID senderId,String senderName,int amount,String greeting,boolean nian) {
        Component sender() {return nian?label("nian"):Component.literal(senderName);}
    }
    static Info read(ItemStack stack) {
        if(!stack.is(FILLED.get()) || stack.getCount()!=1)return null;
        var n=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(DATA);
        int amount=n.getInt("Amount");boolean nian=n.getBoolean("Nian");String greeting=n.getString("Greeting"),name=n.getString("SenderName");
        if(n.getInt("Version")!=1 || !n.hasUUID("Id") || amount<1 || amount>64 || !validGreeting(greeting)
                || nian && (amount<2 || amount>8) || !nian && (!n.hasUUID("Sender") || name.isBlank() || name.length()>64
                || name.codePoints().anyMatch(c->Character.isISOControl(c) || Character.getType(c)==Character.FORMAT || c=='§')))return null;
        return new Info(n.getUUID("Id"),nian?null:n.getUUID("Sender"),name,amount,greeting,nian);
    }
    private static ItemStack create(UUID sender,String name,int amount,String greeting,boolean nian) {
        var item=new ItemStack(FILLED.get());var n=new CompoundTag();
        n.putInt("Version",1);n.putUUID("Id",UUID.randomUUID());n.putInt("Amount",amount);n.putString("Greeting",greeting);
        n.putBoolean("Nian",nian);if(sender!=null)n.putUUID("Sender",sender);n.putString("SenderName",name);
        CustomData.update(DataComponents.CUSTOM_DATA,item,root->root.put(DATA,n));return item;
    }
    /** Reward construction for the later Nian event; it grants no event or command by itself. */
    static ItemStack nianReward(int amount) {
        if(amount<2 || amount>8)throw new IllegalArgumentException("Nian envelopes contain 2–8 coins");
        return create(null,"",amount,"",true);
    }
    private static boolean active(Player p) {return p.isAlive() && !p.isSpectator() && !p.level().isClientSide;}
    static int stored(Player p) {
        var bag=CoinPouch.equipped(p);return bag.isEmpty()?0:CoinPouch.read(p,bag).countItem(COIN.get());
    }
    static void open(ServerPlayer p,int index) {
        if(!active(p) || p.containerMenu!=p.inventoryMenu || !p.inventoryMenu.getCarried().isEmpty() || !sourceIndex(index))return;
        var source=p.getInventory().getItem(index);if(!source.is(EMPTY.get()) && !source.is(FILLED.get()))return;
        UUID session=UUID.randomUUID();String error=source.is(FILLED.get())?claimProblem(p,read(source)):"";
        p.openMenu(new SimpleMenuProvider((id,inv,who)->new Menu(id,inv,index,source,session,error),label(source.is(FILLED.get())?"receive_title":"title")),
                buf->{buf.writeVarInt(index);ItemStack.STREAM_CODEC.encode(buf,source);buf.writeUUID(session);buf.writeVarInt(CoinPouch.balance(p));buf.writeVarInt(stored(p));buf.writeUtf(error,32);});
    }
    private static boolean sourceIndex(int index) {return index>=0 && index<36 || index==Inventory.SLOT_OFFHAND;}
    private static String claimProblem(Player p,Info info) {
        if(info==null)return "invalid";
        if(!info.nian && p.getUUID().equals(info.senderId))return "own";
        return Redemptions.get(p).claimed.contains(info.id)?"claimed":"";
    }
    private static final class Envelope extends Item {
        private final boolean sealed;
        Envelope(boolean sealed) {super(sealed?new Properties().stacksTo(1):new Properties());this.sealed=sealed;}
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {
            if(p instanceof ServerPlayer sp)open(sp,hand==InteractionHand.MAIN_HAND?p.getInventory().selected:Inventory.SLOT_OFFHAND);
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),w.isClientSide);
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
            if(!sealed) {lines.add(label("empty_hint"));return;}
            var info=read(stack);if(info==null) {lines.add(label("invalid"));return;}
            lines.add(label("sender",info.sender()));lines.add(label("amount",info.amount));
            if(!info.greeting.isBlank())lines.add(Component.literal(info.greeting));
            lines.add(label("sealed_hint"));
        }
        @Override public boolean overrideOtherStackedOnMe(ItemStack stack,ItemStack cursor,Slot slot,ClickAction action,Player p,SlotAccess access) {
            if(action!=ClickAction.SECONDARY || !cursor.isEmpty() || p.containerMenu!=p.inventoryMenu
                    || slot.container!=p.getInventory() || !slot.mayPickup(p))return false;
            int index=slot.getContainerSlot();if(!sourceIndex(index))return false;
            if(p instanceof ServerPlayer sp)sp.server.tell(new TickTask(sp.server.getTickCount(),()->{
                if(sp.getInventory().getItem(index)==stack)open(sp,index);
            }));
            return true;
        }
    }
    static final class Menu extends AbstractContainerMenu {
        final Player viewer;final int index;final ItemStack original,snapshot;final UUID session;final boolean openedSealed;final Info info;
        int mode,amount,balance,stored,revision;String greeting="",error="";boolean finished;
        private boolean quoted;private int quotedBalance,quotedStored;
        Menu(int id,Inventory inv,RegistryFriendlyByteBuf buf) {
            this(id,inv,buf.readVarInt(),ItemStack.STREAM_CODEC.decode(buf),buf.readUUID(),"");
            balance=buf.readVarInt();stored=buf.readVarInt();error=buf.readUtf(32);
        }
        Menu(int id,Inventory inv,int index,ItemStack source,UUID session,String initialError) {
            super(MENU.get(),id);viewer=inv.player;this.index=index;original=source;snapshot=source.copy();this.session=session;
            openedSealed=source.is(FILLED.get());info=read(source);mode=openedSealed?2:0;error=initialError;
            balance=inv.player.level().isClientSide?0:CoinPouch.balance(viewer);stored=inv.player.level().isClientSide?0:stored(viewer);
            if(info!=null) {amount=info.amount;greeting=info.greeting;}
        }
        @Override public boolean stillValid(Player p) {
            return p==viewer && !finished && (p.level().isClientSide || active(p) && p.containerMenu==this && sourceIndex(index)
                    && p.getInventory().getItem(index)==original && ItemStack.matches(original,snapshot));
        }
        @Override public ItemStack quickMoveStack(Player p,int index) {return ItemStack.EMPTY;}
        String preview(Player p,int value,String text) {
            quoted=false;mode=0;
            if(!stillValid(p) || openedSealed || !original.is(EMPTY.get()))return "changed";
            if(value<1 || value>64 || !validGreeting(text))return "input";
            amount=value;greeting=text;var plan=new Plan(p);
            if(!plan.pay(value))return "funds";
            plan.inventory.get(index).shrink(1);
            if(!plan.give(create(p.getUUID(),p.getGameProfile().getName(),value,text,false)))return "full";
            quotedBalance=CoinPouch.balance(p);quotedStored=stored(p);balance=quotedBalance;stored=quotedStored;quoted=true;mode=1;return "";
        }
        String seal(Player p) {
            if(!stillValid(p) || openedSealed || !quoted || mode!=1)return "changed";
            if(CoinPouch.balance(p)!=quotedBalance || stored(p)!=quotedStored) {quoted=false;mode=0;return "balance_changed";}
            var plan=new Plan(p);
            if(!plan.pay(amount)) {quoted=false;mode=0;return "funds";}
            plan.inventory.get(index).shrink(1);
            if(!plan.give(create(p.getUUID(),p.getGameProfile().getName(),amount,greeting,false))) {quoted=false;mode=0;return "full";}
            plan.apply();finished=true;return "";
        }
        String claim(Player p) {
            if(!stillValid(p) || !openedSealed)return "changed";
            String problem=claimProblem(p,read(original));if(!problem.isEmpty())return problem;
            var plan=new Plan(p);plan.inventory.get(index).shrink(1);if(!plan.receive(info.amount))return "full";
            if(!Redemptions.get(p).mark(info.id))return "claimed";
            plan.apply();finished=true;return "";
        }
        String act(Player p,int action,int value,String text) {
            return switch(action) {
                case PREVIEW->preview(p,value,text);
                case SEAL->value==amount && Objects.equals(text,greeting)?seal(p):"changed";
                case CLAIM->claim(p);
                case BACK->{if(!stillValid(p) || openedSealed)yield "changed";quoted=false;mode=0;yield "";}
                default->"input";
            };
        }
    }
    /** A shared overworld ledger also rejects a stale copy after reconnect or dimension travel. */
    static final class Redemptions extends SavedData {
        final Set<UUID> claimed=new HashSet<>();
        static Redemptions get(Player p) {return p.level().getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Redemptions::new,Redemptions::load),ID+"_red_packets");}
        static Redemptions load(CompoundTag root,HolderLookup.Provider registries) {
            var data=new Redemptions();var list=root.getList("Claimed",Tag.TAG_COMPOUND);
            for(int i=0;i<list.size();i++)if(list.getCompound(i).hasUUID("Id"))data.claimed.add(list.getCompound(i).getUUID("Id"));
            return data;
        }
        boolean mark(UUID id) {if(!claimed.add(id))return false;setDirty();return true;}
        @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider registries) {
            root.putInt("Version",1);var list=new ListTag();
            for(UUID id:claimed) {var n=new CompoundTag();n.putUUID("Id",id);list.add(n);}root.put("Claimed",list);return root;
        }
    }
    record Action(int menuId,UUID session,int action,int amount,String greeting) implements CustomPacketPayload {
        static final Type<Action> TYPE=new Type<>(id("red_packet_action"));
        static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=StreamCodec.of((buf,p)->{
            buf.writeVarInt(p.menuId);buf.writeUUID(p.session);buf.writeVarInt(p.action);buf.writeVarInt(p.amount);buf.writeUtf(p.greeting,80);
        },buf->new Action(buf.readVarInt(),buf.readUUID(),buf.readVarInt(),buf.readVarInt(),buf.readUtf(80)));
        @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    }
    record Update(int menuId,UUID session,int mode,int amount,String greeting,int balance,int stored,String error) implements CustomPacketPayload {
        static final Type<Update> TYPE=new Type<>(id("red_packet_preview"));
        static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((buf,p)->{
            buf.writeVarInt(p.menuId);buf.writeUUID(p.session);buf.writeVarInt(p.mode);buf.writeVarInt(p.amount);buf.writeUtf(p.greeting,80);
            buf.writeVarInt(p.balance);buf.writeVarInt(p.stored);buf.writeUtf(p.error,32);
        },buf->new Update(buf.readVarInt(),buf.readUUID(),buf.readVarInt(),buf.readVarInt(),buf.readUtf(80),buf.readVarInt(),buf.readVarInt(),buf.readUtf(32)));
        @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    }
    /** Copies all player slots and the worn pouch before changing real items. */
    private static final class Plan {
        final Player player;final List<ItemStack> inventory=new ArrayList<>(),pouch=new ArrayList<>();
        final SimpleContainer contents;
        Plan(Player p) {
            player=p;for(int i=0;i<p.getInventory().getContainerSize();i++)inventory.add(p.getInventory().getItem(i).copy());
            var worn=CoinPouch.equipped(p);contents=worn.isEmpty()?null:CoinPouch.read(p,worn);
            if(contents!=null)for(int i=0;i<contents.getContainerSize();i++)pouch.add(contents.getItem(i).copy());
        }
        private static int remove(List<ItemStack> slots,int amount) {
            for(var s:slots)if(s.is(COIN.get())) {int n=Math.min(amount,s.getCount());s.shrink(n);amount-=n;if(amount==0)break;}
            return amount;
        }
        boolean pay(int amount) {return remove(inventory,remove(pouch,amount))==0;}
        private static ItemStack insert(List<ItemStack> slots,int limit,ItemStack input) {
            var rest=input.copy();if(rest.isEmpty())return rest;
            for(int i=0;i<limit;i++) {var s=slots.get(i);if(!s.isEmpty() && ItemStack.isSameItemSameComponents(s,rest)) {
                int n=Math.min(rest.getCount(),Math.max(0,s.getMaxStackSize()-s.getCount()));s.grow(n);rest.shrink(n);if(rest.isEmpty())return rest;
            }}
            for(int i=0;i<limit;i++)if(slots.get(i).isEmpty()) {
                int n=Math.min(rest.getCount(),rest.getMaxStackSize());slots.set(i,rest.copyWithCount(n));rest.shrink(n);if(rest.isEmpty())return rest;
            }
            return rest;
        }
        boolean give(ItemStack item) {return insert(inventory,36,item).isEmpty();}
        boolean receive(int amount) {return insert(inventory,36,insert(pouch,pouch.size(),new ItemStack(COIN.get(),amount))).isEmpty();}
        void apply() {
            for(int i=0;i<inventory.size();i++)player.getInventory().setItem(i,inventory.get(i));
            if(contents!=null)for(int i=0;i<pouch.size();i++)contents.setItem(i,pouch.get(i));
            player.getInventory().setChanged();
        }
    }
}
