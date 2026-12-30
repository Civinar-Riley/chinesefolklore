"""Door god paintings, a two-piece kit and the door-mounted ward guide."""
from PIL import Image,ImageDraw
from mortuary import A,D,M,V,write
from wildlife import T,localize,shapeless


def painting(dark=False):
    im=Image.new('RGBA',(64,144),'#a42a31');d=ImageDraw.Draw(im)
    for y in range(3,141,7):
        for x in range(3,61,7):d.line((x,y,x+3,y+3,x,y+6),fill='#b83a3c')
    d.rectangle((1,1,62,142),outline='#e6b964',width=2)
    d.rectangle((5,5,58,138),outline='#d39243')
    # Cloud scrolls frame a helmet, scale armour, robe, boots and the paired weapons.
    for x in [9,46]:
        for y in [11,120]:d.line((x,y,x+7,y,x+7,y+5,x+2,y+5,x+2,y+2),fill='#edc771',width=2)
    gold='#dab45e';light='#f6d888';edge='#5a4839';red='#8f3439';blue='#315e61' if dark else '#416178'
    d.polygon([(21,26),(17,19),(20,12),(26,20),(32,8),(38,20),(43,13),(47,20),(42,28)],fill=gold,outline=edge)
    d.rectangle((20,24,44,31),fill=gold,outline=edge)
    d.rectangle((30,14,34,24),fill=light);d.rectangle((30,20,34,24),fill='#c84e3e')
    d.polygon([(20,31),(22,45),(27,51),(38,51),(43,43),(44,31)],fill='#714f42' if dark else '#efc297',outline=edge)
    d.line((23,35,29,34),fill='#2b3030',width=2);d.line((35,34,41,35),fill='#2b3030',width=2)
    d.point((27,37),fill='#171e22');d.point((37,37),fill='#171e22')
    d.line((32,36,31,42,34,42),fill='#bf8a66' if not dark else '#9b7055')
    d.polygon([(23,44),(29,43),(32,45),(36,43),(42,44),(38,52),(35,65),(31,69),(28,61),(26,51)],fill='#283032')
    if not dark:d.polygon([(28,46),(31,47),(33,46),(35,49),(32,57),(30,55)],fill='#caa382')
    d.polygon([(18,51),(9,58),(7,77),(16,87),(18,111),(44,111),(47,87),(56,76),(54,57),(43,51),(37,58),(27,58)],fill=blue,outline=edge)
    d.polygon([(18,54),(25,60),(23,70),(12,71),(11,61)],fill=gold,outline=edge)
    d.polygon([(44,54),(38,60),(41,70),(53,71),(52,60)],fill=gold,outline=edge)
    d.polygon([(25,57),(31,66),(38,57),(43,81),(36,95),(24,91),(20,78)],fill=gold,outline=edge)
    for y in range(69,89,5):
        for x in range(24,42,6):d.arc((x-3,y-3,x+3,y+3),0,180,fill='#866b3f',width=1)
    d.ellipse((27,70,37,80),fill=blue,outline=light);d.rectangle((30,72,34,77),fill=light)
    d.rectangle((17,91,47,96),fill=gold,outline=edge);d.rectangle((29,90,36,97),fill=light,outline=edge)
    d.polygon([(19,97),(30,98),(27,122),(13,120)],fill=red,outline=gold)
    d.polygon([(35,98),(45,97),(51,120),(36,123)],fill=red,outline=gold)
    d.polygon([(28,98),(36,98),(39,120),(23,120)],fill=blue,outline=gold)
    d.line((19,103,16,115,24,113),fill=light);d.line((42,103,46,115,38,114),fill=light)
    d.rectangle((19,121,27,131),fill='#34383c',outline=gold);d.rectangle((36,121,44,131),fill='#34383c',outline=gold)
    d.rectangle((14,130,27,134),fill='#2a3134');d.rectangle((36,130,49,134),fill='#2a3134')
    for x,offset in [(12,0),(51,7)]:
        d.line((x,37+offset,x,105+offset),fill='#473e33',width=4)
        d.line((x-1,37+offset,x-1,104+offset),fill=light,width=1)
        if dark:
            for y in range(38+offset,68+offset,6):d.rectangle((x-3,y,x+2,y+2),fill=gold,outline=edge)
        else:
            d.rectangle((x-3,37+offset,x+3,62+offset),fill=gold,outline=edge);d.line((x-1,40+offset,x-1,58+offset),fill=light)
        d.rectangle((x-4,75,x+3,83),fill='#af8061' if dark else '#efbf93',outline=edge)
        d.rectangle((x-4,70,x+3,74),fill=gold,outline=edge)
    # The two figures lean toward the centre when placed side by side.
    return im.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if dark else im


def generate():
    (T/'block').mkdir(parents=True,exist_ok=True)
    for name,dark in [('door_god_qin',False),('door_god_yuchi',True)]:
        painting(dark).save(T/f'block/{name}.png')
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'block/'+name)))
    kit=Image.new('RGBA',(64,64));kit.alpha_composite(painting().resize((22,50),Image.Resampling.NEAREST),(8,7));kit.alpha_composite(painting(True).resize((22,50),Image.Resampling.NEAREST),(34,7))
    kit.save(T/'item/door_god_set.png')
    write(A/'models/item/door_god_set.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/door_god_set')))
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
