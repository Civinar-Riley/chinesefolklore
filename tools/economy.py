"""The mint, coin mold, belt pouch and steamed buns."""
import json
import random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
A = ROOT/'assets/chinese_folklore'
D = ROOT/'data/chinese_folklore'
M = 'chinese_folklore:'
V = 'minecraft:'


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False)+chr(10), encoding='utf8')


def read(path):
    return json.loads(path.read_text(encoding='utf8'))


def recipes():
    for name, pattern, ingredients, unlock in [
        ('coin_mint', ['SCS','CFC','SCS'], dict(S=V+'stone_bricks', C=V+'copper_ingot', F=V+'furnace'), V+'copper_ingot'),
        ('coin_mold', ['III','ICI','III'], dict(I=V+'iron_ingot', C=M+'copper_coin'), M+'copper_coin'),
        ('coin_pouch', ['L L','SCS'], dict(L=V+'leather', S=V+'string', C=M+'copper_coin'), M+'copper_coin'),
        ('mantou', None, ['wheat','wheat','sugar'], V+'wheat')]:
        if pattern:
            recipe = dict(type=V+'crafting_shaped', pattern=pattern, key={k:dict(item=v) for k,v in ingredients.items()}, result=dict(id=M+name))
        else:
            recipe = dict(type=V+'crafting_shapeless', ingredients=[dict(item=V+n) for n in ingredients], result=dict(id=M+name, count=2))
        write(D/'recipe'/f'{name}.json', recipe)
        condition = dict(trigger=V+'inventory_changed', conditions=dict(items=[dict(items=unlock)]))
        write(D/'advancement/recipes'/f'{name}.json', dict(parent=V+'recipes/root', criteria=dict(material=condition), rewards=dict(recipes=[M+name])))
    write(D/'curios/entities/coin_pouch.json', dict(entities=[V+'player'],slots=['belt']))
    write(ROOT/'data/curios/tags/item/belt.json',dict(replace=False,values=[M+'coin_pouch']))
    pick = ROOT/'data/minecraft/tags/block/mineable/pickaxe.json'
    tags = read(pick)
    if M+'coin_mint' not in tags['values']:
        tags['values'].append(M+'coin_mint')
    write(pick,tags)
    loot = read(D/'loot_table/blocks/talisman_table.json')
    loot['pools'][0]['entries'][0]['name'] = M+'coin_mint'
    write(D/'loot_table/blocks/coin_mint.json',loot)


def box(lo, hi, texture):
    return dict({'from':lo, 'to':hi}, faces={k:dict(texture='#'+texture) for k in ('north','east','south','west','up','down')})


def textures():
    icon = Image.new('RGBA',(18,18))
    ink = ImageDraw.Draw(icon)
    ink.polygon([(1,5),(9,1),(16,5),(15,12),(9,17),(2,12)],fill='#672722',outline='#ffcc70')
    ink.ellipse((5,4,13,12),fill='#efab45',outline='#fff0ad')
    ink.rectangle((8,7,10,9),fill='#632727')
    ink.line((9,12,9,15),fill='#eaa443')
    icon.save(A/'textures/mob_effect/prayer.png')
    rng = random.Random(20261228)
    for name, color in [('copper',(180,96,52)),('gold',(233,162,64)),('shadow',(58,37,34)),('ash',(58,64,72)),
                        ('cloth',(131,59,32)),('silk',(173,38,26)),('teal',(60,110,102))]:
        tex = Image.new('RGB',(16,16))
        for y in range(16):
            for x in range(16):
                offset = rng.randrange(-12,13) + (9 if (x+y)%4 == 0 else 0)
                tex.putpixel((x,y),tuple(v+offset for v in color))
        tex.save(A/'textures/block'/('mint_'+name+'.png'))
    for lit in [False,True]:
        tex = Image.new('RGB',(16,16),'#2a1b20')
        d = ImageDraw.Draw(tex)
        for x in range(16):
            h = rng.choice([6,9,12,14,7])
            for y in range(16):
                c = ['#3b2020','#8a2415','#e75014','#ff9f22','#ffe980'][min(4,max(0,(h+y-11)//4))] if lit else rng.choice(['#211d24','#28232c','#2f262d'])
                d.point((x,y),c)
        tex.save(A/'textures/block'/(('mint_fire' if lit else 'mint_dark')+'.png'))
    for name, pattern, palette in [
        ('mantou', ['      oooo      ','    oowwwwoo    ','   owwwwwwwho   ','  owwwwwwwwwho  ',' owwwwwwwwwwhho ',' owwwwwwwwwwhho ','owwwwwwwwwwhhhbo','owwwwwwwwhhhhbbo','ohhhhhhhhhhhbbbo',' obbbbbbbbbbbao ','  ooaaaaaaaaoo  ','    oooooooo    '],
         dict(o='6d4434',w='fff7dc',h='f5d69a',b='e4ae70',a='ae7044')),
        ('coin_mold', ['       oo       ','     ooaaaoo    ','   oowwhhaaoo   ',' oowwhhbbhhaaoo ','owhhbbggrbbhhaao','ohbbggooooggbbao','ohbgoowwaaoogbao','ohbroohhbaoorgao','oahbrroooorrbhao','obaahbrrrrbhaabo',' oobbahhhhaabbo ','   oobbaabboo   ','     oobboo     ','       oo       '],
         dict(o='252337',w='f1ffff',h='bccbd0',b='566072',a='8896a7',g='f9bc5a',r='a35130')),
        ('coin_pouch', ['    oo  ooo     ','   ohhoohhbo    ','    ohhhbao oo  ','    orrrrooaro  ','   oggggggorrro ','  ohhbbbaabo ro ',' ohhbbgggbbao o ',' ohbbgwwggbao   ','ohbbgwbbbggaao  ','ohbbggbbbggaao  ','ohbbagggggaaao  ',' obbaagggaaao   ',' oabaaabbaabo   ','  ooaaaaaaoo    ','    oooooo      '],
         dict(o='361d24',h='da8c50',b='a65432',a='753222',g='ecaa38',w='fff3a1',r='eb3924'))]:
        im = Image.new('RGBA',(16,16))
        for y,row in enumerate(pattern):
            for x,c in enumerate(row):
                if c != ' ':
                    im.putpixel((x,y+(16-len(pattern))//2), tuple(bytes.fromhex(palette[c]))+(255,))
        im.save(A/'textures/item'/f'{name}.png')
        if name!='coin_pouch':
            write(A/'models/item'/f'{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))


def models():
    tex = {n:M+'block/mint_'+n for n in ('copper','gold','shadow','ash','cloth','silk','teal')}
    tex.update(particle=M+'block/blue_bricks',brick=M+'block/blue_bricks')
    # An inset firebox, a stepped copper rim and the square eye of a cash coin on top.
    parts = [box([0,0,0],[16,2,16],'ash'),box([.5,2,.5],[15.5,13,15.5],'brick'),
             box([0,13,0],[16,14,16],'copper'),box([.5,14,.5],[15.5,15,15.5],'ash'),
             box([3,3,.25],[13,9,.5],'fire'), box([2,2,0],[14,3,.5],'gold'),
             box([2,9,0],[14,10,.5],'gold'),box([3,10,0],[13,11,.5],'copper'),
             box([5,11,0],[11,12,.5],'teal'),box([6,15,6],[10,15.125,10],'shadow')]
    for x in (2,13): parts.append(box([x,3,0],[x+1,9,.5],'copper'))
    for x in (4,7.5,11): parts.append(box([x,3,.05],[x+1,6,.25],'shadow'))
    for x in (0,14):
        for z in (0,14):
            parts.append(box([x,2,z],[x+2,13,z+2],'copper'))
            parts.append(box([x-.025,10,z-.025],[x+2.025,11,z+2.025],'gold'))
    for a,b in [(3,5),(11,13)]:
        parts.append(box([a,15,5],[b,16,11],'copper'))
        parts.append(box([5,15,a],[11,16,b],'gold'))
    for a,b in [(5,6),(10,11)]:
        parts.append(box([a,15,5],[b,16,11],'gold'))
        parts.append(box([6,15,a],[10,16,b],'copper'))
    variants={}
    for lit in (False,True):
        name='coin_mint'+('_lit' if lit else '')
        model = dict(parent=V+'block/block',textures=dict(tex,fire=M+'block/mint_'+('fire' if lit else 'dark')),elements=parts)
        write(A/'models/block'/f'{name}.json',model)
        for i,facing in enumerate(['north','east','south','west']):
            variants[f'facing={facing},lit={str(lit).lower()}']=dict(model=M+'block/'+name,y=i*90)
    write(A/'blockstates/coin_mint.json',dict(variants=variants))
    write(A/'models/item/coin_mint.json',dict(parent=M+'block/coin_mint'))
    sack = [box([4,1,5],[12,3,11],'shadow'),box([3,2,4],[13,9,12],'cloth'),box([4,9,5],[12,11,11],'cloth'),
            box([5,11,6],[11,13,10],'silk'),box([4,13,5],[12,15,11],'cloth'),box([4,11.5,5],[12,12.5,11],'gold'),
            box([12,8,5],[13,12,6],'silk'),box([11.75,6,4.75],[13.25,8,6.25],'gold')]
    for z in (3.5,12):
        for x in (5,9): sack.append(box([x,4,z],[x+2,8,z+.5],'gold'))
        for y in (3,8): sack.append(box([6,y,z],[10,y+1,z+.5],'gold'))
    write(A/'models/item/coin_pouch.json',dict(loader='neoforge:separate_transforms',base=dict(parent=V+'block/block',textures=tex,elements=sack),
          perspectives=dict(gui=dict(parent=V+'item/generated',textures=dict(layer0=M+'item/coin_pouch')))))


def guide():
    write(D/'tags/entity_type/supernatural.json', dict(replace=False,values=read(D/'tags/entity_type/zombie_like.json')['values']))
    labels={
        'effect.chinese_folklore.prayer':('祈福护佑','Prayer of Protection'),
        'fuzhou.chinese_folklore.rite3':('基础祈福','Pray'),
        'economy.chinese_folklore.lit_stick':('燃香','Lit incense'),
        'economy.chinese_folklore.self':('为自己祈福','Bless yourself'),
        'economy.chinese_folklore.prayer_hint':('十分钟内，受到的志怪伤害降低百分之五。先扣腰间钱袋，再扣背包散钱。','Take 5%% less damage from spirits for 10 minutes. Coins come from your belt first, then your inventory.'),
        'item.chinese_folklore.mantou':('馒头','Steamed Bun'),
        'item.chinese_folklore.coin_mold':('铁制铸钱模具','Iron Coin Mold'),
        'block.chinese_folklore.coin_mint':('铸钱炉','Coin Mint'),
        'item.chinese_folklore.coin_pouch':('钱袋','Coin Pouch'),
        'key.chinese_folklore.pouch':('打开腰间钱袋','Open equipped coin pouch'),
        'economy.chinese_folklore.balance':('铜钱  %s / 576','Coins  %s / 576'),
        'economy.chinese_folklore.hint':('右键打开，佩戴在腰间可自动收钱','Right-click to open. Equip on your belt to collect coins.'),
        'economy.chinese_folklore.copper':('铜锭','Copper'),
        'economy.chinese_folklore.mold':('模具','Mold'),
        'economy.chinese_folklore.fuel':('燃料','Fuel'),
        'economy.chinese_folklore.batch':('每批 %s 枚','%s per batch'),
        'economy.chinese_folklore.wear':('耐久  %s / 256','Uses  %s / 256'),
        'economy.chinese_folklore.no_mold':('请放入模具','Insert mold'),
        'economy.chinese_folklore.coins_only':('只收铜钱','Copper coins only')}
    for i,locale in enumerate(['zh_cn','en_us']):
        path=A/'lang'/f'{locale}.json'
        lang=read(path)
        lang.update({k:v[i] for k,v in labels.items()})
        write(path,lang)
        pages=[dict(type='patchouli:text',text=[
            '打败清朝僵尸或搜寻义庄箱子，留好第一枚铜钱。用八个铁锭围住它做成模具，放入铸钱炉。$(br2)一块煤炭配八个铜锭可铸三十二枚。每批用五秒，消耗一点模具耐久。用铁砧和铁锭修复模具。',
            'Save your first coin from a Qing zombie or a mortuary chest. Surround it with eight iron ingots to make a mold.$(br2)One coal and eight copper ingots yield 32 coins. Each batch takes five seconds and costs one mold use. Repair the mold on an anvil with iron.'][i]),
            dict(type='patchouli:crafting',recipe=M+'coin_mold',recipe2=M+'coin_mint'),
            dict(type='patchouli:text',text=[
            '漏斗从顶部送铜，侧面送燃料，底部取钱。模具要亲手装卸。材料不足或放不下整批时，炉火暂停。$(br2)右键背包里的钱袋可存取铜钱。装到腰带槽后，拾取的铜钱优先入袋，装满后进背包。按$(k:key.chinese_folklore.pouch)打开腰间钱袋。',
            'Feed copper from above and fuel from either side. Collect coins below. Fit the mold by hand. Missing supplies or a full output pause the mint.$(br2)Right-click a pouch in your inventory. Equip it in the belt slot to collect coins first. Overflow goes to your inventory. Press $(k:key.chinese_folklore.pouch) to open it.'][i]),
            dict(type='patchouli:crafting',recipe=M+'coin_pouch',recipe2=M+'mantou')]
        pages.append(dict(type='patchouli:text',text=[
            '在供桌旁点一支香，潜行空手打开供桌，选择基础祈福。五秒后消耗一支燃香和两枚铜钱，先用腰间钱袋，再用背包散钱。十分钟内受到的志怪伤害降低百分之五。中途关闭界面不会扣款。',
            'Light incense by an altar. Sneak and interact empty-handed, then select Pray. After five seconds, one burning stick and two coins grant ten minutes of protection from spirits. Close the menu early to cancel for free.'][i]))
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/coins.json',dict(name=['第一枚铜钱','Your First Coin'][i],category=M+'basics',icon=M+'coin_pouch',sortnum=6,pages=pages))


def generate():
    recipes()
    textures()
    models()
    guide()


if __name__ == '__main__':
    generate()
