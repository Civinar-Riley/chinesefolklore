"""Build joinery models using the same cross sections as BuildingParts and JoinedRun."""
from itertools import product
from pathlib import Path

from parts import STONE, TIMBER
from surfaces import ASSETS, BLOCK, SIDES, write, grain, TIMBER as FINISHES
from artwork import woods, make_lattice
import peachwood

FACES = SIDES + ['up', 'down']
OPPOSITE = dict(zip(FACES,['south','west','north','east','down','up']))


def ref(name, turns=0):
    return dict(model=BLOCK+name, **({'y':90*(turns%4)} if turns%4 else {}))


def box(coords, texture, faces=FACES):
    out={'from':coords[:3], 'to':coords[3:], 'faces':{f:{'texture':'#'+texture} for f in faces}}
    if coords[1]<0 or coords[4]>16:
        # Atlas sprites do not wrap: default UVs above y=16 sample neighbouring
        # textures. Keep each vertical strip inside the roof tile sprite.
        x,y,z,X,Y,Z=coords
        assert Y-y<=16, 'Split taller pieces before assigning atlas UVs'
        for side,(a,b) in dict(north=(16-X,16-x),south=(x,X),west=(z,Z),east=(16-Z,16-z)).items():
            if side in out['faces']:out['faces'][side]['uv']=[a,0,b,Y-y]
    return out


def model(root, name, textures, elements, cutout=False):
    out=dict(parent='minecraft:block/block',textures={key:BLOCK+t for key,t in textures.items()}, elements=elements)
    if cutout:out['render_type']='minecraft:cutout'
    write(root/f'models/block/{name}.json',out)


def mark_ends(element,sides):
    for side in sides:
        face = element['faces'].get(side)
        if face is not None:face['cullface']=side


def course(root, name, kind, layers, wood):
    # The empty mask uses the player's original axis. A single connection has a straight free end.
    parts=[]
    layouts={10:('',0), 5:('',1), 15:('_cross',0)}
    for i in range(4):
        layouts[(3<<i | 3>>(4-i)) & 15]=('_corner',i)
        layouts[(7<<i | 7>>(4-i)) & 15]=('_tee',i)
    for bits in range(16):
        when={k:str(bool(bits&(1<<i))).lower() for i,k in enumerate(SIDES)}
        if not bits:
            for face,turn in [('north|south',0),('east|west',1)]:
                parts.append(dict(when=dict(when,facing=face),apply=ref(name,turn)))
        else:
            arms={1:5,2:10,4:5,8:10}.get(bits,bits)
            suffix,turns=layouts[arms]
            parts.append(dict(when=when,apply=ref(name+suffix,turns)))
    if wood:
        for side in ('up','down'):
            parts.append(dict(when={side:'true'},apply=ref(wood+'_beam_'+side+'_joint')))
    write(root/f'blockstates/{name}.json',dict(multipart=parts))
    for mask,suffix in [(10,''),(3,'_corner'),(7,'_tee'),(15,'_cross')]:
        elements=[]
        textures=dict(body=wood+'_beam_side' if wood else 'roof_tiles')
        textures['particle']='blue_bricks' if kind=='courtyard_wall' else textures['body']
        if kind=='courtyard_wall':textures['brick']='blue_bricks'
        if kind=='carved_beam':textures['fret']=wood+'_carving'
        if kind in ('courtyard_wall','wall_cap'):textures['eave']='tile_lips'
        for i,(_,y,a,_,top,b) in enumerate(layers):
            if kind=='carved_beam' and i==0:y,top=5,11  # lips conceal the original overlap
            brick = kind=='courtyard_wall' and i==0
            fret = kind=='carved_beam' and i==0
            cap = (kind=='courtyard_wall' and i==1) or (kind=='wall_cap' and i==0)
            arms={s for k,s in enumerate(SIDES) if mask & (1<<k)}
            def element(bounds,hide=(),ends=(),crosswise=False):
                part=box(bounds,'brick' if brick else 'body',[s for s in FACES if s not in hide])
                for side,face in part['faces'].items():
                    if crosswise and side in ['up','down']:
                        face['rotation']=90
                    if side not in SIDES or side in ends:continue
                    if fret:face['texture']='#fret'
                    if cap:
                        face['texture']='#eave'
                        if side in ['north','south']:
                            x0,x1=bounds[0],bounds[3]
                        else:x0,x1=bounds[2],bounds[5]
                        face['uv']=[x0,0,x1,4]
                mark_ends(part,ends);elements.append(part)
            if not a or not suffix:
                element((0,y,a,16,top,b),ends=arms)
                continue
            element((a,y,a,b,top,b),hide=arms)
            for side,span in zip(SIDES,[(a,y,0,b,top,a),(b,y,a,16,top,b),(a,y,b,b,top,16),(0,y,a,a,top,b)]):
                if side in arms:element(span,[OPPOSITE[side]],[side],side in ['north','south'])
        model(root,name+suffix,textures,elements)


def architectural_parts(root):
    for wood in ('peach', *FINISHES):
        textures=dict(body=wood+'_beam_side',fret=wood+'_carving',particle=wood+'_timber')
        tenon=[box((4,5,0,12,11,8),'body'),box((3,3,0,13,5,8),'body'),box((3,11,0,13,13,8),'body')]
        for side in ('east','west'):tenon[0]['faces'][side]['texture']='#fret'
        model(root,wood+'_joint_arm',textures,tenon)
        for side,y,top in [('down',0,4),('up',12,16)]:
            model(root,wood+'_beam_'+side+'_joint',textures,[box((4,y,4,12,top,12),'body')])
        for kind,layers in TIMBER.items():
            name=wood+'_'+kind
            if kind in ('beam','carved_beam'):
                course(root,name,kind,layers,wood)
                continue
            pieces=[]
            for i,bounds in enumerate(layers):
                part=box(bounds,'tex')
                if kind=='pillar':
                    mark_ends(part,['up','down'])
                elif i==0:
                    for side in SIDES:
                        part['faces'][side].update(texture='#ornament',uv=[0,5,16,11])
                pieces.append(part)
            model(root,name,dict(tex=wood+'_timber',particle=wood+'_timber',ornament=wood+'_carving'),pieces)
            if kind in ('pillar','capital','dougong'):
                variants=[dict(when=dict(facing=side),apply=ref(name,i)) for i,side in enumerate(SIDES)]
                variants.extend(dict(when={side:'true'},apply=ref(wood+'_joint_arm',i)) for i,side in enumerate(SIDES))
                write(root/f'blockstates/{name}.json',dict(multipart=variants))
    for kind,layers in STONE.items():
        if kind in ('wall_cap','ridge','courtyard_wall'):
            course(root,kind,kind,layers,None)
        else:
            pieces=[]
            surface='bluestone' if kind in ('square_base','round_base') else 'roof_tiles'
            textures=dict(tex=surface,particle=surface)
            for i,bounds in enumerate(layers):
                part=box(bounds,'tex')
                if kind in ('sloping_tile','eave_tile','upturned_eave') and bounds[0]==0 and bounds[3]==16:
                    mark_ends(part,['west','east'])
                if kind=='eave_tile' and not i or kind=='tile_end' and i==2:
                    textures['lip']='tile_lips'
                    part['faces']['north'].update(texture='#lip',uv=[0,0,16 if kind=='eave_tile' else 4,4])
                pieces.append(part)
            model(root,kind,textures,pieces)


def windows(root, project):
    for wood,base in woods.items():
        # Wrap at the ends so a pair of half-width rails meets without a colour jump.
        frame=wood+'_frame'
        board = peachwood.frame() if wood == 'peach' else grain(base,306,5)
        board.save(root/f'textures/block/{frame}.png')
        for idx,style in enumerate(['meander','dragon']):
            name=wood+'_'+style+'_lattice'
            make_lattice(project,root/'textures',wood,name,idx)
            tex=dict(tex=name,particle=name,frame=frame)
            for arm in [False,True]:
                # A post takes the centre of a corner, leaving a 7x7 square for each roundel.
                x=9 if arm else 0
                y=4.5 if arm else 0
                panel=box((x,y,7.4,16,16-y,8.6),'tex',['north','south'])
                for face in panel['faces'].values():face['uv']=[0,0,16,16]
                pieces=[panel]
                for bounds in [(x,0,7,16,1,9),(x,15,7,16,16,9),(15,1,7,16,15,9)]:
                    pieces.append(box(bounds,'frame'))
                if arm:
                    for h in [3.75,11.5]:pieces.append(box((x,h,7,15,h+.75,9),'frame'))
                else:pieces.append(box((0,1,7,1,15,9),'frame'))
                model(root,name+('_arm' if arm else ''),tex,pieces,True)
            if not idx:
                model(root,wood+'_lattice_post',dict(frame=frame,particle=frame),[box((7,0,7,9,16,9),'frame')],True)
            parts=[]
            for flags in product([False,True],repeat=4):
                cond={d:str(v).lower() for d,v in zip(SIDES,flags)}
                z=flags[0] or flags[2];x=flags[1] or flags[3]
                if z and x:
                    parts.append(dict(when=cond,apply=ref(wood+'_lattice_post')))
                    for i,on in enumerate(flags):
                        if on:parts.append(dict(when=cond,apply=ref(name+'_arm',i-1)))
                elif z or x:parts.append(dict(when=cond,apply=ref(name,int(z))))
                else:
                    for along in ['true','false']:
                        parts.append(dict(when=dict(cond,along_x=along),apply=ref(name,int(along=='false'))))
            write(root/f'blockstates/{name}.json',dict(multipart=parts))


def generate(root=ASSETS, project=Path(__file__).resolve().parents[1]):
    (root/'textures/block').mkdir(parents=True,exist_ok=True)
    architectural_parts(root)
    windows(root,project)


if __name__=='__main__':
    import sys
    generate(Path(sys.argv[1]) if len(sys.argv)>1 else ASSETS)
