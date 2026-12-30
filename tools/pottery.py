"""Generate the blue-green water jar and plum-blossom planter, recipes and book."""
from random import Random
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, write
from relics import part
from wildlife import localize, recipe, tag

JAR, POT = 'water_jar', 'large_flower_pot'
B = M + 'block/'


def textures():
    def save(key, im, grain=5):
        rng = Random(key)
        for y in range(im.height):
            for x in range(im.width):
                n = rng.randint(-grain, grain)
                im.putpixel((x, y), tuple(max(0, min(255, v+n)) for v in im.getpixel((x, y))))
        im.save(A/f'textures/block/pottery_{key}.png')

    for key, color in [('foot','#34282a'), ('jade','#416d69'), ('inside','#244946'),
                       ('lip','#78a49a'), ('clay','#af5232'), ('ochre','#dd9053'), ('soil','#67422e')]:
        im = Image.new('RGB',(16,16),color)
        if key == 'soil':
            d = ImageDraw.Draw(im)
            rng = Random(71)
            for _ in range(51):
                x,y = rng.randrange(16), rng.randrange(16)
                d.line((x,y,x+1,y),rng.choice(['#493026','#946245','#543326','#b27d51']))
        save(key,im,8)

    # A pale moon, two ridges and a few white strokes reflected in the lake.
    im = Image.new('RGB',(32,20),'#397277')
    d = ImageDraw.Draw(im)
    d.rectangle((0,0,31,2),fill='#214949');d.line((0,1,31,1),'#d4ad67')
    d.ellipse((18,4,24,10),fill='#ffe4a4')
    d.polygon([(0,9),(5,7),(8,9),(13,5),(20,12),(28,6),(31,9),(31,15),(0,15)],'#91bdb1')
    d.polygon([(0,8),(4,10),(6,9),(12,12),(15,12),(8,8),(10,11),(0,6)],'#447d7b')
    d.polygon([(0,8),(6,11),(11,8),(17,13),(26,9),(29,11),(31,9),(31,16),(0,16)],'#255458')
    d.rectangle((0,14,31,19),fill='#477f7e')
    for y,x,w in [(13,13,9),(14,3,7),(14,18,8),(15,13,4),(16,20,4),(15,27,4)]:
        d.line((x,y,x+w,y),'#c7d8b4')
    d.rectangle((0,17,31,19),fill='#214543');d.line((0,18,31,18),'#cda964')
    save('lake',im.resize((32,32),Image.Resampling.NEAREST),3)
    im = Image.new('RGB',(16,16),'#398399');d=ImageDraw.Draw(im)
    d.rectangle((0,0,15,15),outline='#205b71');d.rectangle((1,1,14,14),outline='#30778b')
    for x,y,r in [(3,4,4),(2,5,1),(9,10,4),(7,11,2),(10,3,2),(5,8,2)]:
        d.line((x,y,x+r,y),'#a0d7d2' if r>=3 else '#69b4bf')
    save('water',im,3)
    im=Image.new('RGB',(32,10),'#ad4f36');d=ImageDraw.Draw(im)
    d.line((0,0,31,0),'#7e362a');d.line((0,9,31,9),'#6d352b')
    d.line([(0,7),(5,5),(9,6),(16,3),(22,6),(26,6),(31,2)],'#522f2a',width=2)
    d.line([(5,6),(8,2),(11,2)],'#522f2a');d.line([(20,5),(24,2),(28,2)],'#522f2a')
    for x,y in [(4,5),(10,3),(15,6),(21,4),(27,5)]:
        d.rectangle((x-1,y-2,x+1,y+2),fill='#ffe6c3');d.rectangle((x-2,y-1,x+2,y+1),fill='#f7d4ab')
        d.point((x,y),'#ad5526')
    save('plum',im.resize((32,16),Image.Resampling.NEAREST),4)


def model(name, parts, particle):
    used = {face['texture'][1:] for p in parts for face in p['faces'].values()}
    tiles = {k:B+'pottery_'+k for k in sorted(used)}
    tiles['particle']=B+'pottery_'+particle
    write(A/f'models/block/{name}.json',dict(parent=V+'block/block',textures=tiles,elements=parts))


def models():
    # Leave the mouth open so the surface can be seen at all three heights.
    jar = [part([3,0,3],[13,1,13],'foot'), part([2,1,2],[14,2,14],'jade'),
           part([1,2,1],[15,3,15],'inside')]
    for lo,hi,edge,inner,outer,top in [(3,12,1,2,'lake','jade'),(12,14,0,2,'jade','lip')]:
        for side,begin,end in [
            ('north',[edge,lo,edge],[16-edge,hi,inner]),('south',[edge,lo,16-inner],[16-edge,hi,16-edge]),
            ('west',[edge,lo,inner],[inner,hi,16-inner]),('east',[16-inner,lo,inner],[16-edge,hi,16-inner])]:
            wall=part(begin,end,'inside')
            wall['faces'][side]['texture']='#'+outer
            wall['faces']['up']['texture']='#'+top
            # The short edges across the rim are also glazed.
            if side in ('north','south'):
                for short in ('west','east'): wall['faces'][short]['texture']='#jade'
            jar.append(wall)
    model(JAR,jar,'jade')
    variants=[dict(apply=dict(model=B+JAR))]
    for level,y in enumerate((6,9,12.5),1):
        surface=part([2,y-.25,2],[14,y,14],'water')
        surface['faces']={'up':surface['faces']['up']}
        name=JAR+'_'+str(level)
        model(name,[surface],'water')
        variants.append(dict(when=dict(level=str(level)),apply=dict(model=B+name)))
    write(A/f'blockstates/{JAR}.json',dict(multipart=variants))

    pot = [part([x,0,z],[x+3,1,z+3],'foot') for x in (2,11) for z in (2,11)]
    pot.append(part([2,1,2],[14,1.5,14],'ochre'))
    body = part([2,1.5,2],[14,5,14],'clay')
    for side in ('north','south','west','east'): body['faces'][side]['texture']='#plum'
    pot.append(body)
    for lo,hi in [(1,2.5),(13.5,15)]:
        pot.append(part([1,5,lo],[15,6,hi],'ochre'))
        pot.append(part([lo,5,2.5],[hi,6,13.5],'ochre'))
    pot.append(part([2.5,5,2.5],[13.5,5.25,13.5],'soil'))
    model(POT,pot,'clay')
    write(A/f'blockstates/{POT}.json',dict(variants={'':dict(model=B+POT)}))
    for name in (JAR,POT):
        gui=dict(rotation=[31,211,0],translation=[0,3 if name==POT else .6,0],scale=[.77 if name==POT else .69]*3)
        write(A/f'models/item/{name}.json',dict(parent=B+name,display=dict(gui=gui)))


def resources():
    tag('block','mineable/pickaxe',[JAR,POT])
    for name,rows in [(JAR,3),(POT,2)]:
        functions=[]
        if name==JAR:
            # Keep empty jars stackable with newly crafted ones.
            condition=dict(condition=V+'block_state_property',block=M+JAR,properties=dict(level=dict(min='1')))
            functions.append(dict(function=V+'copy_state',block=M+JAR,properties=['level'],conditions=[condition]))
        functions.append(dict(function=V+'explosion_decay'))
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=functions))
        recipe(name,dict(type=V+'crafting_shaped',category='building',pattern=['b b']*(rows-1)+['bbb'],
                         key={'b':dict(item=V+'brick')},result=dict(id=M+name,count=1)),V+'brick')
    localize({'block.water_jar':('水缸','Water Jar'), 'block.large_flower_pot':('大型花盆','Large Flower Pot'),
              'pottery.water_level':('缸中存水 %s / 3 瓶','Water in jar: %s / 3 bottles')})
    for locale,i in [('zh_cn',0),('en_us',1)]:
        name=['水缸与花盆','Garden Pottery'][i]
        intro=['用红砖砌成凹字形。七块做水缸，五块做大型花盆。放在坚实的地面上。$(br2)一缸盛一桶水，分三瓶。空缸可倒入一桶，满缸可取走一桶。水量不足一桶时，用水瓶添水或拿玻璃瓶取水。用镐采回水缸，余水会留在缸里。$(br2)手持竹子、桃木树苗或花卉右键栽入，空手右键取回。每盆一株，盆中植物不会长大。',
               'Set both on solid ground.$(br2)A jar holds one bucket or three bottles. Use a bucket only on a full or empty jar. Use bottles for smaller amounts. Mine the jar to move it with its water.$(br2)Plant bamboo, a peach sapling or a flower. It stays small. Use an empty hand to take it out.'][i]
        pages=[dict(type='patchouli:text',title=name,text=intro),dict(type='patchouli:crafting',recipe=M+JAR,recipe2=M+POT)]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/pottery.json',dict(name=name,category=M+'basics',icon=M+JAR,sortnum=36,pages=pages))


def generate():
    textures()
    models()
    resources()


if __name__=='__main__':
    generate()
