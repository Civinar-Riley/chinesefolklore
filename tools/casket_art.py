"""Coffin joinery, lacquer, silk lining, seals and removable iron fetters."""
from PIL import Image, ImageDraw
from brocade import frame, cloud, rosette, plum, GOLD, LIGHT
from craft import A, B, V, block, box, fit, grain, model, save, surface, tint, transform, write
from talisman_art import charm

TIMBER = ['#875032','#241e27','#941b23','#441626']
MATS = ['wood','ebony','red','ward','silk','gold','rim','cord']


def textures():
    for i,c in enumerate(TIMBER):
        raw=surface(c,'wood',64,216+i)
        save(f'coffin_{i}',raw)
        # Thin copper wire, lacquer, double brass line, or red clouds under a sealing cord.
        rim=['#603521','#aa7539','#e2a74d','#b36843'][i]
        highlight=['#c9884b','#dfb269','#ffe385','#efaa50'][i]
        panel = raw.resize((64,32),Image.Resampling.NEAREST);p=ImageDraw.Draw(panel)
        frame(p,64,32,tint(c,-15),rim)
        if i==0:
            for x in (7,56):p.ellipse((x-1,14,x+1,16),highlight)
        elif i==2:
            for x,s in [(4,1),(59,-1)]:plum(p,x,28,s,'#671720',rim,highlight)
        else:
            for x,s in [(6,1),(57,-1)]:cloud(p,x,21,s,rim)
            if i==3:p.polygon([(32,5),(41,16),(32,27),(23,16)],outline=highlight,width=2)
            else:rosette(p,32,16,11,'#30242a',rim,highlight)
        save(f'coffin_panel_{i}',grain(panel,6,3))
        lid=raw.transpose(Image.Transpose.ROTATE_90);p=ImageDraw.Draw(lid)
        frame(p,64,64,tint(c,-12),rim,2)
        for x in (10,53):
            p.line((x,16,x,47),rim);p.line((x,26,x,37),highlight)
        if i==0:
            p.line((22,5,22,58),tint(c,-20));p.line((41,5,41,58),tint(c,-20))
        else:
            for x,s in [(12,1),(51,-1)]:
                cloud(p,x,20,s,rim);cloud(p,x,54,s,rim)
            if i==1:rosette(p,32,32,15,c,rim,highlight)
            if i==3:
                for r,t in ((17,rim),(14,highlight),(11,rim)):
                    p.regular_polygon((32,32,r),n_sides=8,rotation=22.5,outline=t)
                for a in range(8):
                    x=21+3*a
                    p.line((x,26,x,37),rim if a%3 else '#d63223')
        save(f'coffin_lid_{i}',grain(lid,12,3))
    lining=surface('#a74e34','silk',64);p=ImageDraw.Draw(lining);frame(p,64,64,'#693324','#df944b')
    rosette(p,32,32,17,'#88402b','#c26c39','#e19f62');save('coffin_4',lining)
    for i,c,kind in [(5,'#c28b48','metal'),(6,'#51291e','wood'),(7,'#b02026','silk')]:
        im=surface(c,kind)
        if i==7:
            p=ImageDraw.Draw(im)
            for y in range(-8,42,6):
                p.line((0,y,31,y+7),'#691728',3);p.line((0,y+2,31,y+9),'#f4492b',2)
        save(f'coffin_{i}',im)
    for i in (1,2):save('coffin_seal'+str(i),charm('sealing',i==2).resize((64,64),Image.Resampling.NEAREST))
    mark=Image.new('RGBA',(48,48));p=ImageDraw.Draw(mark)
    p.ellipse((1,1,46,46),fill='#83111b',outline=GOLD,width=2);p.ellipse((4,4,43,43),outline='#bb6927')
    for path in [(13,12,34,12),(15,17,32,17),(10,22,38,22),(25,8,22,20,18,27,12,32),
                 (17,28,36,28),(30,24,30,37,25,36),(19,31,22,34)]:
        p.line(tuple(x+1 for x in path),'#50201e',4);p.line(path,GOLD,3);p.line(path,LIGHT)
    save('coffin_shou',mark)
    for k,c in [('iron','#48505b'),('black','#252531'),('brass','#bf7038')]:save('chain_'+k,surface(c,'metal',16))
    lock=surface('#8d492e','metal',32);p=ImageDraw.Draw(lock)
    p.rectangle((1,1,30,30),outline=GOLD,width=3);p.rectangle((5,5,26,26),outline='#592b22')
    p.ellipse((11,8,20,17),'#201823');p.polygon([(14,15),(17,15),(19,23),(12,23)],'#201823');save('chain_lock',lock)


def shell(index,head,opened):
    m=1.15 if head else 1.98
    z,u=(.6,16) if head else (0,15.4)
    band='gold' if index else 'rim'
    parts=[box(m-.38,.35,z,16.38-m,1.68,u,'body'),box(m-.55,1.68,z,16.55-m,2.23,u,band),
           box(m,2.23,z,16-m,3.12,u,'body'),box(m+1.22,3.12,2.1 if head else 0,14.78-m,3.31,16 if head else 13.9,'silk')]
    end,far=(.6,2.1) if head else (13.9,15.4)
    parts += [box(m+1.22,3.12,end,14.78-m,9.58,far,'body',front='panel' if head else 'silk',back='silk' if head else 'panel'),
              box(m+1.22,9.58,end,14.78-m,10,far,band)]
    if head:parts.append(box(4.3,3.31,2.7,11.7,4.36,6.08,'silk'))
    for left in (True,False):
        def side(x,y,z,X,Y,Z,t,**kw):
            parts.append(box(x if left else 16-X,y,z,X if left else 16-x,Y,Z,t,**kw))
        side(m-.15,0,2 if head else 11,m+1.75,.35,5 if head else 14,'rim')
        side(m,3.12,z,m+1.22,9.58,u,'body',east='silk' if left else 'panel',west='panel' if left else 'silk')
        side(m-.24,9.58,z,m+1.22,10,u,band)
        for a in (z+1,u-1.65):
            side(m-.19,2.23,a,m+.16,9.58,a+.65,band)
            for y in (3.36,8.2):side(m-.28,y,a+.06,m-.19,y+.46,a+.54,'gold')
        # Pierced pull handles, with two hinge plates.
        for a in (5.3,9.8):
            side(m-.36,5.32,a,m,6.82,a+1,band);side(m-.81,5.7,a+.2,m-.36,6.36,a+.8,'gold')
        side(m-.85,5.45,5.54,m-.51,5.93,10.56,'gold')
    # Keep the lower cord bindings on the shell; only the lid's short returns move.
    if index==3:
        for a in (1.15,13.85):
            for x in (m-.84,16.5-m):parts.append(box(x,3.35,a,x+.34,10,a+.75,'cord'))
    if opened:return parts
    # A thick lip, three receding courses, and an inlaid central field.
    for y,Y,inset,t in [(10,10.52,-.66,'rim'),(10.52,11,-.7,band),(11,12.52,-.45,'body'),
                        (12.52,13,.13,band),(13,13.64,.45,'body'),(13.64,14,1.08,'body')]:
        parts.append(box(m+inset,y,z,16-m-inset,Y,u,t,top='lid' if Y==14 else t))
    if index==2 and not head:
        parts.append(box(3.38,14,2.65,12.62,14.085,12.75,'shou',faces=['up']))
    if index==3:
        for a in (1.15,13.85):
            parts.append(box(m-.54,13.72,a,16.54-m,14.32,a+.75,'cord'))
            for x in (m+1.38,14.62-m):
                parts.append(box(x-.57,14.32,a-.1,x+.57,14.47,a+.85,'gold'))
            for x in (m-.84,16.5-m):parts.append(box(x,10,a,x+.34,14.2,a+.75,'cord'))
    return parts


def coffin(index,name):
    tex={k:B+f'coffin_{i}' for i,k in enumerate(MATS)}
    tex.update(body=tex[MATS[index]],panel=B+f'coffin_panel_{index}',lid=B+f'coffin_lid_{index}',shou=B+'coffin_shou')
    whole=[]
    for head in (True,False):
        closed=shell(index,head,False)
        opened=shell(index,head,True)
        block(f'{name}_lid_'+('head' if head else 'foot'),closed[len(opened):],tex,'body',cutout=True)
        for opened in (True,False):
            pieces=shell(index,head,opened)
            part=('head' if head else 'foot')+('_open' if opened else '')
            block(f'{name}_{part}',pieces,tex,'body',cutout=True)
            if not opened:whole+=fit(pieces,offset=(0,0,-8 if head else 8))
    display=dict(gui=transform((31,42,0),scale=.42),ground=transform(scale=.25),fixed=transform((85,0,0),scale=.47),
                 firstperson_righthand=transform((12,55,0),(0,1,0),.39),thirdperson_righthand=transform((75,25,0),(0,2,0),.31))
    write(A/f'models/item/{name}.json',model(whole,tex,'body',cutout=True,display=display),True)


def chains(head):
    mats={t:B+'chain_'+t for t in ('iron','black','brass','lock')}
    parts=[]
    for z in ((2.65,11.35) if head else (3,11.1)):
        for i in range(7):
            x=1.17+i*1.96
            if i%2:
                parts.append(box(x,14.04,z-.26,x+2.32,15.15,z+.26,'black'))
                parts.append(box(x+.24,15.15,z-.29,x+2.08,15.36,z+.29,'iron'))
            else:
                for a in (z-.79,z+.41):parts.append(box(x,14.19,a,x+2.32,14.84,a+.38,'iron'))
                for a in (x,x+1.96):parts.append(box(a,14.19,z-.41,a+.36,14.84,z+.41,'iron'))
        for x in (.67,14.5):parts.append(box(x,5.65,z-.49,x+.83,14.55,z+.49,'black'))
    z=11.35 if head else 3
    parts.extend([box(6.8,14.76,z+.36,9.2,15.11,z+2.3,'brass'),
                  box(6.18,14.69,z+1.01,9.82,15.44,z+3.84,'brass',top='lock')])
    block('chained_coffin_'+('head' if head else 'foot')+'_open',parts,mats,'iron')
