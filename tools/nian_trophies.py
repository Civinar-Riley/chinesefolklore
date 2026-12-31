"""Scale the actual creature head for the wall, the mantle and the wearable mask."""
from craft import A, B, V, block, box, fit, transform, write
from nian_art import KEYS,N
from nian_rig import head
from household_lights import lantern_state

MATERIALS={k:B+'nian_'+k for k in ('scale','mane','gold','face','cream','curl','eye','rim',
                                   'nose','horn','ear','teal','ink','muzzle','tuft','brass')}
SAMPLES=dict(fur='cream',snow='cream',tusk='cream',claw='cream',bronze='brass',mouth='ink',
             red='mane',flame='tuft',brow='curl')


def miniature(mask):
    parts=[]
    for c in head():
        x,y,z=c['origin'];w,h,d=c['size']
        # Bedrock reflects the X origin and reverses rotations around X and Y.
        def material(side):
            u,v=c['uv'][side]['uv'];name=KEYS[u//N+8*(v//N)]
            if mask and name in ('bronze','horn'):return 'gold'
            if mask and name=='red':return 'tuft'
            return SAMPLES.get(name,name)
        turn=None
        if 'rotation' in c:
            rx,ry,rz=c['rotation'];px,py,pz=c['pivot']
            axis,angle=max(zip('xyz',(-rx,-ry,rz)),key=lambda v:abs(v[1]))
            snap=round(angle/22.5)*22.5
            if snap:turn=(axis,snap,[-px,py,pz])
        parts.append(box(-x-w,y,z,-x,y+h,z+d,material('up'),front=material('north'),
                         east=material('east'),west=material('west'),turn=turn))
    parts+=[box(-4.95,11.26,-18.3,4.95,13.3,-8.21,'teal' if mask else 'mane'),
            box(-4.65,11.31,-18.51,4.65,12.73,-15.4,'cream')]
    for j in range(-2,3):
        parts.append(box(j*1.65-.73,9.4+.26*abs(j),-17.46,j*1.65+.73,11.54,-15.31,
                         'tuft' if mask else 'cream'))
    return fit(parts,.5,(8,-3.44,14.7))


def stand():
    pieces=[box(1.8,0,2,14.2,.67,14,'teal'),box(2.4,.67,2.6,13.6,1.92,13.4,'rim'),
            box(2,1.92,2.1,14,2.51,13.9,'brass'),box(2.53,2.51,2.64,13.47,2.87,13.36,'scale'),
            box(5.24,2.87,5.13,10.76,3.67,10.9,'gold'),box(5.6,3.67,5.5,10.4,4.39,10.5,'teal')]
    for i,(x,y,z,w,h,t,a) in enumerate([(8,4.25,8,4.42,3.51,'horn',0),(8,7.41,8.25,3.46,2.95,'horn',-22.5),
            (8,9.9,9.14,2.67,2.75,'horn',-22.5),(8,12.16,10.47,1.76,2.68,'horn',-45),
            (8,13.95,12.02,.87,1.82,'cream',-45)]):
        pieces.append(box(x-w/2,y,z-w/2,x+w/2,y+h,z+w/2,t,turn=('x',-a,[x,y+h/2,z]) if a else None))
    return pieces


def lantern():
    a=[box(3,3.24,3,13,12.58,13,'mane'),box(3.38,2.33,3.38,12.62,3.24,12.62,'rim'),
       box(2.8,2,2.8,13.2,2.47,13.2,'gold'),box(2.4,12.4,2.4,13.6,13.06,13.6,'rim'),
       box(3.3,13.06,3.3,12.7,13.67,12.7,'gold'),box(4.2,13.67,4.2,11.8,14.22,11.8,'teal'),
       box(6.03,14.22,6.03,9.97,14.95,9.97,'horn'),box(6.84,14.95,6.84,9.16,16,9.16,'horn'),
       box(7.18,1.3,7.18,8.82,2,8.82,'teal'),box(6.87,.1,6.87,9.13,1.3,9.13,'tuft')]
    for x in (2.45,12.33):
        for z in (2.45,12.33):
            a+=[box(x,4,z,x+1.22,12.4,z+1.22,'mane'),box(x-.18,10,z-.18,x+1.4,12.16,z+1.4,'curl'),
                box(x-.18,4,z-.18,x+1.4,6.16,z+1.4,'curl'),box(x+.27,1.54,z+.27,x+.95,3.24,z+.95,'gold')]
    for side,coords in [('north',(3.36,3.22,2.76,12.64,12.5,3)),('south',(3.36,3.22,13,12.64,12.5,13.24)),
                        ('west',(2.76,3.22,3.36,3,12.5,12.64)),('east',(13,3.22,3.36,13.24,12.5,12.64))]:
        a.append(box(*coords,'teal',**{side:'face'}))
    for on in (True,False):
        name='nian_lantern_'+('on' if on else 'off')
        block(name,a,dict(MATERIALS,face=B+name),'mane')
    lantern_state('nian_lantern','nian_lantern_on')
    write(A/'models/item/nian_lantern.json',dict(parent=B+'nian_lantern_on'))


def wearable(parts):
    # CustomHeadLayer centres its item on the skull at 5/8 scale. Extend the back
    # of the miniature over the player's outer skin layer, leaving the face intact.
    return parts+[
        box(4.14,3.16,6.81,11.86,10.82,14.51,'mane',back='tuft'),
        box(4.06,3.12,7.56,11.94,3.62,14.59,'teal',sides='rim'),
        box(4.11,10.66,8.77,11.89,10.95,14.54,'gold'),
        box(4.4,10.95,9.41,11.6,11.31,14.24,'tuft'),
        box(6.1,5.32,14.51,9.9,9.12,14.68,'gold',back='curl'),
    ]


def models():
    for name in ['nian_head','nian_lion_mask','nian_horn_stand']:
        is_mask=name=='nian_lion_mask'
        parts=stand() if name=='nian_horn_stand' else miniature(is_mask)
        base=[] if name.endswith('stand') else [box(2.1,0,3,13.9,.42,13.5,'teal'),
            box(2.66,.42,3.37,13.34,1.31,13.13,'rim'),box(3.17,1.31,5.8,12.83,2.39,12.42,'brass')]
        block(name,parts+base,MATERIALS,'mane' if base else 'gold')
        # The bracket meets the supporting face. The worn version never receives a plinth.
        mounted=fit(parts,offset=(0,.48 if base else .4,1.63 if base else 0))
        mounted.append(box(4,4.5,11.8,12,9.38,16,'brass',sides='rim'))
        block(name+'_wall',mounted,MATERIALS,'mane' if base else 'gold')
        write(A/f'blockstates/{name}.json',dict(variants={f'facing={f},wall={str(wall).lower()}':
              dict(model=B+name+('_wall' if wall else ''),y=i*90) for i,f in enumerate(('north','east','south','west'))
              for wall in (False,True)}))
        display=dict(gui=transform((19,149,0),scale=.88))
        if is_mask:
            block(name+'_wear',wearable(parts),MATERIALS,'mane')
            display['head']=transform(translation=(0,1.98,-4.97),scale=1.94)
        write(A/f'models/item/{name}.json',dict(parent=B+name+('_wear' if is_mask else ''),display=display))
    lantern()
    write(A/'models/item/nian_horn.json',dict(parent=V+'item/generated',textures=dict(layer0='chinese_folklore:item/nian_horn')))
