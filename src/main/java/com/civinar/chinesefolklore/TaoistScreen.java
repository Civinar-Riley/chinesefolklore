package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Taoist.label;
import static com.civinar.chinesefolklore.TaoistMenu.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;

final class TaoistScreen extends AbstractContainerScreen<TaoistMenu> {
    static final int JADE=0xff184941, GOLD=0xffefca81, INK=0xff392923, RED=0xff983d26,
            PAPER=0xfffaebc8, LINE=0xffceab70, MUTE=0xff886e55, SAND=0xffeed7a6;
    private record Hit(int x,int y,int w,int h,Runnable act) {
        boolean over(int a,int b) { return a>=x && b>=y && a<x+w && b<y+h; }
    }
    private final List<Hit> hits=new ArrayList<>();
    private int page, jobPage, row, qty=1, mx, my, messagePage=-1;
    TaoistScreen(TaoistMenu m, Inventory inv, Component title) {
        super(m,inv,title);
        imageWidth=296; imageHeight=224;
    }
    @Override protected void renderBg(GuiGraphics g,float dt,int x,int y) {
        g.fill(leftPos,topPos,leftPos+296,topPos+224,JADE);
        g.renderOutline(leftPos+3,topPos+3,290,218,GOLD);
        g.fill(leftPos+7,topPos+29,leftPos+289,topPos+217,PAPER);
    }
    private void text(GuiGraphics g,Component str,int x,int y,int w,int color) {
        float scale=Math.min(1f,w/(float)Math.max(1,font.width(str)));
        g.pose().pushPose(); g.pose().translate(x,y,0); g.pose().scale(scale,scale,1);
        g.drawString(font,str,0,0,color,false); g.pose().popPose();
    }
    private void button(GuiGraphics g,int x,int y,int w,Component str,int color,Runnable action) {
        Hit hit=new Hit(x,y,w,18,action);
        if (action!=null) hits.add(hit);
        g.fill(x,y,x+w,y+18,action==null ? MUTE : hit.over(mx,my) ? 0xffb65c2f : color);
        int span=Math.min(w-6,font.width(str));
        text(g,str,x+(w-span)/2,y+5,w-6,PAPER);
    }
    private void send(int key) {
        messagePage=page;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,key);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) {
        mx=x-leftPos; my=y-topPos; hits.clear();
        var d=menu.data;
        boolean elder=d.get(ELDER)>0;
        text(g,title,16,11,78,GOLD);
        text(g,label(elder ? "temple" : "shop"),104,11,82,PAPER);
        g.renderItem(Fuzhou.COIN.get().getDefaultInstance(),199,7);
        text(g,label("cash",d.get(CASH)),217,11,64,GOLD);
        if (elder) {
            for (int i=0;i<5;i++) {
                int tab=i;
                button(g,15+54*i,36,51,label("page"+i),page==i ? RED : JADE,() -> {
                    page=tab; jobPage=0;
                    messagePage=-1;
                    if (tab==3) { row=Trade.REVEAL.ordinal(); qty=1; }
                });
            }
            if(page==4) graveRelics(g);
            else if (page==3) shop(g);
            else if (page==2) rite(g);
            else jobs(g);
        } else shop(g);
        g.fill(15,195,281,196,LINE);
        int result=page==messagePage ? d.get(MESSAGE) : 0;
        String tip=page==3 ? "scrolls" : elder ? "guide" : "refill";
        if (page==3 && row==Trade.THUNDER.ordinal() && d.get(JOB+1)!=Commission.DONE) tip="locked";
        boolean paged = elder && page==0;
        text(g,label(result==0 ? tip : result==1 ? "ok" : "failed"),16,202,paged?197:263,result==2 ? RED : JADE);
        if (paged) button(g,218,196,63,label(jobPage==0 ? "moreJobs" : "firstJobs"),JADE,() -> {
            jobPage=1-jobPage;
            messagePage=-1;
        });
    }
    private void shop(GuiGraphics g) {
        var d=menu.data;
        boolean scrolls=page==3;
        int first=scrolls ? Trade.REVEAL.ordinal() : 0;
        int end=scrolls ? Trade.ALL.length : Trade.REVEAL.ordinal();
        for (int i=first;i<end;i++) {
            int which=i, y=scrolls ? 61+(i-first)*22 : 34+i*20;
            var item=Trade.ALL[i];
            var hit=new Hit(14,y,150,19,() -> { row=which; qty=1; messagePage=-1; });
            hits.add(hit);
            g.fill(14,y,164,y+19,row==i ? JADE : hit.over(mx,my) ? 0xfffff4db : SAND);
            g.renderItem(item.output.get().getDefaultInstance(),17,y+1);
            text(g,label("bundle",item.output.get().getDescription(),item.count),37,y+5,80,row==i ? PAPER : INK);
            g.renderItem((i==0 ? Items.EMERALD : Fuzhou.COIN.get()).getDefaultInstance(),119,y+1);
            text(g,Component.literal("×"+d.get(PRICE+i)),136,y+5,27,row==i ? GOLD : RED);
        }
        Trade t=Trade.ALL[row];
        int remaining=d.get(STOCK+row), price=d.get(PRICE+row);
        boolean gem=row==0, official=!gem && d.get(DISCOUNT)==1;
        int total=Trade.total(price,qty,official);
        int funds=d.get(gem ? GEMS : CASH);
        boolean locked=t==Trade.THUNDER && d.get(JOB+1)!=Commission.DONE;
        g.fill(170,scrolls ? 61 : 36,171,190,LINE);
        text(g,label("left",remaining),180,scrolls ? 64 : 40,102,JADE);
        if (!scrolls) text(g,label(gem ? "gems" : "funds",funds),180,58,102,INK);
        text(g,label("units",qty),180,79,102,INK);
        button(g,180,93,28,Component.literal("−"),JADE,qty>1 ? () -> qty-- : null);
        button(g,212,93,28,Component.literal("+"),JADE,qty<remaining ? () -> qty++ : null);
        int max=Trade.affordable(price,remaining,funds,official);
        button(g,244,93,37,Fuzhou.msg("max"),JADE,max>0 ? () -> qty=max : null);
        text(g,label("receive",t.output.get().getDescription(),qty*t.count),180,120,100,INK);
        text(g,label(gem ? "gemPay" : "pay",total),180,136,100,RED);
        if (official) text(g,label("discount",price*qty-total),180,150,100,JADE);
        button(g,180,165,101,label(locked ? "need_job" : gem ? "exchange" : "buy"),RED,
                !locked && funds>=total && remaining>=qty && price>0 ? () -> send(order(row,qty,total)) : null);
    }
    private void graveRelics(GuiGraphics g) {
        int n=menu.data.get(MEMENTOS);
        text(g,GraveSites.text("exchange_title"),20,65,250,JADE);
        g.drawWordWrap(font,GraveSites.text("exchange_cost"),20,83,250,INK);
        text(g,GraveSites.text("exchange_count",n),20,110,250,RED);
        g.renderItem(GraveRelics.LAMP_ITEM.get().getDefaultInstance(),22,130);
        button(g,43,130,111,GraveSites.text("exchange_lamp"),JADE,n>=2?()->send(GRAVE_LAMP):null);
        g.renderItem(GraveRelics.SLIPS.get().getDefaultInstance(),158,130);
        button(g,178,130,99,GraveSites.text("exchange_slips"),JADE,n>=2?()->send(GRAVE_SLIPS):null);
        button(g,43,163,210,GraveSites.text("seek"),RED,()->send(GRAVE_CLUE));
    }
    private void jobs(GuiGraphics g) {
        var d=menu.data;
        if (page==1) {
            for (int i=0;i<TEACHERS.length;i++) {
                int y=62+i*67;
                var job=TEACHERS[i];
                boolean done=d.get(JOB+job.ordinal())==Commission.DONE;
                g.fill(15,y,281,y+60,SAND);
                text(g,label("requires",label(job.key)),22,y+4,250,INK);
                for (int index=i;index<LESSONS.length;index+=TEACHERS.length) {
                    int line=y+16+21*(index/TEACHERS.length), key=LEARN+index;
                    var lesson=LESSONS[index];
                    g.renderItem(lesson.charm.get().getDefaultInstance(),21,line);
                    text(g,lesson.charm.get().getDescription(),42,line+4,74,JADE);
                    text(g,lesson.ingredient.get().getDescription(),119,line+4,75,RED);
                    boolean known=d.get(KNOWN+index)>0;
                    button(g,199,line-1,75,label(known ? "known" : "study"),JADE,done && !known ? () -> send(key) : null);
                }
            }
            return;
        }
        for (var job : Commission.ALL) {
            int i=job.ordinal();
            if (i/4!=jobPage) continue;
            int y=57+i%4*34, stage=d.get(JOB+i), n=d.get(PROGRESS+i);
            boolean open=stage==Commission.OPEN, done=stage==Commission.DONE, pinned=d.get(TRACK)==i+1;
            var icon=switch (job) {
                case CINNABAR_RUN -> ChineseFolklore.CINNABAR.get();
                case PROCESSION -> Rites.BELL.get();
                case REPOSE -> Revelation.CHARM.get();
                case KING -> CorpseKing.PLATE.get();
                case MEDICINE -> Wildlife.VELVET.get();
                case PATROL -> Fuzhou.INK.get();
            };
            g.fill(15,y,281,y+32,SAND);
            g.renderItem(icon.getDefaultInstance(),19,y+3);
            text(g,label("progress",label(job.key),n,job.goal),38,y+6,91,JADE);
            text(g,label("state"+stage),134,y+6,55,RED);
            var reward = switch(job) {
                case KING -> label("king_reward");
                case REPOSE -> label("repose_reward");
                case MEDICINE -> label("medicine_reward");
                case PATROL -> label("patrol_reward", job.reward(d.get(DISCOUNT)==1));
                default -> label("reward",job.reward(d.get(DISCOUNT)==1));
            };
            text(g,reward,193,y+6,84,RED);
            text(g,label("task"+i),20,y+20,done?250:open?188:129,INK);
            if (done) continue;
            if (!open) button(g,152,y+14,58,label(pinned ? "unpin" : "pin"),JADE,() -> send(PIN_JOB+i));
            button(g,215,y+14,61,label(open ? "accept" : "claim"),RED,open || n>=job.goal ? () -> send((open ? ACCEPT : CLAIM)+i) : null);
        }
    }
    private void rite(GuiGraphics g) {
        var d=menu.data;
        int count=d.get(COUNT), quote=d.get(QUOTE);
        g.fill(15,64,281,121,SAND);
        g.renderItem(Rites.BELL.get().getDefaultInstance(),23,72);
        var roster=new LinkedHashMap<Integer,Integer>();
        for (int i=0;i<count;i++) roster.merge(d.get(TYPES+i),1,Integer::sum);
        var names=Component.empty().append(label("targets",count));
        roster.forEach((type,n) -> {
            var kind=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.byId(type);
            if (kind!=null) names.append("  ").append(kind.getDescription()).append(" ×"+n);
        });
        text(g,names,46,76,224,JADE);
        g.renderItem(Fuzhou.COIN.get().getDefaultInstance(),23,95);
        text(g,label("payout",d.get(PAY),5*count),46,99,224,RED);
        g.drawWordWrap(font,label(d.get(TEMPLE)==0 ? "resident" : "eligibility"),17,129,260,INK);
        button(g,87,170,122,label("deliver"),RED,count>0 ? () -> send(DELIVER+quote) : null);
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if (button==0) for (Hit h : hits) if (h.over((int)x-leftPos,(int)y-topPos)) { h.act.run(); return true; }
        return false;
    }
}
