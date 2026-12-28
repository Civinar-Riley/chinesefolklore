"""Six readable fragments and the last three traceable patterns."""
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, read, write


DESIGNS=[('reveal','显形','Revelation','#388496'), ('ward','镇宅','House Ward','#b63e25'),
         ('swift','神行','Swift Steps','#319372'), ('cleanse','驱邪','Cleansing','#b1792c'),
         ('guard','护身','Protection','#435b9c'), ('thunder','雷击','Thunder','#783676')]
GLYPHS={
    'cleanse': [[5,2,7,3,8,1,9,3,10,2],[8,2,8,6,5,8],[8,6,10,8],[5,4,10,4],
                [6,8,9,8,8,10,8,13],[6,10,5,11,6,12],[10,10,9,11,10,12],[6,13,10,13]],
    'guard': [[5,3,8,1,10,3],[8,1,8,4],[5,4,10,4,10,9,8,12,5,9,5,4],
              [6,6,9,6],[6,8,9,8],[8,5,8,10],[7,13,9,13]],
    'thunder': [[5,2,10,2],[8,1,8,5],[5,5,5,4,10,4,10,5],[5,6,10,6,10,9,5,9,5,6],
                [8,6,8,9,6,11,9,11,7,14],[6,8,9,8]]}


def item(name, image):
    image.save(A/f'textures/item/{name}.png')
    write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))


def art():
    for key,zh,en,band in DESIGNS:
        if key in GLYPHS:
            im=Image.new('RGBA',(16,16)); pen=ImageDraw.Draw(im)
            pen.rectangle((4,0,11,15),'#9d511b'); pen.rectangle((5,1,10,14),'#ffe477')
            for line in GLYPHS[key]: pen.line(line,'#b52313')
            pen.line((5,14,6,14),'#d58127'); pen.point((10,14),'#c03b1b')
            item(key+'_talisman',im)
            material={'cleanse':M+'glutinous_rice','guard':V+'iron_nugget','thunder':V+'copper_ingot'}[key]
            write(D/f'recipe/{key}_talisman.json',dict(type=M+'fuzhou_crafting',catalyst=dict(item=material),result=dict(id=M+key+'_talisman')))
        im=Image.new('RGBA',(16,16)); p=ImageDraw.Draw(im)
        p.polygon([(3,2),(12,2),(12,13),(10,12),(8,14),(6,13),(4,15),(3,14)],'#552e22')
        p.polygon([(4,3),(11,3),(11,11),(10,11),(8,13),(6,12),(4,13)],'#f6d794')
        p.rectangle((1,1,14,3),'#421d1e'); p.rectangle((2,1,13,2),'#9d4c24')
        p.rectangle((3,0,12,3),band); p.line((4,1,11,1),'#f6d784')
        p.line((4,4,4,11),band); p.line((11,4,11,10),'#a6773d')
        p.rectangle((8,0,9,4),'#5a2120'); p.point((8,2),'#fee67a')
        glyph={'reveal':[5,7,8,5,10,7,8,9,5,7], 'ward':[5,7,8,5,10,7,9,7,9,10,6,10,6,7],
               'swift':[5,5,10,5,8,7,6,7,10,7,6,11], 'cleanse':[5,6,10,6,8,6,6,9,9,9,8,11],
               'guard':[5,5,10,5,10,8,8,11,5,8,5,5], 'thunder':[9,5,6,8,9,8,7,11]}
        p.line(glyph[key],'#9b271a'); p.point((8,7),band)
        if key=='thunder': p.rectangle((2,1,3,2),'#ffe360'); p.rectangle((12,1,13,2),'#ffe360')
        item(key+'_scroll',im)
    im=Image.new('RGBA',(18,18)); p=ImageDraw.Draw(im)
    p.polygon([(2,4),(9,1),(15,4),(15,11),(9,16),(2,11)],'#744329',outline='#ffcc50')
    p.line((5,6,12,6,12,10,9,13,5,10,5,6),'#fea736'); p.line((9,4,9,11),'#fff8b1')
    im.save(A/'textures/mob_effect/shelter.png')
    write(D/'tags/entity_type/corpse_kings.json',dict(replace=False,values=[dict(id=M+'corpse_king',required=False)]))


def guide():
    names={
        'effect.shelter':('护身','Protection'),
        'fuzhou.scroll_hint':('手持残卷右键阅读，再去制符台描绘图样','Use a scroll to learn its pattern, then trace it at a talisman table.'),
        'fuzhou.scroll_known':('图样已学过，残卷仍可赠予他人','Already learned. You can give this scroll to someone else.'),
        'fuzhou.scroll_read':('已学%s图样。到制符台用%s描绘','Learned %s. Trace it with %s.'),
        'fuzhou.scroll_locked':('向老道士求卷','Ask an elder'),
        'fuzhou.cleanse_miss':('未染尸毒或惊惧，符纸已保留','No corpse poison or fear to remove.'),
        'fuzhou.thunder_miss':('请瞄准二十格内的目标','Aim at a target within 20 blocks.'),
        'taoist.page3':('符箓残卷','Scrolls'),
        'taoist.locked':('领过「赶尸归观」奖励才能购买雷击残卷。','Claim the Procession reward to buy Thunder.'),
        'taoist.need_job':('需完成赶尸归观','Finish Procession'),
        'taoist.scrolls':('右键阅读解锁图样。学过的残卷可送给他人。','Read to learn a pattern. Spare scrolls can be shared.')}
    for key,zh,en,band in DESIGNS:
        names['item.'+key+'_scroll']=(('高级' if key=='thunder' else '')+'符箓残卷·'+zh,en+' Scroll')
        if key in GLYPHS: names['item.'+key+'_talisman']=(zh+'符',en+' Talisman')
    for i,locale in enumerate(('zh_cn','en_us')):
        path=A/f'lang/{locale}.json'; lang=read(path)
        for k,v in names.items(): lang[k.replace('.','.chinese_folklore.',1)]=v[i]
        write(path,lang)
        pages=[dict(type='patchouli:text',text=[
            '老道士出售六种残卷。普通残卷每卷三十二枚铜钱，每种每天四卷。右键阅读后用符纸、灵墨、符笔和辅料描绘，初次描成才算掌握。$(br2)交朱砂可免费学神行、驱邪。完成赶尸归观可免费学显形、护身，另领镇宅残卷，并能购买雷击残卷。',
            'An elder sells five common scrolls at 32 coins each, four per kind daily. Use one to learn, then trace the pattern to master it.$(br2)Cinnabar earns Swift Steps and Cleansing lessons. The Procession earns Revelation, Protection, a House Ward scroll and access to Thunder.'][i])]
        for key,zh,en in [('cleanse','辅料为糯米。右键为自己或其他玩家驱除各阶段尸毒与惊惧。保留普通中毒与凋零。无须驱邪时不耗符，冷却五秒。','Trace with glutinous rice. Use on yourself or another player to remove corpse poison and fear. Does not clear ordinary poison or wither. No cost if healthy. Cooldown 5s.'),
                ('guard','辅料为铁粒。右键为自己或其他玩家减伤一成半，持续四十五秒，冷却三十秒。再施只刷新时间。与基础祈福合用时，对志怪共减伤两成。','Trace with an iron nugget. Use on yourself or another player for 15% less damage for 45s. Reuse refreshes duration. Prayer raises this to 20% against spirits. Cooldown 30s.'),
                ('thunder','高级残卷每卷九十六枚铜钱，每日一卷。用铜锭描绘。瞄准二十格内目标右键引雷，对普通生物造成十二点伤害，对志怪造成二十点。三格内其他敌对生物受一半伤害。室内也能用，不会引火。冷却十五秒。','One advanced scroll per day at 96 coins. Trace with copper. Aim within 20 blocks. Deals 12 damage or 20 against spirits. Nearby foes within 3 blocks take half damage. Works indoors without fire. Cooldown 15s.')]:
            pages.append(dict(type='patchouli:spotlight',item=M+key+'_talisman',text=[zh,en][i]))
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/scrolls.json',dict(name=['残卷与三道新符','Talisman Scrolls'][i],category=M+'basics',icon=M+'guard_scroll',sortnum=10,pages=pages))


def generate():
    art()
    guide()


if __name__=='__main__':
    generate()
