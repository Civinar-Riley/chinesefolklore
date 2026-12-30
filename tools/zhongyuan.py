"""Zhongyuan river lights, memorial tablet, bilingual guide and challenge."""
from PIL import Image,ImageDraw,ImageFont
from mortuary import A,D,M,V,read,write
from household_lights import box,model
from wildlife import tag

def objects():
    folder=A/'textures/block';folder.mkdir(parents=True,exist_ok=True)
    for name,color in [('lotus_petal',(199,116,137)),('lotus_inner',(245,195,170)),('lotus_leaf',(55,100,87)),('memorial_wood',(41,52,55)),('memorial_gold',(206,172,102))]:
        im=Image.new('RGB',(32,32),color);d=ImageDraw.Draw(im)
        for y in range(32):
            for x in range(32):
                n=(x*7+y*11)%9-4;d.point((x,y),tuple(max(0,min(255,c+n)) for c in color))
        if name.startswith('lotus_'):
            for x in (4,15,26):d.line((x,0,x-3,31),tuple(max(0,c-22) for c in color),1)
        im.save(folder/(name+'.png'))
    face=Image.new('RGB',(32,64),(39,51,54));d=ImageDraw.Draw(face);d.rectangle((1,1,30,62),outline='#c6a45f',width=2);d.rectangle((4,4,27,59),outline='#806c43')
    font=ImageFont.truetype('/usr/share/fonts/opentype/noto/NotoSerifCJK-Regular.ttc',16)
    for i,c in enumerate('魂归故里'):d.text((8,i*13+4),c,font=font,fill='#eed5a0',stroke_width=0)
    face.save(folder/'memorial_face.png')
    parts=[box([2,0,2,14,1,14],'leaf'),box([3,1,3,13,2,13],'outer'),box([5,2,5,11,3,11],'inner'),box([6,3,6,10,5,10],'wax'),box([7.5,5,7.5,8.5,7,8.5],'flame')]
    for rotation in (0,45):
        for bounds in ([2,1,5,5,4,11],[11,1,5,14,4,11],[5,1,2,11,4,5],[5,1,11,11,4,14]):
            part=box(bounds,'outer');
            if rotation:part['rotation']=dict(origin=[8,2,8],axis='y',angle=45)
            parts.append(part)
    model('lotus_river_lantern',parts,dict(frame=M+'block/lotus_leaf',leaf=M+'block/lotus_leaf',outer=M+'block/lotus_petal',inner=M+'block/lotus_inner',wax=M+'block/river_wax',flame=M+'block/lantern_gold'))
    write(A/'blockstates/lotus_river_lantern.json',dict(variants={'':dict(model=M+'block/lotus_river_lantern')}))
    parts=[box([1,0,2,15,2,14],'wood'),box([3,2,4,13,4,12],'gold'),box([4,4,6,12,17,10],'wood'),box([5,17,6,11,19,10],'gold'),box([5,5,5.95,11,16.5,6],'face',[0,0,16,32])]
    model('zhongyuan_tablet',parts,dict(frame=M+'block/memorial_wood',wood=M+'block/memorial_wood',gold=M+'block/memorial_gold',face=M+'block/memorial_face'))
    write(A/'blockstates/zhongyuan_tablet.json',dict(variants={f'facing={f}':dict(model=M+'block/zhongyuan_tablet',y=r) for f,r in [('north',0),('east',90),('south',180),('west',270)]}))
    for name in ('lotus_river_lantern','zhongyuan_tablet'):
        write(A/f'models/item/{name}.json',dict(parent=M+'block/'+name))
        write(D/f'loot_table/blocks/{name}.json',dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=M+name)],conditions=[dict(condition='minecraft:survives_explosion')])]))
    tag('block','mineable/axe',['lotus_river_lantern','zhongyuan_tablet'])

def guide():
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        texts=[('中元·魂归故里','Zhongyuan: Homecoming','夜间在供桌12格内备一片连通3×3水面，池塘也可。供桌旁3格、上下2格内放供盘和两支燃烛；12格内点亮两盏白纸灯笼。供桌九位可各放一张纸钱，至少八张；供盘放两份糯米饭。第3盏河灯放入同一水面后提示确认。','At night, prepare a connected 3×3 water surface within 12 blocks of an altar. Place a plate and 2 burning candles within 3 blocks horizontally and 2 vertically. Light 2 white paper lanterns within 12 blocks. Display 8 joss papers on the altar and place 2 rice bowls in nearby plates. Place the third river lantern on the same pond to receive the confirmation.'),
          ('开启所需','Required to Start','确认后自愿报名15秒，32格内输入 /folklore festival 或潜行空手点击供桌。复核通过才一次扣8张纸钱、2份糯米饭，返2只碗。取消或场地失效保留开场供品。普通河灯即可；莲花河灯是成功奖励。','Confirm for 15 seconds of voluntary registration within 32 blocks. Use /folklore festival or sneak-use the altar. A successful final check consumes 8 papers and 2 rice bowls, returning 2 bowls. Cancellation keeps offerings. Ordinary river lanterns are sufficient; lotus lights are rewards.'),
          ('整场建议备料','Suggested Supplies','开场加五次超度共用23张纸钱、7份糯米饭、10支燃香，逐次消耗并共返7碗。建议纸钱做3批共24张，香做3批共12支；新鼎先用1支制灰，活动内分批补10支，余1支。另备显形符或开光镜。备料建议不提高开场门槛。','Starting and resting 5 souls use 23 papers, 7 rice bowls and 10 burning incense in total, returning 7 bowls. Prepare 24 papers and 12 incense; a new censer uses one incense to make ash beforehand, leaving one spare after rituals. Bring revelation talismans or a consecrated mirror. These suggestions are not additional opening requirements.'),
          ('显形与超度','Reveal and Rest','活动10分钟、48格范围。分批出现8名游魂，同时最多4名。显形后从活动页点「前往超度」，按原法坛流程逐个超度：3张纸钱、供盘糯米饭1份、燃香2支、双烛和有灰青铜鼎，耗时10秒。超度至少5名成功。','The event lasts 10 minutes within 48 blocks. Eight event souls appear in batches, at most 4 at once. Reveal a soul, select Open Repose Ritual on the event page, then use the normal altar ritual: 3 papers, 1 rice bowl in a plate, 2 burning incense, 2 candles and an ash-filled censer. Each ritual takes 10 seconds. Rest at least 5 to succeed.'),
          ('贡献与结束','Contribution and Ending','报名者有效显形、引导、提供实际消耗的祭品或超度计贡献。活动游魂只接受本场玩家攻击、显形与超度，不掉普通铜钱或逐次经验。超度委托只记实际执行者一次。击杀不算超度，第4名被杀立即失败，保留未用供品。全员离场60秒或超时也会结束。','Registered players contribute by revealing or guiding souls, donating consumed offerings, or completing rituals. Event souls accept attacks and player control only from participants. They give no ordinary coin drops or per-soul XP. Only the performer receives commission progress, once per soul. The fourth kill ends the event immediately. Unused offerings remain. Everyone away for 60 seconds or timeout also ends it.'),
          ('河灯与纪念','River Lights and Memorials','成功后有效参与者各80经验，公共实物全场一份：铜钱20–32、高级雷击残卷1、莲花河灯2、中元专属牌位1。整场零击杀且成功，贡献者获「魂归故里」。两种河灯静浮水面，失水各掉自身一次；结束只消散活动游魂，保留河灯与自然游魂。场次、贡献和进度随世界保存。','On success contributors each earn 80 XP. One shared prize: 20–32 coins, 1 advanced thunder scroll, 2 lotus lights and 1 memorial tablet. Winning with zero kills awards Homecoming to contributors. River lights are static blocks and drop once if their water is removed. Ending fades only event souls. Lanterns and natural ghosts remain. Sessions, contributions and progress persist with the world.')]
        pages=[dict(type='patchouli:text',title=t[0] if zh else t[1],text=t[2] if zh else t[3]) for t in texts]
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/zhongyuan.json',dict(name='中元·魂归故里' if zh else 'Zhongyuan: Homecoming',category=M+'basics',icon=M+'lotus_river_lantern',sortnum=27,pages=pages))
        write(D/'advancement/ghosts_home.json',dict(display=dict(icon=dict(id=M+'lotus_river_lantern'),title=dict(translate='advancement.chinese_folklore.ghosts_home'),description=dict(translate='advancement.chinese_folklore.ghosts_home.desc'),frame='challenge',show_toast=True,announce_to_chat=True,hidden=False),criteria=dict(complete=dict(trigger='minecraft:impossible'))))

def language():
    pairs=dict(title=('中元 · 魂归故里','Zhongyuan · Homecoming'),invite=('中元祭祀报名15秒，32格内输入 /folklore festival 自愿加入。','Zhongyuan registration: 15 seconds. Use /folklore festival within 32 blocks to join.'),
      preparing=('已报名 %s 人 · 开场剩 %s 秒','%s registered · starts in %s s'),running=('参与 %s 人 · 剩余 %s 秒','%s participants · %s s left'),progress=('已超度 %s / 5 · 在场 %s · 可超度 %s · 剩 %s 秒','Rested %s / 5 · present %s · available %s · %s s'),
      cancelled=('中元准备取消，开场供品保留。','Zhongyuan registration cancelled. Opening offerings kept.'),success=('中元祭祀完成！有效参与者各80经验，公共奖励留在供桌。','Homecoming complete! Contributors earn 80 XP. Shared prizes are at the altar.'),
      impossible=('第4名活动游魂被击杀，已无法超度5名。本场结束，未用供品保留。','Four event souls were killed; resting five is impossible. Event ended. Unused offerings kept.'),failed=('中元活动超时或场地失效，未用供品保留。','Zhongyuan expired or the altar became invalid. Unused offerings kept.'),away=('全员离场60秒，中元活动结束。','Everyone has been away for 60 seconds. Zhongyuan ended.'),outside=('已离开48格活动范围，请返回法坛。','Outside the 48-block event area. Return to the altar.'),
      confirm=('确认并开始报名','Confirm registration'),join=('自愿加入','Join voluntarily'),repose=('前往超度','Open repose ritual'),close=('关闭','Close'),cancel=('取消本场准备','Cancel registration'),required=('开启所需 · 场地12格内，祭器紧邻供桌','Required · pond and lights within 12 blocks'),
      papers=('供桌纸钱','Joss paper on altar'),rice=('供盘糯米饭','Rice bowls in plate'),white=('点亮白纸灯笼','Lit white lanterns'),candles=('点燃红烛','Burning candles'),plate=('供盘','Offering plate'),pond=('连通3×3水面','Connected 3×3 water'),lamps=('同水面河灯','River lights on pond'),night=('夜间','Night'),
      suggested=('整场建议：纸钱23、糯米饭7、燃香10；另备有灰鼎与显形法器。','Suggested total: 23 papers, 7 rice bowls, 10 incense, ash-filled censer and revelation tools.'),payment=('报名15秒，复核后才扣纸钱8张与饭2份。','15-second registration; final check uses 8 papers and 2 rice bowls.'),registered=('你已报名。准备期留在32格内，超度须走近供桌8格内。','Registered. Stay within 32 blocks; move within 8 to open a ritual.'),voluntary=('自愿报名；开场后不再接受加入。','Join voluntarily. Registration closes at the start.'),objective=('显形并超度至少5名，击杀第4名立即结束。','Reveal and rest 5 souls. The fourth kill ends the event.'),reward=('有效贡献才有80经验；实物全场一份。','Contributors earn 80 XP; item prizes are shared.'))
    names={'zhongyuan.'+M[:-1]+'.'+k:v for k,v in pairs.items()}
    names.update({'block.chinese_folklore.lotus_river_lantern':('莲花河灯','Lotus River Lantern'),'block.chinese_folklore.zhongyuan_tablet':('中元专属牌位','Zhongyuan Memorial Tablet'),'advancement.chinese_folklore.ghosts_home':('魂归故里','Homecoming'),'advancement.chinese_folklore.ghosts_home.desc':('整场零击杀，作出贡献并成功完成中元祭祀。','Contribute to a successful Zhongyuan with zero event souls killed.'),'chinese_folklore.configuration.ghostFestival':('开启中元活动','Enable Zhongyuan')})
    for locale,index in [('zh_cn',0),('en_us',1)]:
        path=A/f'lang/{locale}.json';data=read(path);data.update({k:v[index] for k,v in names.items()});write(path,data)

def generate():
    objects();guide();language();print('Zhongyuan: lotus light, memorial, 6 guide pages and Homecoming')

if __name__=='__main__':generate()
