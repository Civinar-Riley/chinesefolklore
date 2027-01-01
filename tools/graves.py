"""Graves, weathered stonework and offerings. Each pool chooses one complete site."""
import random
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, Court, read, write, box


LAYOUTS = {1: [(4, 4)], 3: [(3, 5), (7, 4), (11, 5)],
           4: [(4, 4), (10, 4), (3, 10), (11, 10)],
           5: [(3, 5), (7, 4), (11, 5), (3, 11), (11, 11)]}


def layout(count, coffin, barrel):
    c = Court(0, False)
    c.width, c.depth = (9, 9) if count == 1 else (15, 12 if count == 3 else 17)
    put, mid, end = c.put, c.width // 2, c.depth - 1
    rng = random.Random(197 + count)
    for x in range(c.width):
        for z in range(c.depth):
            dx = abs(x - mid)
            if dx == mid and (z < 2 or z > end-2):
                continue
            for y in range(1, 6):
                put(x,y,z,V+'air')
            put(x,0,z,V+'grass_block')
            if z > 5 and dx < 2:
                put(x,0,z,rng.choice(['bluestone', 'mossy_blue_bricks', V+'gravel', 'cracked_blue_bricks']))
            elif rng.random() < .30:
                put(x,1,z,V+rng.choice(['fern', 'short_grass', 'short_grass', 'oxeye_daisy', 'azure_bluet']))
            if count > 1 and ((dx == mid-1 and 1 <= z <= end-2) or (z in (1, end-2) and 2 < dx < mid-1) or (z == 1 and dx <= 2)):
                if rng.random() < .28:
                    put(x,1,z,'bluestone_slab')
                else:
                    put(x,1,z,rng.choice(['mossy_blue_bricks','cracked_blue_bricks']))
                    put(x,2,z,'wall_cap',facing='east' if dx == mid-1 else 'south')
    if count > 1:
        for x in (mid-2, mid+2):
            put(x,1,end-2,'meander_stone_bricks')
            put(x,2,end-2,'cloud_stone_bricks')
            put(x,3,end-2,V+'lantern')
            put(x,1,end-1,'bluestone_stairs',facing='north')
        for x in (2, c.width-3):
            for z in (2,3,end-3):
                put(x,1,z,V+'spruce_leaves',persistent=True,distance=1)
            put(x,2,2,V+'spruce_leaves',persistent=True,distance=1)
    for i,(x,z) in enumerate(LAYOUTS[count]):
        for dz in (-2,-1):
            put(x,1,z+dz,'grave_soil')
            for side in (-1,1):
                put(x+side,1,z+dz,V+'mossy_cobblestone_slab' if rng.randrange(3) else V+'stone_brick_slab')
        put(x,1,z,'meander_stone_bricks')
        put(x,2,z,'gravestone',facing='south')
        put(x,0,z,'bluestone')
        put(x,1,z+1,'stone_offering_stand')
        put(x,2,z+1,'ritual_candle',candles=1+i%3,lit=i%2==0)
        put(x+1,1,z,V+'oxeye_daisy')
        put(x-1,1,z,V+'fern')
        if coffin and i == 0:
            for head in (True,False):
                put(x,1,z-1-int(head),'wooden_coffin',None if head else dict(id=M+'coffin'),
                    upright=False,head=head,open=False,facing='north',seal=0)
                put(x,0,z-1-int(head),'grave_soil')
    if barrel:
        put(mid+2,1,5,V+'barrel',dict(id=V+'barrel',LootTable=M+'chests/grave'),facing='up',open=False)
    return c


def structures():
    sites = []
    for name, counts, weight in [('lonely_grave', (1,), 3), ('small_cemetery', (3,4,5), 2)]:
        sites.append(dict(structure=M+name,weight=weight))
        elements = []
        for count in counts:
            # Independent Bernoulli(1/4) draws compiled into 9:3:3:1 template weights.
            for coffin,barrel in [(False,False),(True,False),(False,True),(True,True)]:
                variant = str(count) + ('_coffin' if coffin else '') + ('_barrel' if barrel else '')
                court=layout(count,coffin,barrel)
                if count==1:
                    places=[(2,1,5)]
                else:
                    places=[(x,1,court.depth-5) for x in (4,6,8,10)]
                figures=court.paper_display(places,None)
                court.save(variant,name,height=6,entities=figures)
                elem = dict(element_type=V+'single_pool_element',location=M+name+'/'+variant,
                            projection='rigid',processors=V+'empty')
                elements.append(dict(weight=(1 if coffin else 3)*(1 if barrel else 3),element=elem))
        write(D/f'worldgen/template_pool/{name}.json',dict(name=M+name,fallback=V+'empty',elements=elements))
        settings=read(D/'worldgen/structure/earth_shrine.json')
        settings.update(biomes='#'+M+'has_structure/graves',start_pool=M+name)
        write(D/f'worldgen/structure/{name}.json',settings)
    write(D/'tags/worldgen/biome/has_structure/graves.json',read(D/'tags/worldgen/biome/has_structure/earth_shrine.json'))
    placement=dict(type=V+'random_spread',spacing=22,separation=10,salt=271228715,
                   exclusion_zone=dict(other_set=M+'earth_shrine',chunk_count=3))
    write(D/'worldgen/structure_set/graves.json',dict(structures=sites,placement=placement))
    def offer(item,lo,hi):
        return dict(type=V+'item',name=M+item,functions=[dict(function=V+'set_count',count=dict(type=V+'uniform',min=lo,max=hi))])
    write(D/'loot_table/chests/grave.json',dict(type=V+'chest',pools=[
          dict(rolls=1,entries=[offer('joss_paper',2,8),offer('incense',1,4)])]))


def recipes():
    for name, count, pattern, x, y in [
            ('gravestone',1,None,'stone','stone_slab'),
            ('stone_offering_stand',1,['yy','xx','xx'],'stone_bricks','stone_slab'),
            ('joss_paper',8,['x','y','x'],'paper','yellow_dye'),
            ('grave_soil',2,None,'dirt','bone_meal')]:
        result=dict(id=M+name,count=count)
        if pattern:
            recipe=dict(type=V+'crafting_shaped',pattern=pattern,key=dict(x=dict(item=V+x),y=dict(item=V+y)),result=result)
        else:
            recipe=dict(type=V+'crafting_shapeless',ingredients=[dict(item=V+i) for i in [x]*(4 if name=='gravestone' else 2)+[y]],result=result)
        write(D/f'recipe/{name}.json',recipe)
        when=dict(trigger=V+'inventory_changed',conditions=dict(items=[dict(items=V+x)]))
        write(D/f'advancement/recipes/{name}.json',dict(parent=V+'recipes/root',criteria=dict(material=when),rewards=dict(recipes=[M+name])))
    for tool, names in [('pickaxe',['gravestone','stone_offering_stand']),('shovel',['grave_soil'])]:
        path=D.parent/f'minecraft/tags/block/mineable/{tool}.json'
        tag=read(path) if path.exists() else dict(replace=False,values=[])
        for name in names:
            if M+name not in tag['values']: tag['values'].append(M+name)
            drop=read(D/'loot_table/blocks/talisman_table.json')
            drop['pools'][0]['entries'][0]['name']=M+name
            write(D/f'loot_table/blocks/{name}.json',drop)
        write(path,tag)


def models():
    rng = random.Random(432)
    soil = Image.new('RGB',(16,16))
    p=ImageDraw.Draw(soil)
    for y in range(16):
        for x in range(16):
            p.point((x,y),rng.choice(['#695140','#735840','#533d35','#81664b','#735840']))
    for x,y in [(2,3),(7,10),(13,6),(12,13)]:
        p.line((x,y,x+2,y,x+2,y+1),'#352c2c'); p.line((x,y-1,x+1,y-1),'#a5997b')
    soil.save(A/'textures/block/grave_soil.png')
    # The recessed tablet carries a pair of hand-drawn, faded gold characters (之墓).
    ins=Image.new('RGB',(16,32),'#354045'); p=ImageDraw.Draw(ins)
    for i in range(64): p.point((rng.randrange(16),rng.randrange(32)),rng.choice(['#30393f','#515657']))
    p.rectangle((0,0,15,31),outline='#929180'); p.rectangle((1,1,14,30),outline='#232e33')
    for line in [(7,4,8,5),(4,7,11,7,6,12,4,11,3,13),(5,12,9,14,12,14),
                 (3,17,12,17),(6,16,6,18),(10,16,10,18),(5,19,10,19,10,23,5,23,5,19),
                 (5,21,10,21),(3,24,12,24),(7,23,4,26,3,26),(9,24,11,26,12,26),
                 (6,26,10,26),(8,25,8,28),(4,28,11,28)]: p.line(line,'#d5bb7c')
    ins.resize((32,32),Image.Resampling.NEAREST).save(A/'textures/block/epitaph.png')
    tex=dict(particle=M+'block/bluestone',stone=M+'block/bluestone',trim=M+'block/polished_bluestone',
             carved=M+'block/meander_stone_bricks',dark=M+'block/mossy_blue_bricks')
    slab=[box([1,0,3],[15,2,13],'dark'),box([2,2,4],[14,3,12],'trim'),
          box([3,3,5],[13,13,11],'stone'),box([2.5,13,4.5],[13.5,14,11.5],'trim'),
          box([3,14,5],[13,15,11],'stone'),box([5,15,5],[11,16,11],'stone')]
    slab.append({'from':[5,3,4.9],'to':[11,13,5],'faces':{'north':dict(texture='#tablet',uv=[0,0,16,16])}})
    for x in (3,12): slab.append(box([x,3,4.6],[x+1,13,5],'trim'))
    write(A/'models/block/gravestone.json',dict(textures=dict(tex,tablet=M+'block/epitaph'),elements=slab))
    stand=[box([1,0,2],[15,2,14],'dark'),box([2,2,3],[14,3,13],'stone'),
           box([1,10,2],[15,12,14],'carved'),box([1,12,1],[15,13,15],'dark'),box([0,13,0],[16,16,16],'trim')]
    for x in (2,10): stand.append(box([x,3,3],[x+4,10,13],'stone'))
    write(A/'models/block/stone_offering_stand.json',dict(textures=tex,elements=stand))
    write(A/'models/block/grave_soil.json',dict(parent=V+'block/cube_all',textures=dict(all=M+'block/grave_soil')))
    for name in ('gravestone','stone_offering_stand','grave_soil'):
        model=M+'block/'+name
        variants={'':dict(model=model)}
        if name=='gravestone':
            variants={'facing='+face:dict(model=model,y=90*i) for i,face in enumerate(['north','east','south','west'])}
        write(A/f'blockstates/{name}.json',dict(variants=variants))
        write(A/f'models/item/{name}.json',dict(parent=model))
    im=Image.new('RGBA',(16,16)); p=ImageDraw.Draw(im)
    for n in (4,2,0):
        p.rectangle((1+n,5-n,10+n,15-n),'#774423');p.rectangle((2+n,6-n,9+n,14-n),'#fde4a2')
    p.rectangle((7,3,12,9),'#cb8223'); p.rectangle((8,4,11,8),'#ffe34b');p.rectangle((9,5,10,6),'#b75721')
    im.save(A/'textures/item/joss_paper.png')
    write(A/'models/item/joss_paper.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/joss_paper')))


def guide():
    names={'block.gravestone':('墓碑','Gravestone'),'block.grave_soil':('坟土','Grave Soil'),
           'block.stone_offering_stand':('石制供台','Stone Offering Stand'),'item.joss_paper':('纸钱','Joss Paper'),
           'structure.lonely_grave':('荒坟','Lonely Grave'),'structure.small_cemetery':('小型墓地','Small Cemetery')}
    for i,locale in enumerate(('zh_cn','en_us')):
        path=A/f'lang/{locale}.json'; lang=read(path)
        for k,v in names.items(): lang[k.replace('.','.chinese_folklore.',1)]=v[i]
        write(path,lang)
        pages=[dict(type='patchouli:text',text=[
            '穿过林子，若看见一方青石碑和一盏红烛，附近可能还有别的墓。荒坟只有一座墓。小型墓地有三至五座，入口立着两盏灯。$(br2)每处各有四分之一的机会留下空木棺或木桶，两者可以同时出现。桶里有二至八张纸钱或一至四支香。',
            'Look for weathered stone and red candles. A lonely grave stands alone. Two lamps mark a cemetery of three to five graves.$(br2)Each site has separate one-in-four chances of an empty wooden coffin and a barrel. Look inside for 2–8 sheets of joss paper or 1–4 sticks of incense.'][i]),
            dict(type='patchouli:crafting',recipe=M+'gravestone',recipe2=M+'grave_soil'),
            dict(type='patchouli:crafting',recipe=M+'stone_offering_stand',recipe2=M+'joss_paper')]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/graves.json',dict(name=['荒坟与墓地','Graves and Cemeteries'][i],category=M+'basics',icon=M+'gravestone',sortnum=9,pages=pages))


def generate():
    structures()
    models()
    recipes()
    guide()
    from grave_events import generate as encounters
    encounters()


if __name__ == '__main__':
    generate()
