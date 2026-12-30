"""Original peachwood whisk and eight-trigram luopan, with recipes and bilingual guide."""
from PIL import Image,ImageDraw
import math
from mortuary import A,D,M,V,read,write
from relics import part
from wildlife import tag

def textures():
    for name,color in [('wood',(105,55,35)),('silk',(229,225,207)),('gold',(195,147,65)),('red',(137,35,31))]:
        im=Image.new('RGB',(16,16),color);p=ImageDraw.Draw(im)
        for x in range(16):
            for y in range(16):
                n=((x*13+y*3)%9-4) if name!='silk' else ((x%3)*12-12)
                p.point((x,y),tuple(max(0,min(255,c+n)) for c in color))
        im.save(A/f'textures/item/field_{name}.png')
    im=Image.new('RGB',(64,64),'#533329');p=ImageDraw.Draw(im)
    for r,color in [(31,'#211e23'),(30,'#d8b675'),(28,'#5f3a2b'),(27,'#ab7e43'),(24,'#e5d2a1'),(23,'#322b27'),(15,'#cfb47a'),(14,'#40352d'),(10,'#f0e3bd')]:
        p.ellipse((32-r,32-r,32+r,32+r),fill=color)
    for i in range(32):
        a=i*math.pi/16;lo=26 if i%4 else 25
        p.line((32+lo*math.sin(a),32-lo*math.cos(a),32+29*math.sin(a),32-29*math.cos(a)),fill='#f3dca0')
    for i,pattern in enumerate([7,3,5,1,0,4,2,6]):
        a=i*math.pi/4;dx,dy=math.cos(a),math.sin(a)
        for row in range(3):
            radius=17+row*2
            for start,end in ([(-3,-1),(1,3)] if not pattern&(1<<row) else [(-3,3)]):
                p.line([(round(32+radius*dy+x*dx),round(32-radius*dx+x*dy)) for x in [start,end]],fill='#efdbaf')
    p.line((32,23,32,41),fill='#8d7562');p.line((23,32,41,32),fill='#8d7562')
    p.polygon([(32,21),(28,35),(32,32),(36,35)],fill='#b72c27');p.polygon([(32,43),(28,29),(32,32),(36,29)],fill='#465459');p.ellipse((30,30,34,34),fill='#f1cf75')
    im.save(A/'textures/item/field_dial.png')
    for name in ['taoist_whisk','luopan']:
        icon=Image.new('RGBA',(48,48));d=ImageDraw.Draw(icon)
        if name=='luopan':icon.alpha_composite(im.convert('RGBA').resize((43,43),Image.Resampling.NEAREST),(2,3))
        else:
            d.line((12,40,30,19),fill='#342520',width=5);d.line((12,40,30,19),fill='#a36942',width=3)
            d.ellipse((25,12,36,23),fill='#be944e',outline='#4a3425',width=2)
            for i in range(12):
                x=27+i%5;y=17+i//5
                d.line([(x,y),(37+i%5,24+i//3),(34+i%9,38+i%5)],fill=['#eee9d5','#c5bca9','#fff7df'][i%3],width=2)
            d.line((11,40,8,45),fill='#a32825',width=2)
        icon.save(A/f'textures/item/{name}.png')

def models():
    tex={k:M+'item/field_'+k for k in ['wood','silk','gold','red','dial']};tex['particle']=tex['wood']
    whisk=[part([7.2,-2,7.2],[8.8,13,8.8],'wood'),part([6.8,11.5,6.8],[9.2,14,9.2],'gold'),part([7.4,-3.5,7.4],[8.6,-2,8.6],'red')]
    for i in range(9):
        x=6.2+(i%3)*1.15;z=6.5+(i//3)*1.1;bottom=1.2+(i%4)*.5
        whisk.append(part([x,13,z],[x+.8,17,z+.65],'silk'))
        whisk.append(part([x+.9,8,z+.25],[x+1.65,13,z+.9],'silk'))
        whisk.append(part([x+1.6,bottom,z+.55],[x+2.3,8,z+1.15],'silk'))
    dial=[]
    for lo,hi,inset in [(1,3,4),(3,5,2),(5,11,1),(11,13,2),(13,15,4)]:
        dial.append(part([inset,lo,6.8],[16-inset,hi,9.2],'wood','dial','wood',[inset,16-hi,16-inset,16-lo]))
    dial.extend([part([6.8,14,7.35],[9.2,16,8.65],'gold'),part([7.2,-1.7,7.6],[8.8,1,8.4],'red')])
    for name,parts in [('taoist_whisk',whisk),('luopan',dial)]:
        def transform(rotation,translation,scale):return dict(rotation=rotation,translation=translation,scale=[scale]*3)
        display=dict(ground=transform([0,0,0],[0,3,0],.4),fixed=transform([0,0,0],[0,0,0],1),head=transform([0,180,0],[0,12,0],.7))
        for hand in ['righthand','lefthand']:
            display['firstperson_'+hand]=transform([0,150,-12],[0,3.3,-2.6],.72) if name=='taoist_whisk' else transform([-27,160,0],[0,4.5,-3],.8)
            display['thirdperson_'+hand]=transform([0,90,30],[0,1.5,2],.85) if name=='taoist_whisk' else transform([65,0,0],[0,1,0],.7)
        base=dict(parent=V+'block/block',render_type=V+'cutout',textures=tex,elements=parts,display=display)
        write(A/f'models/block/field_{name}.json',base)
        write(A/f'models/item/{name}.json',{'loader':'neoforge:separate_transforms','base':base,'perspectives':{'gui':dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name))}})

def data():
    tag('item','swords',['taoist_whisk'])
    tag('item','enchantable/durability',['luopan'])
    write(D/'recipe/taoist_whisk.json',dict(type=V+'crafting_shapeless',ingredients=[dict(item=V+'stick')]+[dict(item=V+'string')]*5+[dict(item=V+'white_wool')],result=dict(id=M+'taoist_whisk',count=1)))
    write(D/'recipe/luopan.json',dict(type=V+'crafting_shaped',pattern=['PCP','CLC','PCP'],key={'P':dict(item=M+'peach_planks'),'C':dict(item=V+'copper_ingot'),'L':dict(item=V+'compass')},result=dict(id=M+'luopan',count=1)))
    for name,material in [('taoist_whisk',V+'white_wool'),('luopan',V+'compass')]:
        write(D/f'advancement/recipes/{name}.json',dict(parent=V+'recipes/root',criteria=dict(material=dict(trigger=V+'inventory_changed',conditions=dict(items=[dict(items=material)]))),rewards=dict(recipes=[M+name])))
    labels={
      'item.chinese_folklore.taoist_whisk':('拂尘','Taoist Whisk'),'item.chinese_folklore.luopan':('罗盘','Luopan'),
      'whisk_sweep':('右键挥尘：前方4格、120°击退志怪；冷却6秒，耐久−1','Use: repel spirits in a 4-block, 120° cone; 6s cooldown, 1 durability'),
      'whisk_cleanse':('潜行右键净化：仅清除志怪来源的缓慢、虚弱与惊惧；冷却15秒，耐久−2','Sneak-use: cleanse spirit-caused Slowness, Weakness and Fear; 15s cooldown, 2 durability'),
      'cleanse_empty':('没有可由拂尘净化的志怪状态','No spirit-caused effects to cleanse'),
      'cleansed':('尘秽已净，尸毒仍需驱除','Spirit afflictions cleansed; corpse poison needs a separate cure'),
      'mode':('罗盘模式：%s','Luopan mode: %s'),'evil_mode':('寻邪','Seek Spirits'),'trail_mode':('寻迹','Follow Traces'),
      'compass_hint':('潜行右键切换；右键主动探测。成功耐久−1，冷却5秒','Sneak-use to switch; use to probe. A result costs 1 durability, with a 5s cooldown'),
      'reading':('%s · %s','%s · %s'),'evil':('志怪气息','Spirit presence'),'temple':('道观线索','Taoist temple'),'mortuary':('义庄线索','Mortuary'),
      'no_evil':('已加载的32格范围内未发现志怪','No spirits within 32 loaded blocks'),
      'no_trail':('尚无本维度的道观或义庄记录；可向土地庙求线索','No temple or mortuary records in this dimension; seek a shrine clue'),
      'here':('就在附近','At this location')}
    for locale,i in [('zh_cn',0),('en_us',1)]:
        lang=read(A/f'lang/{locale}.json')
        for k,v in labels.items():lang[k if k.startswith('item.') else 'field_tools.chinese_folklore.'+k]=v[i]
        write(A/f'lang/{locale}.json',lang)
        pages=[
          ('拂尘与罗盘','Whisk and Luopan','两件法器制成即可使用，不用开光。拂尘耐久200，普通攻击伤害3，白色羊毛修复。罗盘耐久320，用铜锭修复。两者均受靛蓝道袍的耐久豁免影响。','Both tools work without consecration. The whisk has 200 durability, deals 3 ordinary attack damage and uses white wool for repairs. The luopan has 320 durability and uses copper ingots. Indigo robes can conserve either tool.'),
          ('挥尘与净化','Repel and Cleanse','右键向前方4格、120°扇形挥动，击退志怪约3格；冷却6秒，耐久−1。墙壁阻挡，尸王与受保护目标不受影响。潜行右键清除自己身上志怪来源的缓慢、虚弱、惊惧，冷却15秒，耐久−2；没有可清状态不消耗。尸毒和其他来源状态保留。','Use to repel spirits about 3 blocks in a 4-block, 120° cone. Cooldown: 6s; cost: 1 durability. Walls, corpse kings and protected targets are respected. Sneak-use cleanses your spirit-caused Slowness, Weakness and Fear for 2 durability with a 15s cooldown. No valid affliction costs nothing. Corpse poison and other sources remain.'),
          ('寻邪','Seek Spirits','潜行右键切换模式，不探测、不扣耐久。寻邪只检查32格内已加载的志怪，显示最近气息的大致方位。手持待机、背包和展示均不搜索。无目标不消耗。','Sneak-use switches modes without probing or wear. Seek Spirits checks only loaded spirits within 32 blocks and reports the nearest direction. Holding, carrying or displaying the luopan does not search. No result costs nothing.'),
          ('循迹而行','Follow Traces','寻迹只复用亲自进入并记录的道观、义庄，或土地庙给出的方位线索。探索跨区段与登录时登记已加载建筑，旧档可在建筑内主动寻迹补记。不查询未知建筑、不加载远处区块。成功探测耐久−1、冷却5秒，方向显示5秒后消失；移动后不会自动更新。','Follow Traces uses recorded temples and mortuaries, or shrine clues. Entering loaded structure sections records discoveries; use inside an older discovered site to record it. Unknown sites are never located and distant chunks are never loaded. A result costs 1 durability with a 5s cooldown. Its fixed direction disappears after 5s and never updates as you move.') ]
        entry=[]
        for zh,en,a,b in pages:entry.append(dict(type='patchouli:text',title=[zh,en][i],text=[a,b][i]))
        entry.append(dict(type='patchouli:crafting',recipe=M+'taoist_whisk',text=['白色羊毛在铁砧上每份修复50点。普通攻击伤害3，支持适配的原版剑类附魔。挥尘与净化共用这把法器的冷却。','Each white wool repairs 50 durability on an anvil. Ordinary attacks deal 3 damage. Compatible vanilla sword enchantments apply. Repelling and cleansing share the item cooldown.'][i]))
        entry.append(dict(type='patchouli:crafting',recipe=M+'luopan',text=['铜锭在铁砧上每份修复80点。支持耐久与经验修补等适配附魔。模式随物品保存；先获得土地庙线索，再用寻迹指路。','Each copper ingot repairs 80 durability on an anvil. Compatible durability enchantments include Unbreaking and Mending. The mode stays with the item. Obtain a shrine clue before following its trace.'][i]))
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/field_tools.json',dict(name=['拂尘与罗盘','Whisk and Luopan'][i],category=M+'basics',icon=M+'luopan',sortnum=27,pages=entry))

def generate():textures();models();data()

if __name__=='__main__':generate()
