"""Full-size furniture assemblies. Split only after laying out the silk and joinery."""
from brocade import furniture_textures
from craft import A, B, SIDES, block, box, cell, fit, transform, write


def altar():
    a = [box(0,11.75,.25,48,13.84,16,'rail'),box(.45,10.95,.55,47.55,11.75,15.45,'dark'),
         box(.65,10.63,.8,47.35,10.95,15.2,'gold'),box(2,13.84,.15,46,14,15.85,'runner',top='runner'),
         box(4,7.8,13,44,10.63,14.5,'rail',back='carving'),box(4.5,8.2,1.5,43.5,10.63,3,'rail')]
    for x in (3.5,44.5):
        for z in (3,13):
            for y,Y,w,t in [(0,.85,1.8,'rail'),(.85,1.25,1.6,'gold'),(1.25,8.4,1.28,'wood'),(8.4,8.85,1.54,'gold'),
                            (8.85,10.63,1.68,'wood')]:
                a.append(box(x-w,y,z-w,x+w,Y,z+w,t))
        for y in (2.4,4.1,9.4):a.append(box(x-.64,y,4.1,x+.64,y+.8,11.9,'rail'))
        for z in (5.7,9.7):a.append(box(x-.44,3.2,z,x+.44,4.1,z+.6,'wood'))
    for r in (False,True):
        def end(x,y,z,X,Y,Z,t):a.append(box(48-X if r else x,y,z,48-x if r else X,Y,Z,t))
        # Returned ends and a pair of curved, stepped spandrels.
        end(0,13.84,0,1.9,14.65,16,'rail');end(0,14.65,0,.95,15.38,16,'wood')
        end(1,14.55,.09,1.28,14.71,15.91,'gold')
        for z in (2.6,12.7):
            for n in range(3):end(4.75,5.5+n, z,5.45+n*1.5,6.5+n,z+.72,'rail')
        end(2.25,7.3,4.75,3.9,10.63,11.25,'rail');end(2.09,7.7,5,2.25,10.35,11,'carving')
    for mid in (9.2,24,38.8):
        center = mid==24
        width = 7.2 if center else 7.45
        # Keep the silk in front of the rail and inside the blocks split by cell().
        z = .04 if center else .14
        y = 4.6 if center else 6.2
        a.append(box(mid-width,y,z,mid+width,13.92,z+.46,'cord',front='medallion' if center else 'lotus'))
        a.append(box(mid-width,y-.27,z-.01,mid+width,y,z+.47,'gold'))
        for x in (mid-width+.55,mid+width-.55):
            for lo,hi,w,t in [(y-1.02,y-.27,.17,'cord'),(y-1.44,y-1.02,.33,'gold'),(y-2.7,y-1.44,.31,'cord')]:
                a.append(box(x-w,lo,.5-w,x+w,hi,.5+w,t))
    return a


def chair():
    a = [box(1,6.48,1,15,7.9,14.5,'rail'),box(2.1,7.9,2.1,13.9,8,13.2,'wood',top='panel'),
         box(2.1,4.76,2,13.9,6.48,13.5,'rail',front='carving',back='carving'),
         box(1.3,6.2,1.32,14.7,6.48,14.2,'gold'),box(3.4,1.65,2.35,12.6,2.68,3.36,'rail'),
         box(3.4,2.75,11.55,12.6,3.55,12.52,'rail')]
    for side in (0,1):
        def pair(x,y,z,X,Y,Z,t,**kw):a.append(box(16-X if side else x,y,z,16-x if side else X,Y,Z,t,**kw))
        for z in (2.9,12.1):
            for lo,hi,w,t in [(0,.68,1.16,'rail'),(.68,1.09,.96,'gold'),(1.09,5,.83,'wood'),(5,6.2,1,'wood')]:
                pair(2.88-w,lo,z-w,2.88+w,hi,z+w,t)
        pair(2.45,2.3,3.65,3.3,3.2,11.4,'rail');pair(1.8,7.9,12,3.38,26.6,13.92,'wood')
        pair(1.62,23.9,11.85,3.56,24.38,14.07,'gold')
        pair(1.15,12.15,2,3.15,13.47,12,'rail');pair(1.04,11.68,1.34,3.26,13.1,3.25,'rail')
        pair(1.39,11.95,1.15,2.91,12.86,1.34,'gold');pair(1.66,8,3.14,2.75,12.15,4.37,'wood')
        pair(1.96,8,9.64,2.55,12.15,10.36,'wood');pair(1.78,8,5.97,2.72,10.43,7.6,'wood')
        pair(1.91,10.43,5.18,2.59,11.02,8.39,'gold');pair(1.97,11.02,6.41,2.53,12.15,7.16,'wood')
        pair(2.02,13.47,9.1,2.78,14.4,12.14,'rail');pair(2.02,14.4,10.8,2.78,15.4,12,'rail')
        # Openwork brackets flank the recessed back splat.
        pair(3.38,14.05,12.37,5.55,14.9,13.37,'rail');pair(3.38,22.85,12.37,5.55,23.74,13.37,'rail')
        pair(4.12,16.7,12.64,4.78,21.46,13.25,'wood');pair(3.38,18.61,12.52,5.55,19.43,13.37,'gold')
        pair(0,25.04,11.49,2,26.83,14.34,'rail');pair(.13,26.83,1+11,1.54,27.27,14.11,'gold')
    a += [box(3.38,9.24,12.19,12.62,10.52,13.7,'rail',front='carving'),box(5.56,10.52,12.22,10.44,25,13.57,'wood'),
          box(4.94,15.33,11.95,11.06,22.56,13.86,'rail',front='panel',back='panel'),
          box(5.13,12.27,12,10.87,13.46,13.6,'rail',front='carving'),
          box(.72,24.56,11.72,15.28,26.3,14.21,'rail',front='carving',back='carving'),
          box(3.6,26.3,11.94,12.4,27.24,13.99,'rail'),box(5.61,27.24,12.25,10.39,27.92,13.7,'rail')]
    return a


def canopy():
    a = [box(.4,3.9,.4,31.6,6.12,47.6,'rail'),box(.22,6.12,.22,31.78,6.54,47.78,'gold'),
         box(.4,6.54,.4,31.6,7.28,47.6,'rail'),box(2,7.28,2,30,9.5,46,'pillow'),
         box(2,9.5,12,30,10,46,'lining',top='quilt'),box(2,9.5,2,30,9.94,12,'lining'),
         box(2,9.94,1,30,14,3,'rail',sides='carving'),box(2,22,1,30,24,3,'rail',sides='carving'),
         box(2,14,1.44,30,22,2.56,'rail',front='carving',back='carving')]
    for x in (3,17):
        a += [box(x,9.94,4,x+12,11.6,11,'pillow'),box(x+.52,11.6,4.38,x+11.48,12.12,10.62,'pillow')]
    # An open foot end. The upper screen and drapes are clear of both sleeping lanes.
    for x in (2,30):
        for z in (2,46):
            for lo,hi,r,t in [(0,1.1,1.46,'rail'),(1.1,1.53,1.23,'gold'),(1.53,3.9,1.03,'wood'),
                              (7.28,11,1.04,'wood'),(11,11.45,1.18,'gold'),(11.45,40,1,'wood'),
                              (40,40.58,1.23,'gold'),(40.58,42,1.15,'wood'),(42,44.1,1.49,'rail')]:
                a.append(box(x-r,lo,z-r,x+r,hi,z+r,t))
            for n in range(3):
                reach=2.1+1.53*n
                z1,z2=(3,2+reach) if z<10 else (46-reach,45)
                a.append(box(x-.53,39.75+n*1.37,z1,x+.53,41.12+n*1.37,z2,'rail'))
        for z in (9,24,39):
            a.append(box(x-.83,2.88,z-6.82,x+.83,3.9,z+6.82,'rail',sides='carving'))
        for z in (2,46):
            sign=1 if z==2 else -1
            def curtain(lo,hi,near,far,half,material):
                start,end=sorted((z+sign*near,z+sign*far))
                # Keep one embroidered branch across all of the folded panels.
                side = (material,[0,(43-hi)*16/30.6,16,(43-lo)*16/30.6]) if material=='cloth' else material
                a.append(box(x-half,lo,start,x+half,hi,end,'lining' if material=='cloth' else material,east=side,west=side))
            curtain(12.4,18,1.1,7.65,.52,'cloth')
            curtain(18,21.4,1,7.1,.5,'cloth')
            curtain(21.4,23.1,1,6.38,.47,'cloth')
            curtain(23.1,24.36,.93,6.22,.6,'gold')
            curtain(24.36,28,1,6.91,.5,'cloth')
            curtain(28,32.5,1,8.1,.52,'cloth')
            curtain(32.5,37.1,1,9.4,.55,'cloth')
            curtain(37.1,43,1,11,.56,'cloth')
            for i in (0,1):
                h=21-i*1.4;u=x+(-.8 if x==2 else .8);v=z+sign*(4+i)
                a += [box(u-.14,h,v-.14,u+.14,24.12,v+.14,'cord'),box(u-.33,h-.6,v-.33,u+.33,h,v+.33,'gold'),
                      box(u-.32,h-2.3,v-.32,u+.32,h-.6,v+.32,'cord')]
        # Two embroidered pendants over the open side, inset from the post curtains.
        for z in (17.5,30.5):
            u=1 if x==2 else 31
            a += [box(u-.15,34,z-.15,u+.15,40.28,z+.15,'cord'),
                  box(u-.49,33.27,z-.55,u+.49,34.3,z+.55,'gold'),
                  box(u-.38,30.31,z-.51,u+.38,33.27,z+.51,'cord'),
                  box(u-.41,32.76,z-.55,u+.41,33.06,z+.55,'gold')]
        for z in (8,16,24,32,40):
            u=1 if x==2 else 31
            a.append(box(u-.38,39.25 if z==24 else 40.28,z-4,u+.38,44.35,z+4,'lining',sides='valance'))
    for z in (1,47):
        for x in (8,16,24):
            a.append(box(x-4,39.23 if x==16 else 40.41,z-.39,x+4,44.38,z+.39,'lining',sides='valance'))
        a.append(box(3.1,2.45,z if z==1 else 46,28.9,3.9,z+1 if z==1 else 47,'rail',sides='carving'))
    for y,Y,r,t in [(44,44.54,.24,'gold'),(44.54,47,.09,'carving'),(47,47.42,.3,'gold'),(47.42,48,0,'rail')]:
        for x in (r,30+r):
            a.append(box(x,y,r,x+2-2*r,Y,48-r,'rail',sides=t))
        for z in (r,46+r):
            a.append(box(2-r,y,z,30+r,Y,z+2-2*r,'rail',sides=t))
    # Narrow lattice above the top rails, with a continuous closed silk canopy.
    a.append(box(2,46.94,2,30,47.29,46,'lining',top='quilt'))
    for x in (3,15.64,28.28):a.append(box(x,47.29,2,x+.72,47.82,46,'wood'))
    for z in (4,24,43):a.append(box(2,47.29,z,30,47.83,z+.65,'rail'))
    return a


def assemble(name, parts, textures, origins, inventory, gui):
    # A face clipped at an exterior edge has no adjacent cell to carry it.
    upper = [max(axis)+16 for axis in zip(*origins)]
    for part in parts:
        if any(a<0 or b>limit for a,b,limit in zip(part['from'],part['to'],upper)):
            raise ValueError(f"{name} extends outside its footprint: {part['from']} to {part['to']}")
    variants = {}
    for index,origin in enumerate(origins):
        key = name+'_'+str(index)
        elements = cell(parts,origin)
        assert elements, key
        block(key,elements,textures,'wood')
        for i,direction in enumerate(SIDES):
            variants[f'facing={direction},part={index}'] = dict(model=B+key, **({'y':i*90} if i else {}))
    write(A/f'blockstates/{name}.json',dict(variants=variants))
    block(name+'_inventory',inventory,textures,'wood',display=dict(gui=gui,ground=transform(translation=(0,2,0),scale=.27),
          fixed=transform(scale=.52),firstperson_righthand=transform((0,45,0),(0,1,0),.38),thirdperson_righthand=transform((65,45,0),(0,2,0),.24)))
    write(A/f'models/item/{name}.json',dict(parent=B+name+'_inventory'))


def altar_model(wood):
    tex = dict(furniture_textures(wood),runner=B+'altar_runner',medallion=B+'altar_medallion',lotus=B+'altar_lotus')
    parts = altar()
    assemble(wood+'_altar',parts,tex,[(i*16,0,0) for i in range(3)],fit(parts,.6,(-6.4,3.8,3.2)),transform((21,203,0),scale=.5))


def chair_model(wood):
    parts = chair()
    assemble(wood+'_armchair',parts,furniture_textures(wood),[(0,0,0),(0,16,0)],fit(parts,1,(0,-6,0)),transform((22,211,0),scale=.47))


def bed_model(wood,color):
    tex = dict(furniture_textures(wood),cloth=B+'canopy_'+color,pillow=B+'canopy_pillow')
    tex.update({k:B+f'canopy_{color}_{k}' for k in ('lining','quilt','valance')})
    parts = canopy()
    origins = [(i%2*16,i//6*16,32-i//2%3*16) for i in range(18)]
    assemble(f'{wood}_{color}_canopy_bed',parts,tex,origins,fit(parts,.5,(0,-4,-4)),transform((17,217,0),scale=.493))
