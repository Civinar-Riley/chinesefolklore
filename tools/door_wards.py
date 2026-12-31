"""Door god paintings, a two-piece kit and the door-mounted ward guide."""
from door_paintings import painting, icons
from mortuary import A,D,M,V,write
from wildlife import T,localize,shapeless


def generate():
    (T/'block').mkdir(parents=True,exist_ok=True)
    (T/'item').mkdir(parents=True,exist_ok=True)
    pair=[]
    for name,dark in [('door_god_qin',False),('door_god_yuchi',True)]:
        panel = painting(dark)
        panel.save(T/f'block/{name}.png')
        pair.append(panel)
    for name, panels in [('door_god_qin', pair[:1]), ('door_god_yuchi', pair[1:]), ('door_god_set', pair)]:
        icons(panels).save(T/f'item/{name}.png')
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))
    shapeless('door_god_set',1,[V+'paper']*4+[V+'red_dye',V+'gold_nugget'])
    localize({'item.door_god_set':('门神画套件','Door God Painting Set'),'item.door_god_qin':('门神画·秦琼','Door God: Qin Qiong'),'item.door_god_yuchi':('门神画·尉迟恭','Door God: Yuchi Gong')})
    localize({'doors.'+key:(zh,en) for key,zh,en in [
        ('kit_full','背包放不下两幅门神画，套件保持完整','Both paintings must fit; the set stays intact'),
        ('kit_contents','右键一次拆出秦琼、尉迟恭各一幅','Use to unpack one Qin Qiong and one Yuchi Gong painting together'),
        ('attach','潜行右键门扇正面张贴；潜行空手右键揭回','Sneak-use on a door panel to attach; sneak-use empty-handed to retrieve'),
        ('pair_hint','一幅挡僵尸与纸人；相邻双门各贴一位可挡游魂','One blocks zombies and hostile paper dolls; a distinct pair on double doors also blocks ghosts'),
        ('occupied','此处已有贴饰或加固，请先揭回原贴饰','This attachment slot is already occupied or the door is already reinforced')
    ]})
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        pages=[dict(type='patchouli:text',text=('秦琼与尉迟恭是民间常见的武门神形象；这里将门神画改编为游戏中的门庭防护。$(br2)四张纸、一份红色染料和一颗金粒制成一个套件。手持右键，一次拆出两位门神各一幅。放不下整套时不拆分，也不丢件。' if zh else 'Qin Qiong and Yuchi Gong are traditional martial door gods. These paintings adapt that tradition into a game protection rule.$(br2)Four paper, red dye and a gold nugget make one set. Use it to unpack both paintings together. If both do not fit, the set stays intact.')),
            dict(type='patchouli:crafting',recipe=M+'door_god_set'),
            dict(type='patchouli:text',text=('潜行持画右键门扇的宽面张贴。每扇门可贴一幅门神或一张福字，另可贴一张镇宅符；可同时保留桃木钉加固。原版门与桃木门都可使用，不改变原门材质。$(br2)门神随手动开门和红石开关一起转动。单幅门神阻挡五种常规僵尸与敌对纸人穿过所贴门扇。相邻、朝向一致、门轴相对的双门，面向同一侧各贴不同门神，额外阻挡游魂。重复贴同一位不成对。' if zh else 'Sneak-use a painting on a broad face of a door. Each door has one slot for a door god or Fu paper, plus an independent ward slot and reinforcement. Vanilla and peach doors keep their material.$(br2)Paintings follow manual and redstone opening. One god blocks regular zombies and hostile paper dolls through that door. Adjacent, equally facing double doors with opposite hinges and distinct gods on the same side also block ghosts. Two copies of one god do not form a pair.')),
            dict(type='patchouli:spotlight',item=M+'house_ward',text=('潜行持镇宅符右键门扇，可永久驱避六格内的普通僵尸与敌对纸人，门开关后仍生效。潜行空手右键门的下半部揭回镇宅符，上半部优先揭回门神或福字。拆门或失去支撑时，全部贴纸只返还一次。$(br2)已封印目标、任何玩家的赶尸队伍和正在治疗的僵尸村民可正常通过。尸王无视这些阻挡与驱避。骷髅、苦力怕等其他生物不受影响。' if zh else 'Sneak-use a House Ward on the panel to permanently repel regular zombies and hostile paper dolls within six blocks. Opening the door does not disable it. Sneak-use empty-handed on the lower half to retrieve a ward, or on the upper half to retrieve a painting or Fu. Breaking the door or its support returns each paper once.$(br2)Sealed targets, any player’s procession and curing zombie villagers may pass. The Corpse King ignores these barriers and repellents. Skeletons, creepers and other creatures are unaffected.')),
            dict(type='patchouli:spotlight',item=M+'peach_nail',text=('潜行持桃木钉右键木门，消耗一根，加固整扇门。僵尸不能再破坏此门，但仍可由玩家和红石正常开关。重复加固不扣物品，铁门与铜门不能加固。拆门不返还已用的钉子。$(br2)福字也能潜行右键贴门。要换正倒福，先揭回，在工作台一比一转换后再贴。墙面福字仍可空手直接翻转。' if zh else 'Sneak-use a Peach Nail on a wooden door to reinforce both halves. One nail is consumed. Zombies cannot break it, while players and redstone can still operate it. Repeat attempts cost nothing. Iron and copper doors cannot be reinforced. Used nails are not recovered.$(br2)Fu papers can also be attached. Retrieve a door-mounted Fu and convert it one for one in a crafting grid to reverse it. Wall Fu can still be reversed empty-handed.'))]
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/door_wards.json',dict(name='门神护宅' if zh else 'Guarding the Gate',category=M+'basics',icon=M+'door_god_set',sortnum=24,pages=pages))


if __name__=='__main__':generate()
