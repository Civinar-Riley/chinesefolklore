"""Carved lion features, a hinged jaw, four articulated legs and a plumed tail."""
from mortuary import A,write
from nian_art import N,KEYS


def cube(x,y,z,w,h,d,t,front=None,side=None,top=None,turn=None):
    def tile(key):
        index=KEYS.index(key)
        return dict(uv=[index%8*N,index//8*N],uv_size=[N,N])
    uv={f:tile(t) for f in ('east','west','north','south','up','down')}
    if side:uv['east']=uv['west']=tile(side)
    if front:uv['north']=tile(front)
    if top:uv['up']=tile(top)
    result=dict(origin=[round(x,4),round(y,4),round(z,4)],size=[w,h,d],uv=uv)
    if turn:
        result.update(rotation=turn,pivot=[round(x+w/2,4),round(y+h/2,4),round(z+d/2,4)])
    return result


def pair(sign,x,y,z,w,h,d,t,**opts):
    return cube(sign*x-w/2,y,z,w,h,d,t,**opts)


def head():
    a=[cube(-7.35,14.9,-16,14.7,11.9,12,'red'),cube(-6.8,18.3,-16.6,13.6,7,3.8,'mane'),
       cube(-6,25.8,-14.9,12,2.4,8.6,'mane'),cube(-5.8,13.4,-17,11.6,3.2,7,'mouth'),
       cube(-5.65,15.3,-19.75,11.3,3.8,5.3,'fur',front='muzzle'),
       cube(-3.9,17.5,-20.3,7.8,2.7,3.3,'teal'),cube(-3.45,17.95,-20.72,6.9,2.55,2.7,'ink',front='nose'),
       cube(-1.45,19.4,-18.07,2.9,5.5,2.9,'bronze'),cube(-1.25,22.9,-18.32,2.5,2.5,2,'gold',front='curl',turn=[0,0,45]),
       cube(-2.55,25.5,-16.4,5.1,2.65,4,'bronze',front='rim'),cube(-2.06,27.7,-15,4.12,1.28,4.4,'teal'),
       cube(-1.9,28.64,-14.7,3.8,3.35,3.6,'horn',turn=[-12,0,0]),
       cube(-1.48,31.33,-14.01,2.96,2.65,2.88,'horn',turn=[-20,0,0]),
       cube(-1.05,33.42,-13,2.1,2.5,2.04,'horn',turn=[-32,0,0]),
       cube(-.55,35.11,-11.77,1.1,1.92,1.21,'tusk',turn=[-43,0,0])]
    for s in (-1,1):
        def add(*args,**opts):a.append(pair(s,*args,**opts))
        # Cheek rosettes, folded ears and swept locks form the outer silhouette.
        add(7.53,16,-14.6,3.9,10,8.1,'mane',side='curl')
        add(8.63,20,-10,3.34,6.1,6.1,'flame',side='curl',turn=[-9,0,0])
        add(8.76,13.4,-11.6,3.3,5.3,6.3,'red',side='curl',turn=[-20,0,0])
        add(9.24,24.1,-10,4.6,5.6,2.45,'mane',front='ear',turn=[0,s*12,s*29])
        add(8.18,22.9,-14.2,3.2,4.7,5.51,'red',side='curl',turn=[0,0,s*16])
        add(7.4,16.24,-16.91,4.65,4.74,4.55,'mane',front='curl',side='curl')
        add(6.73,13.3,-15.69,3.7,3.54,3.75,'flame',front='curl',side='curl')
        add(5.33,14.73,-18.95,2.73,3.13,3.31,'fur',front='fur',turn=[0,0,s*17])
        add(6.26,16.15,-19.79,3.1,1.24,1.45,'snow',turn=[0,0,-s*22])
        add(7.85,16.93,-19.31,1.3,1.12,1.19,'snow')
        # Eyes stand proud of the cheek plates. No printed eye on the muzzle or side of the head.
        add(4.26,19.08,-17.15,6.26,6.09,3.85,'bronze')
        add(4.27,19.45,-17.75,5.7,5.5,1.59,'teal',front='eye')
        add(4.42,23.79,-18.1,6.6,1.53,2.23,'snow',turn=[0,0,-s*18])
        add(7.36,24.56,-17.95,2.6,2.4,2.54,'fur',front='brow')
        add(4.18,25.37,-16.9,4.2,1.75,4,'flame',turn=[0,0,-s*18])
        add(3.52,13.63,-19.13,1.46,2.28,1.68,'tusk',turn=[0,0,s*6])
        add(3.43,12.67,-18.9,.86,1.41,1.07,'claw')
        add(1.07,14.72,-19.38,1.9,.76,1.15,'tusk')
    return a


def body():
    a=[cube(-7,9.7,-5.8,14,11.7,22,'scale',side='flank'),cube(-5.83,8.74,-1,11.66,2.55,14,'dark'),
       cube(-7.58,11.8,-7.5,15.16,10,8.4,'red',front='chest'),cube(-6.7,17,-7.5,13.4,7.46,7,'mane'),
       cube(-6.62,19,1,13.24,3.42,12.8,'scale'),cube(-6.64,10,12.5,13.28,10.16,5.3,'dark'),
       cube(-5.6,9.2,-8.23,11.2,8,2,'red',front='chest'),cube(-2.41,7.2,-8.65,4.82,3.2,3.64,'bronze',front='rim'),
       cube(-1.86,6.6,-8.3,3.72,.82,3.1,'gold'),cube(-.64,5.92,-7.4,1.28,1.25,1.51,'teal')]
    for s in (-1,1):
        for z,y,x,size in [(-6.7,17.3,7.28,5),(-3.8,15,7.84,5.72),(-.4,14,7.15,4.6),(-3,19.3,6.7,4.7)]:
            a.append(pair(s,x,y,z,3.75,size,size,'mane',side='curl',turn=[-17,0,0]))
        a.append(pair(s,6.85,10.2,1.15,.8,1.59,10,'gold',side='rim'))
    for i,z in enumerate([-4,-.31,3.38,7.07,10.76,14.45]):
        y=[22.9,22,21.9,21.9,21.4,19.48][i]
        a.append(cube(-2.6,y,z,5.2,2.25,3.84,'teal',top='rim',turn=[-11,0,0]))
        a.append(cube(-1.1,y+1.16,z+1.4,2.2,2.49-.17*i,2.24,'flame',turn=[-29,0,0]))
    return a


def leg(s,front):
    x=5.63 if front else 5.24
    z=-4.2 if front else 12.45
    a=[pair(s,x,7.6,z-2.91,5.88,7.4,6.34,'scale',side='jade'),
       pair(s,x,3.32,z-1.84,4.78,5.31,4.95,'dark',turn=[10 if front else -16,0,0]),
       pair(s,x,3.79,z-2.82,5.41,2.43,5.76,'bronze',front='rim',side='rim'),
       pair(s,x,.06,z-4.26,6.08,3.81,7.14,'paw'),pair(s,x,2.5,z-3.33,5.55,1.76,5.85,'dark')]
    a.append(pair(s,x+.4,8.9,z-2.31,5.53,4.61,4.77,'scale',side='curl' if front else 'jade'))
    for j in (-1,0,1):
        a.append(pair(s,x+1.91*j,.25,z-4.82+.41*abs(j),1.82,2.42,2.45,'teal'))
        a.append(pair(s,x+1.91*j,0,z-5.4+.41*abs(j),1.25,1.32,1.58,'claw'))
    return a


def creature():
    bones=[]
    def bone(name,pivot,parts,parent='body'):
        data=dict(name=name,pivot=pivot,cubes=parts)
        if parent:data['parent']=parent
        bones.append(data)
    bone('root',[0,0,0],[],None)
    bone('body',[0,13,3],body(),'root')
    bone('head',[0,19,-6],head())
    jaw=[cube(-5,11.16,-18.17,10,2.71,7.82,'red'),cube(-4.92,12.91,-18.33,9.84,1.11,5.24,'mouth',top='tongue'),
         cube(-4.6,10.89,-18.51,9.2,1.7,3.61,'fur')]
    for i in range(-2,3):
        y=7.38+.56*abs(i)
        jaw.append(cube(1.62*i-.74,y,-17.49+.19*abs(i),1.48,11.1-y,1.39,'fur' if i%2 else 'snow',turn=[-9,0,0]))
    bone('jaw',[0,14,-10.8],jaw,'head')
    for s,label in [(-1,'left'),(1,'right')]:
        bone('front_'+label,[s*5.63,13,-4.2],leg(s,True),'root')
        bone('back_'+label,[s*5.24,13,12.45],leg(s,False),'root')
    bone('tail',[0,17,16],[cube(-2.05,15.23,15.91,4.1,4,6.79,'scale',turn=[11,0,0]),
                          cube(-1.8,16.8,20.03,3.6,4.39,5.1,'teal',turn=[35,0,0]),
                          cube(-1.95,19.33,22.19,3.9,2.62,4,'bronze',side='rim')])
    bone('plume',[0,20,24],[cube(-2.74,20.75,21.81,5.48,5.8,5.34,'mane',side='curl',turn=[-16,0,0]),
                           cube(-2.31,24.46,20.41,4.62,4.41,4.95,'flame',turn=[19,0,0]),
                           cube(-1.49,26.57,18.94,2.98,3.16,3.53,'red',turn=[35,0,0])],'tail')
    desc=dict(identifier='geometry.nian',texture_width=8*N,texture_height=4*N,visible_bounds_width=5,
              visible_bounds_height=4,visible_bounds_offset=[0,1.4,0])
    write(A/'geo/nian.geo.json',{'format_version':'1.12.0','minecraft:geometry':[dict(description=desc,bones=bones)]},True)
    animations()
    return sum(len(b['cubes']) for b in bones)


def animations():
    def anim(length,**channels):
        def frames(values):
            return {str(round(i*length/(len(values)-1),3)):a if isinstance(a,list) else [a,0,0] for i,a in enumerate(values)}
        return dict(loop=True,animation_length=length,bones={k:dict(rotation=frames(v)) for k,v in channels.items()})
    def stride(tilt):
        a=[-tilt,tilt,-tilt];b=[tilt,-tilt,tilt]
        return dict(front_left=a,back_right=a,front_right=b,back_left=b)
    actions=dict(
        idle=anim(2.8,head=[-2,2,-2],jaw=[1,4,1],tail=[[0,-10,0],[0,10,0],[0,-10,0]],plume=[3,-9,3]),
        walk=anim(.8,**stride(24),head=[1,-2,1],plume=[-5,7,-5]),
        run=anim(.45,**stride(38),body=[-3,6,-3],jaw=[6,13,6],tail=[6,-13,6]),
        warn=anim(1.25,head=[12,23,20],front_left=[0,18,0],body=[1,5,1],jaw=[1,14,6],tail=[0,-18,0]),
        leap=anim(.8,front_left=[-38,-55,-38],front_right=[-38,-55,-38],back_left=[35,50,35],
                  back_right=[35,50,35],body=[-8,-15,-8],jaw=[7,20,7],tail=[9,22,9]),
        roar=anim(1.4,head=[-8,-23,-8],body=[-2,-7,-2],jaw=[3,27,34,28,3],plume=[-5,17,-5]),
        flee=anim(.48,**stride(32),head=[-12,-6,-12],tail=[22,32,22],jaw=[16,22,16]),
        bite=anim(.5,head=[-13,22,-13],body=[0,7,0],jaw=[10,28,1,2,10]))
    write(A/'animations/nian.animation.json',dict(format_version='1.8.0',animations={'animation.nian.'+k:v for k,v in actions.items()}))
