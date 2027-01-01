"""Original pixel lettering drawn from stroke coordinates, with no font input."""
from PIL import Image, ImageDraw
from mortuary import A, M, V, write

CHARS='义庄道观土地庙'
# Each polyline is an original stroke on a 16 by 16 grid.
STROKES={
    '义':[[(7,1),(9,3)],[(12,3),(10,7),(7,10),(3,13),(1,14)],
          [(2,4),(5,8),(9,12),(14,14)]],
    '庄':[[(7,0),(8,1)],[(3,3),(14,3)],[(3,3),(3,8),(2,12),(1,14)],
          [(9,5),(9,13)],[(5,8),(13,8)],[(4,13),(14,13)]],
    '道':[[(7,0),(8,2)],[(12,0),(11,2)],[(6,3),(14,3)],[(9,3),(8,5)],
          [(7,5),(13,5),(13,11),(7,11),(7,5)],[(7,7),(13,7)],[(7,9),(13,9)],
          [(1,2),(3,4)],[(1,7),(3,7),(3,11),(1,13)],[(2,12),(5,14),(14,14)]],
    '观':[[(1,3),(6,3),(5,7),(3,10),(1,12)],[(1,5),(3,8),(6,11)],
          [(8,9),(8,2),(14,2),(14,9)],[(11,5),(11,9),(9,13),(7,14)],
          [(12,9),(12,13),(14,13),(14,11)]],
    '土':[[(8,1),(8,13)],[(3,6),(13,6)],[(1,13),(14,13)]],
    '地':[[(0,6),(5,6)],[(3,2),(3,12)],[(0,13),(5,11)],
          [(7,5),(7,13),(13,13),(14,11)],[(10,1),(10,10)],
          [(6,7),(13,4),(13,9),(12,10)]],
    '庙':[[(7,0),(8,1)],[(3,3),(14,3)],[(3,3),(3,8),(2,12),(1,14)],
          [(6,7),(13,7),(13,13),(6,13),(6,7)],[(10,5),(10,13)],[(6,10),(13,10)]]
}


def generate():
    atlas=Image.new('RGBA',(128,16))
    for index,char in enumerate(CHARS):
        glyph=Image.new('RGBA',(16,16));draw=ImageDraw.Draw(glyph)
        for stroke in STROKES[char]:
            draw.line(stroke,fill='white',width=1)
        atlas.paste(glyph,(index*16,0))
    destination=A/'textures/font/entrance_pixel.png'
    destination.parent.mkdir(parents=True,exist_ok=True);atlas.save(destination)
    write(A/'font/entrance_pixel.json',dict(providers=[
        dict(type='bitmap',file=M+'font/entrance_pixel.png',height=8,ascent=7,chars=[CHARS+'\0']),
        dict(type='reference',id=V+'uniform')]))
    print(destination)


if __name__=='__main__':
    generate()
