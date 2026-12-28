"""Roadside shrine, offerings and house ward. Uses the same NBT writer as the mortuary."""
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, Court, read, write
from economy import box


def structure():
    court = Court(0, False)
    court.width, court.depth = 11, 11
    put = court.put
    for x in range(11):
        for z in range(10):
            dx = abs(x-5)
            if dx == 5 or (z >= 8 and dx > 2):
                continue
            for y in range(1, 10):
                put(x,y,z,V+'air')
            put(x,0,z,'blue_bricks' if dx < 4 else 'mossy_blue_bricks')
            if z == 9:
                put(x,0,z,'bluestone_stairs',facing='north')
            elif dx < 3 and z >= 6:
                put(x,0,z,'polished_bluestone' if dx else 'cloud_stone_bricks')
            if dx <= 3 and z == 2:
                for y in range(1,5):
                    put(x,y,z,V+'dark_oak_planks' if dx < 2 else 'aged_lime_wall')
            if dx == 3 and 2 <= z <= 5:
                for y in range(1,5):
                    if z in (2,5):
                        put(x,y,z,'square_base' if y == 1 else 'dark_oak_pillar')
                    elif y in (2,3):
                        put(x,y,z,'dark_oak_meander_lattice',along_x=False)
                    else:
                        put(x,y,z,'blue_bricks' if y == 1 else V+'dark_oak_planks')
            if z <= 6:
                edge = abs(z-3)
                face = 'south' if z > 3 else 'north'
                if edge == 0:
                    put(x,8,z,'roof_tiles')
                    put(x,9,z,'ridge' if dx < 4 else 'chiwen',facing='north' if dx < 4 else 'east' if x < 5 else 'west')
                else:
                    put(x,8-edge,z,'sloping_ridge' if dx == 4 else 'roof_tile_stairs',
                        facing=face if dx == 4 else 'north' if z > 3 else 'south')
                if edge == 3:
                    put(x,5,z,'upturned_eave' if dx == 4 else 'eave_tile',facing=face)
                if edge < 3 and dx == 3:
                    for y in range(5,8-edge):
                        put(x,y,z,V+'dark_oak_planks')
            if z in (1,5) and dx <= 3:
                put(x,5,z,'dark_oak_dougong' if dx == 3 else V+'dark_oak_planks', **({'facing':'south'} if dx == 3 else {}))
            if z == 5 and dx < 3:
                put(x,4,z,'dark_oak_carved_beam',facing='south')
    for dx in range(-2,3):
        put(5+dx,1,3,'meander_stone_bricks' if dx else 'cloud_stone_bricks')
    for x in (3,7):
        put(x,3,5,'peach_lantern',support='up',manual=True)
        put(x,2,3,V+'potted_red_tulip')
    for x in (4,6):
        put(x,2,3,'ritual_candle',candles=2,lit=True)
    for x in (2,8):
        put(x,1,7,'mossy_blue_bricks')
        put(x,2,7,V+'azalea_leaves',persistent=True)
    put(5,2,3,'earth_god_tablet',facing='south')
    put(5,1,4,'round_bronze_ding',dict(id=M+'incense',Version=1,Ash=1,Count=0),ash_layer=True)
    court.save('wayside', 'earth_shrine', 10)
    name = 'earth_shrine'
    entry = dict(element_type=V+'single_pool_element',location=M+name+'/wayside',projection='rigid',processors=V+'empty')
    write(D/f'worldgen/template_pool/{name}.json',dict(name=M+name,fallback=V+'empty',elements=[dict(weight=1,element=entry)]))
    biomes = read(D/'tags/worldgen/biome/has_structure/mortuary.json')
    biomes['values'] += [V+'old_growth_birch_forest',V+'flower_forest',V+'windswept_forest']
    write(D/f'tags/worldgen/biome/has_structure/{name}.json', biomes)
    settings = read(D/'worldgen/structure/mortuary.json')
    settings.update(biomes='#'+M+'has_structure/'+name,start_pool=M+name,max_distance_from_center=16)
    write(D/f'worldgen/structure/{name}.json',settings)
    placement = dict(type=V+'random_spread',spacing=20,separation=9,salt=271228517,
                     exclusion_zone=dict(other_set=M+'mortuary',chunk_count=3))
    write(D/f'worldgen/structure_set/{name}.json',dict(structures=[dict(structure=M+name,weight=1)],placement=placement))


def recipes():
    write(D/'tags/item/dumpling_meat.json', dict(replace=False,values=[V+'porkchop',V+'beef',V+'chicken',dict(id=M+'venison',required=False)]))
    for name, count, materials in [('sticky_rice_bowl',1,[M+'glutinous_rice']*2+[V+'bowl']),
                                    ('dumpling',4,[V+'wheat']*2+[V+'carrot','#'+M+'dumpling_meat'])]:
        ingredients = [dict(tag=m[1:]) if m.startswith('#') else dict(item=m) for m in materials]
        write(D/f'recipe/{name}.json', dict(type=V+'crafting_shapeless',ingredients=ingredients,result=dict(id=M+name,count=count)))
        when = dict(trigger=V+'inventory_changed',conditions=dict(items=[dict(items=materials[0])]))
        write(D/f'advancement/recipes/{name}.json',dict(parent=V+'recipes/root',criteria=dict(material=when),rewards=dict(recipes=[M+name])))
    write(D/'recipe/house_ward.json',dict(type=M+'fuzhou_crafting',catalyst=dict(item=M+'peach_planks'),result=dict(id=M+'house_ward')))
    write(D/'tags/entity_type/ward_targets.json',dict(replace=False,values=['#'+M+'zombie_like',dict(id=M+'hostile_paper_doll',required=False)]))
    drop = read(D/'loot_table/blocks/talisman_table.json')
    drop['pools'][0]['entries'][0]['name'] = M+'house_ward'
    write(D/'loot_table/blocks/house_ward.json',drop)


def models():
    tablet = Image.new('RGB',(16,32),'#762b26')
    pen = ImageDraw.Draw(tablet)
    pen.rectangle((0,0,15,31),outline='#e8a13c')
    pen.rectangle((1,1,14,30),outline='#42191c')
    pen.rectangle((2,2,13,29),fill='#912a1c')
    for line in [[(4,8),(11,8)],[(8,5),(8,12)],[(3,12),(12,12)],
                 [(3,20),(6,20)],[(5,17),(5,24)],[(3,25),(6,24)],[(7,18),(7,26),(8,27),(12,27),(12,25)],
                 [(6,22),(12,19),(12,23),(11,23)],[(9,16),(9,25)]]:
        pen.line(line,'#ffdc74')
    tablet.resize((32,32), Image.Resampling.NEAREST).save(A/'textures/block/earth_god_tablet.png')
    elements = [box([0,0,3],[16,2,13],'wood'),box([1,2,4],[15,3,12],'gold'),box([2,3,5],[14,14,11],'red'),
                box([.5,14,3],[15.5,15.5,13],'wood'),box([2,15.5,4],[14,16,12],'gold')]
    for x in (3,12):
        elements.append(box([x,3,4],[x+1,14,5],'gold'))
    elements.append({'from':[4.5,3,4.8],'to':[11.5,14,5], 'faces':{'north':dict(texture='#tablet',uv=[0,0,16,16])}})
    materials = dict(particle=M+'block/altar_red',red=M+'block/altar_red',gold=M+'block/bell_gilt',wood=M+'block/altar_wood',tablet=M+'block/earth_god_tablet')
    write(A/'models/block/earth_god_tablet.json', dict(textures=materials,elements=elements))
    for name in ('earth_god_tablet','house_ward'):
        model = M+'block/'+name
        variants = {'facing='+face:dict(model=model,y=90*i) for i,face in enumerate(['north','east','south','west'])}
        if name == 'house_ward':
            variants['facing=up'] = dict(model=model,x=270)
        write(A/f'blockstates/{name}.json',dict(variants=variants))
    write(A/'models/block/house_ward.json',dict(render_type='minecraft:cutout',textures=dict(particle=M+'block/house_ward'),
          elements=[{'from':[5,1,15.65],'to':[11,15,16], 'faces':{'north':dict(texture='#particle',uv=[0,0,16,16])}}]))


def icons():
    icon = Image.new('RGBA',(18,18))
    p = ImageDraw.Draw(icon)
    p.polygon([(1,7),(9,1),(16,7),(14,7),(14,13),(9,17),(3,13),(3,7)],fill='#174d42',outline='#f4ce75')
    p.line([(6,9),(12,9)],'#fcda75'); p.line([(9,6),(9,12)],'#fcda75'); p.line([(5,12),(13,12)],'#fcda75')
    icon.save(A/'textures/mob_effect/shrine_blessing.png')
    for name in ('house_ward','sticky_rice_bowl','dumpling'):
        im = Image.new('RGBA',(16,16))
        p = ImageDraw.Draw(im)
        if name == 'house_ward':
            p.rectangle((4,0,11,15),fill='#ffcf51',outline='#803621')
            p.line([(5,1),(10,1)],'#fff2a6')
            for line in [[(5,3),(6,4),(8,2),(9,4),(10,3)],[(5,7),(8,5),(10,7)],[(6,8),(10,8)],
                         [(6,8),(6,11),(10,11),(10,8)],[(8,6),(8,14)],[(7,12),(5,14)],[(9,12),(10,13)]]:
                p.line(line,'#ae201b')
            im.crop((4,0,12,16)).resize((16,16), Image.Resampling.NEAREST).save(A/'textures/block/house_ward.png')
        elif name == 'sticky_rice_bowl':
            p.polygon([(0,6),(15,6),(13,12),(10,13),(10,14),(5,14),(5,13),(2,12)],fill='#74b1ba',outline='#263752')
            p.ellipse((0,4,15,10),fill='#fff0c9',outline='#364d63')
            p.ellipse((2,2,13,8),fill='#f5e7c4',outline='#927354')
            for x,y in [(4,4),(7,3),(10,5),(3,6),(6,7),(8,5),(11,7)]: p.line((x,y,x+1,y),'#fffef4')
            p.line((5,12,10,12),'#2b617c')
        else:
            p.polygon([(0,9),(1,7),(3,6),(4,4),(6,4),(8,3),(10,4),(13,5),(14,7),(15,9),(13,12),(9,13),(5,13),(2,12)],fill='#d79852',outline='#71462b')
            p.ellipse((2,6,13,11),fill='#f5d697')
            for x,y in [(2,8),(4,6),(6,5),(9,5),(11,6),(13,8)]:
                p.line((x,y,x+1,y+2),'#fff6d7');p.point((x+1,y),'#b97944')
            p.line((5,9,8,9),'#fff3ce')
        im.save(A/f'textures/item/{name}.png')
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))


def localized():
    for i, locale in enumerate(['zh_cn','en_us']):
        path = A/f'lang/{locale}.json'
        lang = read(path)
        for kind, name, zh, en in [
            ('block','earth_god_tablet','土地神位','Earth God Tablet'),
            ('block','house_ward','镇宅符','House Ward'),
            ('item','sticky_rice_bowl','糯米饭','Sticky Rice'),
            ('item','dumpling','饺子','Dumpling'),
            ('effect','shrine_blessing','土地庙庇佑','Shrine Blessing'),
            ('fuzhou','ward_locked','去土地庙观摩','Visit a shrine'),
            ('fuzhou','ward_invalid','请选空置的坚固墙面或地面','Choose a free, solid wall or floor.')]:
            lang[kind+'.chinese_folklore.'+name] = [zh,en][i]
        prefix = 'shrine.chinese_folklore.'
        for name, zh, en in [
            ('title','土地庙 · 上香祈福','Earth Shrine'),('study','观摩镇宅符图样','Study house ward'),('studied','已学图样 · 桃木木板','Learned · Peach planks'),
            ('blessing','庇佑二十分钟，免于新染尸毒，已有尸毒仍须驱除','Prevents new infections for 20 min. No cure.'),
            ('offering','额外献供一份（可选）','Offer one serving (optional)'),('none','不献供','None'),
            ('food1','馒头','Bun'),('food2','糯米饭','Rice'),('food3','饺子','Dumpling'),
            ('light','在神位前的鼎里插一支香，用打火石点燃。','Light incense in the ding in front of the tablet.'),
            ('optional','只上香即可获得庇佑。献供还有机会得到道观或义庄的线索。','Food is optional. Offer it for a chance at a clue.'),
            ('missing','缺少所选供品，可改选「不献供」。','No serving available. Choose None to continue.'),
            ('draw','有三成机会得知道观或义庄方位。未得线索也会扣一份供品。','30% chance of a temple or mortuary clue. The serving is spent either way.'),
            ('complete','祈福已成。二十分钟内免于新染尸毒。','Blessed for 20 minutes.'),
            ('searching','已获庇佑。正在寻访附近的道观或义庄……','Blessed. Looking for a nearby temple or mortuary...'),
            ('no_clue','已获庇佑。供品已献，此次未得线索。','Blessed. Offering accepted, no clue this time.'),
            ('temple_clue','已获庇佑。循此庙的%s方，可寻得一座道观。','Blessed. Look %s of this shrine for a temple.'),
            ('clue','已获庇佑。循此庙的%s方，可寻得一处义庄。','Blessed. Look %s of this shrine for a mortuary.')]:
            lang[prefix+name] = [zh,en][i]
        directions = ['北','东北','东','东南','南','西南','西','西北'] if i == 0 else ['north','northeast','east','southeast','south','southwest','west','northwest']
        for number, direction in enumerate(directions):
            lang[prefix+'dir'+str(number)] = direction
        write(path,lang)
        pages = [dict(type='patchouli:text',text=[
            '在平原、林间寻找小巧的灰瓦土地庙。将香插进神位前的圆鼎，用打火石点燃。空手右键神位，确认后等五秒。消耗一支燃香和四枚铜钱，可免于新染尸毒二十分钟。原有尸毒仍需驱除。$(br2)可另献一份馒头、糯米饭或饺子。有三成机会获得附近道观或义庄的方位。未得线索仍会消耗供品，糯米饭会返碗。',
            'Look for a tiled shrine in a forest or on the plains. Light incense in the ding. Use the tablet empty-handed and pray for five seconds. One lit stick and four coins prevent new infections for 20 minutes.$(br2)Offer a bun, rice or dumpling for a 30% chance of a temple or mortuary clue. Food is spent either way. Rice returns a bowl.'][i]),
            dict(type='patchouli:crafting',recipe=M+'sticky_rice_bowl',recipe2=M+'dumpling'),
            dict(type='patchouli:spotlight',item=M+'house_ward',text=[
                '在神位界面右上角观摩镇宅符图样，不需上香。回到制符台，以桃木木板作辅料，描完底稿即可制符。$(br2)潜行持符右键坚固墙面或地面，驱避六格内的僵尸。已封印、正在赶尸或治疗中的目标可以通过。潜行空手右键揭下回收。',
                'Study the pattern at the tablet for free. Trace it at a talisman table with peach planks.$(br2)Sneak and use on a solid wall or floor to repel zombies within six blocks. Sealed, escorted and curing zombies may pass. Sneak and use empty-handed to reclaim.'][i])]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/earth_shrine.json',dict(name=['土地庙与镇宅符','Earth Shrines'][i],category=M+'basics',icon=M+'house_ward',sortnum=7,pages=pages))


def generate():
    structure()
    recipes()
    models()
    icons()
    localized()


if __name__ == '__main__':
    generate()
