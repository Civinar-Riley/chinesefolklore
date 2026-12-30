"""Red envelope art, recipe, bilingual interface and handbook."""
from PIL import Image, ImageDraw
from mortuary import A, M, V, write
from wildlife import T, localize, shapeless
from spring_paper import font


def artwork():
    for sealed in [False, True]:
        im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
        d.rectangle((13,9,50,57),fill='#751d28',outline='#e1ae58',width=2)
        d.rectangle((16,12,47,54),fill='#b82b37')
        for y in range(14,53,3):
            for x in range(18,46,4):d.point((x,y),fill='#c33540')
        if sealed:
            d.line([(15,13),(31,24),(48,13)],fill='#edc678',width=2)
            d.polygon([(31,25),(44,38),(31,51),(18,38)],fill='#e9bc67',outline='#8c272c')
            d.text((31,38),'福',font=font(21),anchor='mm',fill='#8a202b')
        else:
            d.polygon([(14,12),(21,4),(42,4),(49,12)],fill='#d3544a',outline='#e4b765')
            d.rectangle((18,13,45,23),fill='#f1dfb3')
            d.line((18,24,45,24),fill='#8c2029',width=2)
            d.text((31,40),'福',font=font(22),anchor='mm',fill='#ecc371')
        d.line((18,52,45,52),fill='#e1ae58',width=1)
        name='sealed_red_packet' if sealed else 'red_packet'
        im.save(T/f'item/{name}.png')
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))


def resources():
    localize({'item.red_packet':('空红包','Empty Red Envelope'),'item.sealed_red_packet':('封好的红包','Sealed Red Envelope')})
    labels=[
        ('title','写一封红包','Prepare a Red Envelope'),('review_title','核对红包','Review Your Envelope'),
        ('receive_title','拆一封祝福','Open a Red Envelope'),('write_subtitle','把心意装进红纸里','A small gift, wrapped in red'),
        ('review_subtitle','确认封装后才扣铜钱','Coins are spent only when you seal it'),('receive_subtitle','先看祝福，再领铜钱','Read the greeting before claiming'),
        ('coins_input','金额 · 1–64 枚铜钱','Amount · 1–64 copper coins'),('greeting_input','祝福语 · 最多 20 字','Greeting · up to 20 characters'),
        ('balance','可用 %s 枚，其中腰间钱袋 %s 枚','Available: %s coins (%s in worn pouch)'),
        ('write_hint','封装时先扣腰间钱袋，再扣背包散钱。取消或预览均不扣钱。','Payment uses your worn pouch first, then loose coins. Previewing and cancelling are free.'),
        ('sender','赠送者：%s','From: %s'),('amount','内含 %s 枚铜钱','Contains %s copper coins'),
        ('payment','将从钱袋扣 %s 枚、背包扣 %s 枚','Payment: %s from pouch, %s loose'),('remaining','封装后剩余 %s 枚铜钱','Balance after sealing: %s coins'),
        ('receive_hint','点击领取后，整笔铜钱先存腰间钱袋，余款进入背包。空间不足会保留完整红包。','Claiming deposits into your worn pouch first, then your inventory. If the full amount does not fit, the envelope stays intact.'),
        ('empty_hint','右键填写金额与祝福，预览后确认封装','Use to enter coins and a greeting, then preview and seal'),
        ('sealed_hint','右键预览；其他玩家确认后可一次领取','Use to preview; another player can claim the full gift once'),
        ('default_greeting','恭喜发财，平安如意','Good luck and peace'),('nian','年兽','Nian'),('unknown','不详','Unknown'),('no_greeting','心意已随红包送达','A gift with warm wishes'),
        ('fu','福','福'),('preview','预览红包','Preview'),('seal','确认封装','Seal Envelope'),('claim','领取 %s 枚铜钱','Claim %s Coins'),
        ('cancel','取消','Cancel'),('edit','返回修改','Edit'),('close','暂不领取','Close'),('waiting','正在核对……','Checking…'),
        ('received','已领取 %s 枚铜钱','Received %s copper coins'),('sealed','已封装 %s 枚铜钱','Sealed %s copper coins'),
        ('input','金额须为 1–64 枚，祝福语最多 20 字','Use 1–64 coins and a greeting of at most 20 characters'),
        ('funds','铜钱不足，未扣钱或红包','Not enough coins. Nothing was spent.'),
        ('full','空间不足，请整理背包后重试','Not enough room. Make space and try again.'),
        ('own','这是你送出的红包，请交给其他玩家','This is your gift. Give it to another player.'),
        ('claimed','这封红包已经领过了','This envelope has already been claimed.'),
        ('invalid','红包内容无效，无法领取','This envelope is invalid and cannot be claimed.'),
        ('changed','红包已变化，请关闭后重新打开','The envelope changed. Close it and open it again.'),
        ('balance_changed','余额已变化，请重新预览','Your balance changed. Preview the gift again.')
    ]
    localize({'red_packet.'+key:(zh,en) for key,zh,en in labels})
    shapeless('red_packet',4,[V+'paper',V+'paper',V+'red_dye'])


def guide():
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        pages=[dict(type='patchouli:text',text=('两张纸和一份红色染料可做四个空红包。手持或在背包里右键空红包，填写 1–64 枚铜钱与最多 20 字的祝福。先预览赠送者、金额和收支，再确认封装。$(br2)预览、返回修改和取消均不扣料。确认时先扣已装备的腰间钱袋，再扣背包散钱。余额或存放空间不足时保留铜钱与空红包。' if zh else 'Two paper and red dye make four empty envelopes. Use one in your hand or inventory, enter 1–64 coins and a greeting of up to 20 characters, then preview the sender, amount and payment.$(br2)Preview, editing and cancellation are free. Sealing uses the worn pouch first, then loose coins. Insufficient funds or space leave everything intact.')),
            dict(type='patchouli:crafting',recipe=M+'red_packet'),
            dict(type='patchouli:text',text=('封好后不能改金额或文字，赠送者不能领取自己封装的红包。把红包交给朋友，对方右键预览后点「领取」，才会消耗红包并收下整笔铜钱。$(br2)先存腰间钱袋，剩余部分进背包。背包空间不足不部分到账，红包保留完整；消耗单个红包腾出的格子可以接收铜钱。副手持有时，背包仍需留出足够空间。' if zh else 'A sealed envelope cannot be edited or claimed by its sender. Give it to a friend; they must open its preview and click Claim to receive the full amount and consume the envelope.$(br2)Coins fill the worn pouch first, then the inventory. If they do not all fit, nothing is paid. A consumed envelope can free a main inventory slot; an offhand envelope cannot.')),
            dict(type='patchouli:text',text=('例如钱袋有 20 枚、背包有 10 枚，封装 29 枚后共余 1 枚。收款方钱袋只剩 5 枚容量时，背包还需能放 24 枚。$(br2)每封红包只能领取一次，领取记录随世界保存。年兽奖励红包使用相同领取流程，显示赠送者「年兽」且每封含 2–8 枚。春节开场和守岁奖励见年兽条目。' if zh else 'With 20 coins in the worn pouch and 10 loose, sealing 29 leaves one coin. A recipient with room for five in the pouch must also fit 24 in the inventory.$(br2)Each envelope can be claimed once; the world saves its redemption. Nian rewards use the same flow and contain 2–8 coins. See the Nian entry for the Spring Festival challenge and rewards.'))]
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/red_packets.json',dict(name='红包寄福' if zh else 'Red Envelopes',category=M+'basics',icon=M+'red_packet',sortnum=22,pages=pages))


def generate():
    artwork();resources();guide()


if __name__=='__main__':generate()
