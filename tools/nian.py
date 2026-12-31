"""Original four-legged Nian, lion-face rewards and the voluntary Spring Festival."""
from nian_art import textures
from nian_rig import creature
from mortuary import A,D,M,V,read,write
from wildlife import localize,recipe,shapeless,tag
from nian_trophies import models

def objects():
    models()
    for name in ['nian_head','nian_lion_mask','nian_horn_stand','nian_lantern']:
        loot=read(D/'loot_table/blocks/corpse_king_head.json');loot['pools'][0]['entries'][0]['name']=M+name;write(D/f'loot_table/blocks/{name}.json',loot)
    shapeless('nian_lantern',2,[M+'nian_horn',M+'red_lantern']+[V+'gold_nugget']*4)
    shapeless('nian_horn_stand',1,[M+'nian_horn','#minecraft:planks','#minecraft:planks']+[V+'gold_nugget']*2)
    tag('block','mineable/axe',['nian_lantern','nian_lion_mask']);tag('block','mineable/pickaxe',['nian_head','nian_horn_stand'])

def guide():
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        pages=[dict(type='patchouli:text',title='围炉守岁' if zh else 'A Voluntary Challenge',text='夜间在供桌放饺子4个及其他年夜饭2份，附近8格、上下4格内贴齐上联、下联、横批，点亮至少4盏大红灯笼。成串红灯笼算3盏。燃放整串鞭炮后确认，准备15秒，32格内玩家可自愿加入。' if zh else 'At night, display 4 dumplings and 2 dinner foods on an altar. Within 8 blocks horizontally and 4 vertically, place all 3 couplet pieces and light 4 red lanterns. A lantern string counts as 3. Burn a full firecracker string, confirm, then allow 15 seconds for voluntary registration within 32 blocks.'),
            dict(type='patchouli:text',text='开启所需：上述场地、6份食物与1整串鞭炮。首次可用馒头2个配饺子4个。开始前复查，成功才一次扣食物，糯米饭和汤圆逐份返碗。取消或场地失效保留食物；开场鞭炮已经燃尽，不计战斗惊吓值。' if zh else 'Required: the prepared site, 6 food portions and 1 full string. Two mantou are valid dinner food. The arena and food are checked again before combat. Only a successful start consumes food; rice bowls and tangyuan return bowls. Cancellation keeps food. The opening string is already spent and adds no combat fright.'),
            dict(type='patchouli:text',title='击败或驱赶' if zh else 'Defeat or Drive Away',text='单人200生命、100惊吓值。每多1人加50生命、20惊吓。挑战10分钟，年兽只攻击参战玩家，不破坏方块。警惕低头预备后的冲撞和跃起踩踏。全员死亡、离场60秒或超时失败。生命耗尽或惊吓满均胜利，同时达成优先驱赶。' if zh else 'Solo: 200 health and 100 fright. Each extra participant adds 50 health and 20 fright. You have 10 minutes. Nian attacks participants only and never breaks blocks. Watch its lowered-head charge warning and leap. All dead, everyone away for 60 seconds, or timeout ends the challenge. Either bar wins; fright takes priority if both win together.'),
            dict(type='patchouli:text',text='整场建议另备鞭炮或铜锣。8格内每响：单个+1、小挂+2、整串+4，等价64个鞭炮最高均+64。爆炸伤害只有3格。铜锣10格内+8，同只年兽共用8秒冷却。红灯笼4格内、春联或福字3格内各每秒+1，装饰合计最多30。' if zh else 'Suggested extras: more firecrackers or a gong. Within 8 blocks, each burst adds 1 / 2 / 4 fright for single / small / full strings. Equal material costs give 64 fright. Blast damage reaches only 3 blocks. A gong within 10 blocks gives 8 fright with one shared 8-second cooldown per Nian. Nearby red lanterns and couplets or Fu paper add up to 30 fright in total.'),
            dict(type='patchouli:text',text='有效伤害、鞭炮、敲锣或治疗参战玩家计贡献，挂机无经验。有效参与者各60经验，实物全场一份：铜钱24–48、红包3–6个（各2–8枚）、金粒4–12、年兽角1。驱赶另得可佩戴的舞狮头；击败有25%几率得头颅摆件。供桌每累计游戏日只成功开启一次。报名与战斗随存档保存。' if zh else 'Effective damage, fireworks, gong strikes or healing a participant count as contribution. Contributors earn 60 XP each. One shared prize: 24–48 coins, 3–6 packets of 2–8 coins, 4–12 gold nuggets and a horn. Driving Nian away also gives a wearable lion mask. Defeating it has a 25% head trophy chance. Each altar can start once per elapsed game day. Registration and combat persist with the world.'),
            dict(type='patchouli:crafting',recipe=M+'nian_lantern',recipe2=M+'nian_horn_stand')]
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/nian.json',dict(name='春节·年兽守岁' if zh else 'Spring Festival: Nian',category=M+'basics',icon=M+'nian_lion_mask',sortnum=26,pages=pages))

def language():
    names={'entity.chinese_folklore.nian':('年兽','Nian'),'item.chinese_folklore.nian_horn':('年兽角','Nian Horn'),
        'block.chinese_folklore.nian_head':('年兽头颅摆件','Nian Head Trophy'),'block.chinese_folklore.nian_lion_mask':('年兽舞狮头','Nian Lion Mask'),
        'block.chinese_folklore.nian_horn_stand':('年兽角摆件','Nian Horn Display'),'block.chinese_folklore.nian_lantern':('年兽灯笼','Nian Lantern')}
    pairs=dict(nian=('年兽','Nian'),title=('春节 · 年兽守岁','Spring Festival · Nian'),fear=('惊吓值 %s / %s','Fright %s / %s'),health=('年兽 %s / %s · 剩余 %s 秒','Nian %s / %s · %s s remaining'),
        invite=('年兽挑战准备中。32格内输入 /folklore festival 自愿报名，也可潜行空手点击供桌。','Nian registration is open. Within 32 blocks, use /folklore festival or sneak-use the altar to join.'),
        preparing=('已报名 %s 人 · 开战剩 %s 秒','%s registered · starts in %s s'),fighting=('参战 %s 人 · 剩余 %s 秒','%s participants · %s s left'),
        cancelled=('场地或报名失效，准备已取消，食物保留。','Registration cancelled. Food kept.'),driven=('年兽已驱赶！有效参与者各获60经验，实物奖励留在供桌。','Nian driven away! Contributors earn 60 XP. Shared prizes are at the altar.'),
        defeated=('年兽已击败！有效参与者各获60经验，实物奖励留在供桌。','Nian defeated! Contributors earn 60 XP. Shared prizes are at the altar.'),
        fallen=('全员倒下，本场年兽挑战结束。','All participants fell. The challenge has ended.'),failed=('挑战超时或场地失效，本场结束。','Time expired or the arena became invalid. The challenge has ended.'),away=('全员离场已满60秒，本场结束。','Everyone has been away for 60 seconds. Challenge ended.'),
        outside=('已离开48格战斗范围，请返回供桌附近。','Outside the 48-block arena. Return to the altar.'),no_event=('附近没有可报名的年兽挑战；先布置场地并燃放整串鞭炮。','No nearby Nian registration. Prepare the site and burn a full string first.'),
        confirm=('确认并开始报名','Confirm registration'),join=('自愿加入','Join voluntarily'),close=('关闭','Close'),cancel=('取消本场准备','Cancel registration'),required=('开启所需 · 供桌附近8格，上下4格','Required · 8 blocks across, 4 vertically'),
        dumplings=('饺子','Dumplings'),dinner=('其他年夜饭','Other dinner food'),upper=('上联','First couplet'),lower=('下联','Second couplet'),header=('横批','Header'),lamps=('点亮红灯笼（串算3）','Lit red lanterns (string = 3)'),night=('夜间','Night'),
        opening_spent=('开场整串已燃放，不计惊吓值。建议另备鞭炮或铜锣。','Opening string spent; it adds no fright. Bring more firecrackers or a gong.'),
        status1=('本供桌今天已成功开场，待下一累计游戏日。','This altar already started today. Wait until the next elapsed game day.'),status2=('本世界已关闭春节活动。','Spring Festival is disabled in this world.'),status3=('请先在合格场地燃放整串鞭炮。','Burn a full string at a prepared site first.'),status4=('确认后报名15秒，开战前复核并扣除食物。','Confirm for 15-second registration. Food is rechecked and consumed at combat start.'),status5=('和平难度无法开启年兽挑战。','Nian challenges require a difficulty above Peaceful.'),
        registered=('你已报名。准备结束复核位置与场地，开战后不能新加入。','You are registered. Stay nearby for the final check. No late joins after combat starts.'),voluntary=('自愿加入。开战前须留在供桌32格内。','Join voluntarily. Stay within 32 blocks of the altar until combat starts.'),
        victory=('击败生命条或填满惊吓条均可获胜。挑战限时10分钟。','Empty the health bar or fill the fright bar to win. Time limit: 10 minutes.'),
        recommend=('整场建议：另备鞭炮或铜锣。装饰最多提供30点惊吓值。','Suggested extras: firecrackers or a gong. Decorations provide up to 30 fright.'),
        safe=('年兽只攻击参与者；有效贡献才有经验，实物全场一份。','Nian attacks participants only. Contribution earns XP; item prizes are shared.'))
    for k,v in pairs.items():names['festival.chinese_folklore.'+k]=v
    names['chinese_folklore.configuration.springFestival']=('开启春节活动','Enable Spring Festival')
    names['chinese_folklore.configuration.nianHealthMultiplier']=('年兽生命倍率','Nian health multiplier')
    for locale,index in [('zh_cn',0),('en_us',1)]:
        path=A/f'lang/{locale}.json';data=read(path);data.update({k:v[index] for k,v in names.items()})
        data['firecracker.chinese_folklore.string_hint']='潜行放置整串：16响；合格年夜饭场地会提示开启年兽挑战。' if index==0 else 'Place a full string: 16 bursts. A prepared Spring Festival altar offers a Nian challenge.'
        write(path,data)

def generate():
    textures();count=creature();objects();guide();language();print(f'Nian: {count} cubes, 8 animations, Spring Festival resources')

if __name__=='__main__':generate()
