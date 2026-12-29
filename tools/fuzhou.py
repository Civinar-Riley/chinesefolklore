"""Phase two illustrations, interface and handbook. Generated with tools/generate.py."""
import random
from PIL import Image, ImageDraw


def artwork(T):
    rng = random.Random(221)
    for sub in ['gui','entity','mob_effect']:
        (T/sub).mkdir(exist_ok=True)
    def canvas(w=32,h=32,color=None):
        im = Image.new('RGBA',(w,h),color)
        return im,ImageDraw.Draw(im)
    def speckle(im,amount):
        for y in range(im.height):
            for x in range(im.width):
                r,g,b,a=im.getpixel((x,y))
                if a:
                    k=rng.randint(-amount,amount)
                    im.putpixel((x,y),(r+k,g+k,b+k,a))
    for n in ['talisman_paper','sealing_talisman','explosive_talisman']:
        im,d=canvas()
        d.rectangle((9,1,22,30),'#9b531f'); d.rectangle((10,2,21,29),'#f6bf3c')
        d.rectangle((11,2,20,28),'#ffdc5f'); d.line((11,2,20,2),'#fff2a1')
        if n != 'talisman_paper':
            ink='#aa2315'; d.line((11,4,20,4),ink); d.line((12,26,19,26),ink)
            if n == 'sealing_talisman':
                d.line([(11,8),(13,6),(16,8),(18,6),(20,8)],ink)
                d.line([(11,10),(20,10),(19,12)],ink); d.line([(13,9),(13,14),(18,14)],ink)
                d.line((11,16,20,16),ink); d.line([(16,10),(16,24),(14,22)],ink)
                d.line([(12,20),(16,17),(19,20),(12,20)],ink); d.line((12,22,11,23),ink); d.line((19,22,20,23),ink)
            else:
                d.line((11,7,20,7),ink); d.line((13,6,13,9),ink);d.line((18,6,18,9),ink)
                d.polygon([(15,10),(12,15),(16,15),(13,19),(20,12),(17,12),(19,10)],ink)
                d.line([(11,17),(15,21),(19,17)],ink); d.line([(11,24),(16,20),(20,24)],ink)
            d.rectangle((14,27,17,28),ink)
        speckle(im,6); im.save(T/'item'/f'{n}.png')
    for n,liquid,light in [('black_dog_blood','#65172a','#be3740'),('chicken_blood','#bb2916','#fc6333'),('spirit_ink','#241d31','#684262')]:
        im,d=canvas(16,16)
        d.polygon([(5,2),(10,2),(10,6),(13,9),(13,13),(11,15),(4,15),(2,13),(2,9),(5,6)],'#443039')
        d.polygon([(6,3),(9,3),(9,6),(12,9),(12,12),(10,14),(5,14),(3,12),(3,9),(6,6)],'#b6d5d8')
        d.polygon([(4,9),(11,9),(11,12),(10,13),(5,13),(4,12)],liquid)
        d.line((4,9,11,9),light);d.line((4,10,4,11),'#ffe8d5');d.point((5,8),'white')
        d.rectangle((5,1,10,3),'#643522');d.rectangle((6,1,9,2),'#bd7940');d.line((5,4,10,4),'#fee5a3')
        if n=='spirit_ink': d.rectangle((7,10,9,13),'#f6c75b');d.line((8,11,8,12),'#b1321e')
        if n=='black_dog_blood':d.rectangle((5,4,10,5),'#232432');d.point((7,5),'#ffcc56')
        im.save(T/'item'/f'{n}.png')
    im,d=canvas(16,16)
    d.line((4,11,13,2),'#42212a',4);d.line((5,10,13,2),'#c27331',2);d.line((7,8,12,3),'#ffca60')
    d.line((12,1,14,3),'#8e1e21',2);d.line((4,8,7,11),'#6c1b1b',2);d.line((4,9,6,11),'#fbd474')
    d.polygon([(3,9),(6,12),(1,15)],'#53352c');d.line((3,10,4,12),'#fff2c9',2);d.line((1,14,3,13),'#b62b1b',2)
    im.save(T/'item/talisman_brush.png')
    for n in ['sealed','fear']:
        im,d=canvas(18,18)
        if n=='sealed':
            im=Image.open(T/'item/sealing_talisman.png').resize((18,18),Image.Resampling.NEAREST)
        else:
            d.polygon([(10,1),(2,10),(8,10),(5,17),(16,6),(10,6)],'#ffac41','#741b17')
        im.save(T/'mob_effect'/f'{n}.png')
    im,d=canvas(64,32,'#262633')
    d.rectangle((4,4,9,9),'#282732');d.rectangle((4,8,9,9),'#39343b')
    d.rectangle((4,6,9,6),'#100f1b');d.rectangle((6,6,7,6),'#242330')
    for x in (5,8):
        d.point((x,6),'#f2b450');d.point((x,5),'#675044');d.point((x,7),'#423844')
    d.rectangle((4,14,6,16),'#51454a');d.rectangle((4,14,6,14),'#100e18');d.point((5,15),'#100e18')
    d.rectangle((17,15,18,16),'#624144'); d.rectangle((0,27,7,28),'#423738')
    d.rectangle((28,10,35,12),'#383641');d.rectangle((30,11,33,12),'#51505a')
    speckle(im,6);im.save(T/'entity/black_dog.png')
    im,d=canvas(16,16,'#962a19');d.rectangle((1,1,14,14),outline='#dfac4a');d.rectangle((4,2,10,13),'#ffcd51')
    d.line((5,5,9,5),'#b33718'); d.line((7,4,7,11),'#b33718'); d.line((5,8,9,8),'#b33718')
    d.rectangle((11,5,14,8),'#271f2f','#653324');d.line((11,12,14,2),'#d79752')
    speckle(im,6);im.save(T/'block/talisman_desk.png')
    im,d=canvas(260,222,'#33201c')
    def border(x,y,x2,y2,c): d.rectangle((x,y,x2,y2),outline=c)
    border(1,1,258,220,'#ad724a');border(3,3,256,218,'#dab06b')
    d.rectangle((5,5,254,216),'#edd6a6');d.rectangle((5,5,254,19),'#64251f');d.line((6,19,253,19),'#ba8647')
    d.rectangle((6,132,253,215),'#513325'); d.rectangle((45,134,214,215),'#bd9061')
    for side in (24,234):
        for y in [152,174,196]:
            for r in (6,10): d.line([(side,y-r),(side+r,y),(side,y+r),(side-r,y),(side,y-r)],'#a07849')
    d.rectangle((98,20,161,131),'#c28438'); d.rectangle((100,21,159,130),'#ffe28c')
    border(101,22,158,128,'#edbc68');d.line((104,70,155,70),'#f4cc73');d.line((130,24,130,124),'#f4cc73')
    d.rectangle((96,19,163,21),'#8c4627');d.rectangle((96,129,163,131),'#8c4627')
    for x,y in [(14,27+24*i) for i in range(4)]+[(199,98)]+[(50+18*c,y) for c in range(9) for y in [138,156,174,196]]:
        d.rectangle((x-1,y-1,x+16,y+16),'#754831');d.rectangle((x,y,x+16,y+16),'#ffedb6');d.rectangle((x,y,x+15,y+15),'#b69974')
    border(196,95,217,116,'#a83a24');speckle(im,3);im.save(T/'gui/talisman_table.png')


def guide(A,D,write,mid):
    name='minsu_zhiguai'
    write(D/'patchouli_books'/name/'book',dict(name='book.chinese_folklore.name',landing_text='book.chinese_folklore.intro',
          version=1,use_resource_pack=True,show_progress=False,creative_tab='chinese_folklore:chinese_folklore',i18n=True))
    for lang in ['zh_cn','en_us']:
        folder=A/'patchouli_books'/name/lang
        zh=lang=='zh_cn'
        write(folder/'categories/basics',dict(name='制符入门' if zh else 'Talisman Craft',icon=mid('talisman_brush'),
            description='从第一瓶灵墨到夜间防身。以下均为模组原创玩法。' if zh else 'From fresh ink to night defense. These are original game mechanics.'))
        entries=[('spirit_ink','准备灵墨','Spirit Ink',
            '拿玻璃瓶右键成年鸡，鸡不会受伤。每只鸡每分钟可采一次。用两份朱砂、一份木炭和一瓶鸡血或鹿血合成两份灵墨，工作台会返还空瓶。',
            'Use a glass bottle on an adult chicken once a minute. The bird takes no damage. Mix two cinnabar, one charcoal and chicken or deer blood for two ink. Keep the empty bottle.', ['spirit_ink','talisman_paper']),
            ('talisman_table','第一张符','First Strokes',
            '向制符台放入符纸、灵墨、黑狗血或火药，最后放符笔。按住左键描淡线，可分多笔。覆盖约 85% 后点完成。连续失败三次可开启辅助。掌握后可批量制作。取走成品才扣料，每张耗一点笔耐久，墨囊可在铁砧上修笔。',
            'Insert paper, ink, dog blood or gunpowder, then a brush. Drag over the guide in strokes. Cover 85% and finish. Assist unlocks after three misses. Mastery enables batches. Taking each sheet costs one brush use. Repair with ink sacs on an anvil.', ['talisman_table','talisman_brush']),
            ('sealing_talisman','镇尸符','Sealing Talisman',
            '在平原或森林找成年黑狗。用玻璃瓶采血，黑狗扣两点生命，剩六点或更少时不能采。冷却三十秒。驯服后仅限主人。每瓶能做四张符。$(br2)右键近贴或短投，封住僵尸二十秒。落空可拾回。潜行空手右键揭符，不返还。',
            'Bottle blood from an adult black dog above six health. Each draw costs two health. Wait 30 seconds between draws. Only the owner may draw from a tame dog. One bottle makes four seals.$(br2)Use on a zombie or throw. Seals last 20 seconds. Recover misses. Sneak with an empty hand to release.', []),
            ('explosive_talisman','爆炸符','Explosive Talisman',
            '用一份火药作辅料。右键短投，碰到生物或方块即爆炸。半径三格半，对僵尸造成额外伤害和三秒惊惧。不会破坏建筑或引燃地面。保护投掷者及其驯服动物，小心其他同伴。',
            'Use one gunpowder per sheet. Throw to detonate on contact within a 3.5-block radius. Zombies take extra damage and suffer fear for three seconds. Buildings, the caster and their tamed pets are safe. Watch for other companions.', [])]
        for i,(icon,cn,en,ct,et,recipes) in enumerate(entries):
            pages=[dict(type='patchouli:text',text=ct if zh else et)]
            if recipes: pages.append(dict(type='patchouli:crafting',recipe=mid(recipes[0]),recipe2=mid(recipes[1])))
            write(folder/'entries'/icon,dict(name=cn if zh else en,category=mid('basics'),icon=mid(icon),sortnum=i,pages=pages))
