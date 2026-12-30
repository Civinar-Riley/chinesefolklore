"""Peachwood pixel art. Run with an optional assets root for a standalone build."""
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/chinese_folklore'



# Hand-pixelled light ramps, from the shadow at a joint to a freshly cut edge.
# Numbers within each pattern index a ramp. A dot is a cutout.
def ramp(colors):
    return {str(i): ImageColor.getrgb('#' + c) for i, c in enumerate(colors.split())}


WOOD = ramp('472930 673635 87463f 9f5a4d b36c59 c68065 d48e70 e29e7c efb28b ffcc9c')
BARK = ramp('37222b 482b32 58333a 673d3f 764946 8c574c a56958')
BRASS = dict(zip('abcd', ramp('5b392b a66d35 e6a946 ffe396').values()))
IRON = dict(zip('ijkl', ramp('332e3d 504859 857d84 c2bcbc').values()))


def sprite(pattern, colors=WOOD):
    rows = pattern.split()
    width = len(rows[0])
    im = Image.new('RGBA', (width, len(rows)))
    for y, row in enumerate(rows):
        if len(row) != width:
            raise ValueError(f'Expected {width} pixels in row {y}, got {row}')
        for x, pixel in enumerate(row):
            if pixel != '.':
                im.putpixel((x, y), colors[pixel])
    return im


# Four courses. The dark underside is broken up and only some boards have
# butt joints. All four alternatives meet at the same height on slabs/stairs.
BOARDS = (
    '''
    6677766777666556
    6555666665555666
    5556665544556655
    4444333344444434
    7776777776667677
    6655556666766656
    5556655665554555
    4334444433344444
    6777666677776676
    5556676555566665
    5665555556665545
    4444433444433444
    7666776667776767
    6665555666665566
    5544555665556665
    4433444444334444
    ''',
    '''
    6766777666777666
    6555666655566666
    5666555445556655
    4443344434444434
    7776676777677667
    6666555566665566
    5555666555455655
    4344444334443344
    6677666777667676
    5666676555566555
    5455555666665555
    4444334444333444
    7766677766767777
    6556666655556666
    5554555566655555
    4434444334444334
    ''',
)


def planks(v):
    im = sprite(BOARDS[v % 2])
    if v >= 2:
        im = im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    draw = ImageDraw.Draw(im)
    for x, y in (((4, 0), (12, 8)), ((10, 0), (5, 8)),
                 ((6, 4), (12, 12)), ((11, 4), (3, 12)))[v]:
        draw.line((x, y, x, y+2), WOOD['3'])
        draw.point((x, y+1), WOOD['4'])
        draw.point((x+1, y), WOOD['8'])
        draw.point((x-1, y+2), WOOD['4'])
    return im


# The darker vertical furrows break around short lenticels. The first and
# last rows continue each other when logs are stacked into a trunk.
BARK_SIDE = '''
    3421353244321532
    3521353245321432
    3431243222321342
    2321242113421342
    1222142144431343
    4565242145321243
    2343243245321123
    1343323243221543
    1244323143211543
    1245213246551432
    1345213433321432
    1333213443222332
    4422143442133422
    4522153232135653
    3421164242112222
    3421243244321432
'''

# Smoother ribbons of exposed wood, also used for dressed lumber.
GRAIN = '''
    6756657655675666
    6756656656675656
    6756666557676656
    6656765657666656
    6566755656656766
    6566756665656767
    6566656755656767
    6665656756666667
    7655666756766556
    7656766656766556
    7656765666765656
    7666665666665676
    6666566776655676
    6666566756656676
    6756566755656666
    6756657655675666
'''

END = '''
    5556655556555665
    5677777778777765
    5788855555556775
    5775588888875575
    5757866666777575
    5758855555677575
    5758758877568575
    5758757457578575
    5758756557567565
    5658757776577565
    5757755555676575
    5756777776775575
    5775555545557775
    5777877777788765
    5677667777766765
    6555566555555655
'''


def log(bare, end):
    if not end:
        return sprite(GRAIN) if bare else sprite(BARK_SIDE, BARK)
    face = sprite(END)
    if not bare:
        for side in ('1233422313243321', '2433423234123321',
                     '1323432133432231', '1234323241332431'):
            draw = ImageDraw.Draw(face)
            for x, tone in enumerate(side):
                draw.point((x, 0), BARK[tone])
            draw.point((1, 1), BARK[side[1]])
            face = face.transpose(Image.Transpose.ROTATE_90)
    return face


def board(shades):
    return sprite(GRAIN, {k: WOOD[v] for k, v in zip('567', shades)})


# The door and trapdoor share a ten-pixel openwork panel. Keep the outer
# three pixels solid: the vanilla parents also use them for the narrow edges.
FRET = '''
    5666677776666653
    5877766655567663
    5732222232222232
    563..6....6..632
    573..7....5..432
    5666677777566532
    573..6.55.4..532
    563..66..54..432
    563..55..44..432
    463..5.44.4..432
    5636554444555432
    573..5....4..532
    563..4....4..542
    5577776666777642
    4655666555656542
    2333332233332221
'''


def door(trap=False):
    panel = sprite(FRET)
    if trap:
        return panel
    im = Image.new('RGBA', (16, 32))
    im.paste(panel)
    im.paste(sprite('21 31'), (0, 4))
    im.paste(sprite('''
        2333333333333322
        57666677777aa652
        5632222322bdca42
        5634775375caab42
        5736655375bcca42
        57366553755aa542
        5636555376554442
        5636565376554452
        5636565375654452
        5636564375654452
        5636554376554432
        5636565376554432
        2136565376554442
        3136655375654442
        5778876577788542
        5555566655555442
        2444333344333321
    ''', WOOD | BRASS), (0, 15))
    return im


DOOR_ICON = '''
    ....12222221....
    ....27877652....
    ....26.66.62....
    ....26655652....
    ....26544552....
    ....26.55.52....
    ....26777762....
    ....24555432....
    ....27222ca2....
    ....27645452....
    ....26645452....
    ....26645452....
    ....26545452....
    ....26757652....
    ....25555542....
    ....11111111....
'''


def carving():
    # Beam and bracket faces sample only rows 5–10. The full tile also
    # appears on the framed fronts of cupboards and the seats of chairs.
    im = board('345').transpose(Image.Transpose.ROTATE_90)
    draw = ImageDraw.Draw(im)
    for y in (0, 11):
        draw.line((0, y, 15, y), WOOD['6'])
        draw.line((0, y+4, 15, y+4), WOOD['2'])
    fret = sprite('''
        23323232
        3dccccc2
        3c1312b2
        3c2dcbca
        cc2a1112
        11222112
    ''', WOOD | BRASS)
    im.paste(fret, (0, 5))
    im.paste(fret, (8, 5))
    return im


def drawer():
    im = board('345').transpose(Image.Transpose.ROTATE_90)
    draw = ImageDraw.Draw(im)
    draw.rectangle((0, 0, 15, 15), outline=WOOD['2'])
    draw.line([(1, 14), (1, 1), (14, 1)], WOOD['6'])
    draw.line([(2, 14), (14, 14), (14, 2)], WOOD['3'])
    draw.rectangle((4, 3, 11, 8), fill=WOOD['2'])
    draw.rectangle((4, 3, 11, 7), fill='#f5d9a7')
    draw.line((6, 5, 9, 5), WOOD['2'])
    im.paste(sprite('''
        abddba
        bcaacb
        2bccb2
        32aa23
    ''', WOOD | BRASS), (5, 10))
    return im


def handle():
    im = Image.new('RGBA', (16, 16), BRASS['c'])
    draw = ImageDraw.Draw(im)
    draw.rectangle((0, 0, 15, 15), outline=BRASS['a'], width=2)
    draw.line([(3, 12), (3, 2), (13, 2)], BRASS['d'], 2)
    draw.line([(5, 12), (12, 12), (12, 4)], BRASS['b'], 2)
    return im


PETALS = ramp('643d42 98515e c66878 d67e89 e79598 f5a9aa febdb8 ffd1c6 ffeadc ffdb86')
LEAVES = PETALS | {'g': (109, 83, 54), 'h': (132, 133, 68), 'l': (163, 162, 91)}

# Light catches the top of a spray, with a few olive leaves just below it.
# Offset the clusters across tile boundaries to avoid a repeating floral grid.
BLOSSOMS = (
    '''
    46676557.5577765
    5578665455556657
    5g67557855544777
    ..55357965446965
    ..3....655446565
    65.5.6662.546655
    .6.477765.5443.3
    73.4566533554.5.
    7.55476.33355.78
    6556576737h55479
    55677757896.5656
    66664557564..666
    66555556h553.5.6
    876554897533.5.7
    65445.4655456576
    56655..2.4456655
    ''',
    '''
    355..65.366...24
    5556.77.566655..
    .65669655g.665.6
    897.655557566533
    665.555.8966653.
    6357574.56457433
    776678645.57865.
    6666565453.66557
    552.57555.556..5
    455.7864545555.3
    h5555655h62.6..5
    555456.g..6.g..g
    544489753565h5.5
    76456652.78.65.6
    76455567.7966567
    554556733665.556
    ''',
    '''
    ..2.7555..36.665
    46.785552.435664
    676796455.2.5533
    544.65.6678.673h
    574...678796876.
    7656.5544565h64.
    76773.65555g.558
    5554.56...554666
    3.744565..5576.6
    .54555677.547755
    4444545653.44477
    447656645.555.65
    4876666557335.54
    465578..89635555
    656g7965564.5785
    3.655655.g.6.796
    ''',
    '''
    453..55535.44536
    7655.577.556.556
    8665666755897557
    755.669755665526
    53578765566544..
    6676654666666...
    8735564465787.57
    65364445.7665.76
    52h66445.55566.5
    .g.55664...565.6
    62.5hg64777764.4
    97...2.566964458
    6556.7.5665.5555
    55468965355.2765
    5555564435657866
    45333.6536.56755
    ''',
)


def leaves(v):
    return sprite(BLOSSOMS[v], LEAVES)


def sapling():
    return sprite('''
        .........76.....
        ........7876....
        .....l.66975.65.
        ...65.h4564.576.
        ..7876.g2..l564.
        .669754.31ghg...
        ..564g2.32...6..
        ..hg..32.2.6875.
        ....6..32157964.
        .l.576..326554h.
        .h6574h.32.ghg..
        ..g5432232......
        .......321......
        .......32.......
        .......32.......
        ......3212......
    ''', LEAVES | {k: BARK[v] for k, v in zip('0123', '0135')})


def frame():
    return board('456').transpose(Image.Transpose.ROTATE_90)


def lattice(mask):
    """Shade the carved silhouette without sacrificing the dragon's fine cuts."""
    im = Image.new('RGBA', mask.size)
    pixels = mask.load()
    timber = frame()
    for y in range(mask.height):
        for x in range(mask.width):
            tag = pixels[x, y]
            if not tag:
                continue
            lit = (x and not pixels[x-1, y]) or (y and not pixels[x, y-1])
            dark = (x+1 < mask.width and not pixels[x+1, y]) or (y+1 < mask.height and not pixels[x, y+1])
            if tag == 1 and not (lit or dark):
                color = timber.getpixel((x//8, y//8))
            else:
                tone = (0, 5, 3, 7, 8)[tag] + (2 if lit else -2 if dark else 0)
                color = WOOD[str(min(tone, 9))]
            im.putpixel((x, y), color)
    return im


# Vanilla sign / boat box UVs. Paint each face in its own orientation;
# an empty region between parts stays transparent (including chain links).
def box_uv(atlas, u, v, width, height, depth, top, side, end=None):
    end = side if end is None else end
    for i in range(2):
        atlas.paste(top.crop((0, 0, width, depth)), (u+depth+i*width, v))
        x = u+i*(depth+width)
        atlas.paste(end.crop((0, 0, depth, height)), (x, v+depth))
        atlas.paste(side.crop((0, 0, width, height)), (x+depth, v+depth))


def long_grain(shades):
    board_face = board(shades).transpose(Image.Transpose.ROTATE_90)
    im = Image.new('RGBA', (32, 16))
    im.paste(board_face)
    im.paste(board_face.transpose(Image.Transpose.FLIP_TOP_BOTTOM), (16, 0))
    return im


def sign(hanging):
    im = Image.new('RGBA', (64, 32))
    top = long_grain('567')
    if not hanging:
        # Three boards, with soft seams behind the lettering.
        face = long_grain('667')
        for row in (3, 7, 11):
            face.paste(long_grain('455').crop((0, row, 24, row+1)), (0, row))
        box_uv(im, 0, 0, 24, 12, 2, top, face, long_grain('445'))
        box_uv(im, 0, 14, 2, 14, 2, top, board('345'))
        return im
    face = long_grain('677')
    draw = ImageDraw.Draw(face)
    draw.line((0, 0, 13, 0), WOOD['8'])
    draw.line((0, 9, 13, 9), WOOD['4'])
    for x in (1, 12):
        draw.point((x, 0), IRON['j'])
        draw.point((x, 1), IRON['k'])
    box_uv(im, 0, 12, 14, 10, 2, top, face, board('456'))
    box_uv(im, 0, 0, 16, 2, 4, top, long_grain('345'))
    for u in (0, 3, 6, 9):
        chain = 'jkj k.j kij .j. .k. iji' if u < 6 else '.k. .j. jkj k.j jik .j.'
        im.paste(sprite(chain, IRON), (u, 6))
    # When attached directly under a beam the model switches to a V chain.
    sling = sprite('''
        ....jk
        ...kji
        ...ij.
        ..kj..
        .jk...
        .ji...
    ''', IRON)
    for u in (14, 26):
        im.paste(sling, (u, 6))
        im.paste(sling.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (u+6, 6))
    return im


def sign_icon(hanging):
    im = Image.new('RGBA', (16, 16))
    if hanging:
        for x in (2, 11):
            im.paste(sprite('iki klj iji .k. iji', IRON), (x, 0))
        face = sprite('''
            11211111111211
            28k88777788k81
            26667776666661
            25666556677761
            27677666766651
            26555666765661
            26667775566661
            24555666545541
            11111111111111
        ''', WOOD | IRON)
        im.paste(face, (1, 5))
    else:
        im.paste(sprite('''
            11111111111111
            27877756677761
            26556666555651
            23444434444341
            27766777766771
            26655556665561
            24555455665441
            11111111111111
        '''), (1, 1))
        im.paste(sprite('12 43 53 43 53 32 11'), (7, 9))
    return im


CHEST = ramp('2f2020 4a2c20 6d3f22 8e5025 a56127 b8792e cb8a35 e9a040 ffc761 ffdb82')


def cargo(im):
    lid = sprite('''
        000000000000
        177888887761
        176676666651
        166666556661
        165556666651
        166677766651
        165666666561
        176666655651
        166565666661
        166655666651
        155565555541
        000000000000
    ''', CHEST)
    rim = sprite('000000000000 177778777761 155566655551 000000000000', CHEST)
    shell = sprite('''
        122222222221
        155444455441
        166655556651
        156666666651
        155666555561
        156555666551
        144444444431
        000000000000
    ''', CHEST)
    box_uv(im, 0, 59, 12, 4, 12, lid, rim)
    box_uv(im, 0, 76, 12, 8, 12, lid, shell)
    clasp = sprite('kl lk kk ji', IRON)
    box_uv(im, 0, 59, 2, 4, 1, clasp, clasp)


def boat(chest):
    im = Image.new('RGBA', (128, 128 if chest else 64))
    top = long_grain('678')
    floor = long_grain('456')
    for y in range(3, 16, 4):
        floor.paste(long_grain('334').crop((0, y, 28, y+1)), (0, y))
    box_uv(im, 0, 0, 28, 16, 3, long_grain('345'), floor)
    for v, w in ((19, 18), (27, 16), (35, 28), (43, 28)):
        rail = long_grain('567')
        draw = ImageDraw.Draw(rail)
        draw.line((0, 0, w-1, 0), WOOD['7'])
        draw.line((0, 3, w-1, 3), WOOD['4'])
        draw.line((0, 5, w-1, 5), WOOD['3'])
        for x in (1, w-2):
            draw.point((x, 1), WOOD['3'])
            draw.point((x, 2), WOOD['6'])
        box_uv(im, 0, v, w, 6, 2, top, rail, board('345'))
    # Each paddle's blade nests in the gap between the shaft's UV islands.
    shaft = long_grain('345')
    for v in (0, 20):
        box_uv(im, 62, v, 2, 2, 18, shaft.transpose(Image.Transpose.ROTATE_90), shaft)
        blade = sprite('5677776 4566655 3445554 4556655 4566554 2344443')
        box_uv(im, 62, v, 1, 6, 7, board('456'), blade)
    if chest:
        cargo(im)
    return im


def boat_icon(chest):
    im = sprite('''
        ................
        ................
        ................
        ................
        .....0000.......
        ...00876500.....
        .008832235500...
        087346664347700.
        0658766655337800
        .057887555788630
        .024567788765420
        ..0234566654320.
        ....0023443200..
        ......002200....
        ........00......
        ................
    ''')
    if chest:
        im.alpha_composite(sprite('''
            ..00000.
            .0788860
            00000000
            06565530
            000lk000
            055kj430
            06665530
            05554420
            0000000.
        ''', CHEST | IRON), (7, 2))
    im.alpha_composite(sprite('''
        .00.........
        0870........
        .1750.......
        ..1651......
        ...1651.....
        ....1651....
        .....1651...
        ......16510.
        .......17650
        .......03650
        ........0340
        .........00.
    '''), (1, 3))
    return im


CORD = dict(zip('rst', ramp('962033 d93729 ff7143').values()))


def nail():
    return sprite('''
        .........ii.....
        ........ilki....
        ........ikjki...
        ........1ijkli..
        .......171ijkli.
        ......17641ijkli
        .....1s65421ijj.
        ....1stsr420.i..
        ....15rsr20.....
        ...17541r0......
        ..175420........
        .165420.........
        .15420..........
        .6420...........
        .210............
        ................
    ''', WOOD | IRON | CORD)


def sword_icon(level):
    colors = WOOD | BRASS | CORD
    colors.update(e=WOOD['8'] if level < 2 else BRASS['d'],
                  f=WOOD['4'] if level < 2 else BRASS['c'],
                  m=WOOD['7'] if level < 2 else BRASS['c'],
                  x=colors['r'] if not level else colors['s'],
                  y=WOOD['3'] if not level else colors['t'])
    return sprite('''
        .............000
        ............0ee0
        ...........0e7f0
        ..........0e7x40
        .........0e7y4f0
        ........0e7x4f0.
        ...0...0e7x4f0..
        ...00.0e7y4f0...
        ...070e7x4f0....
        ...047mx4f0.....
        ....047m400.....
        ...0s043770.....
        ..0s2100000.....
        .0m30...........
        rt00............
        srr.............
    ''', colors)


def blade(level):
    # Retain the relief, constellation and script across all three states.
    # The same longitudinal facets continue through the stepped tip's UVs.
    im = Image.new('RGBA', (16, 64))
    for i in range(4):
        im.paste(board('345'), (0, i*16))
    p = ImageDraw.Draw(im)
    for x, tone in zip((0, 1, 2, 3, 7, 8, 13, 14, 15), '027574561'):
        p.line((x, 0, x, 63), WOOD[tone])
    rune = CORD['s'] if level else '#86312c'
    shadow = CORD['r'] if level else WOOD['2']
    stars = [(10, 4), (4, 12), (11, 20)]
    p.line(stars, shadow, 2)
    for x, y in stars:
        p.ellipse((x-2, y-2, x+2, y+2), '#74121d')
        p.rectangle((x-1, y-1, x+1, y+1), rune)
        p.point((x, y), BRASS['d'] if level else WOOD['5'])
    for line in [[(3, 26), (12, 26)], [(5, 30), (10, 30)], [(8, 25), (8, 50), (5, 54)],
                 [(4, 35), (11, 32), (11, 41), (4, 41), (4, 38), (6, 38)],
                 [(11, 46), (13, 51), (11, 55)], [(3, 47), (3, 54), (5, 58), (10, 58)]]:
        p.line([(x+1, y+1) for x, y in line], shadow, 2)
        p.line(line, rune)
    if level == 2:
        for x in (2, 13):
            p.line((x, 0, x, 63), BRASS['c'])
            for y in (3, 12, 21, 29, 39, 49, 60):
                p.line((x, y, 4 if x == 2 else 11, y+1), BRASS['d'])
    return im


def save(t, name, im):
    path = t / (name + '.png')
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def accessories(t):
    save(t, 'block/peach_sapling', sapling())
    for hanging, prefix in ((False, ''), (True, 'hanging_')):
        folder = 'entity/signs/hanging' if hanging else 'entity/signs'
        save(t, folder + '/peach', sign(hanging))
        save(t, 'item/peach_' + prefix + 'sign', sign_icon(hanging))
    for chest, kind in ((False, 'boat'), (True, 'chest_boat')):
        save(t, 'entity/' + kind + '/peach', boat(chest))
        save(t, 'item/peach_' + kind, boat_icon(chest))


def surfaces(t):
    for v in range(4):
        suffix = f'_{v+1}' if v else ''
        save(t, 'block/peach_planks' + suffix, planks(v))
        save(t, 'block/peach_leaves' + suffix, leaves(v))
    for bare in (False, True):
        path = 'block/' + ('stripped_' if bare else '') + 'peach_log'
        save(t, path, log(bare, False))
        save(t, path + '_top', log(bare, True))
    timber = board('345')
    save(t, 'block/peach_timber', timber)
    save(t, 'block/peach_beam_side', timber.transpose(Image.Transpose.ROTATE_90))
    save(t, 'block/peach_carving', carving())
    panel = door()
    save(t, 'block/peach_door_top', panel.crop((0, 0, 16, 16)))
    save(t, 'block/peach_door_bottom', panel.crop((0, 16, 16, 32)))
    save(t, 'block/peach_trapdoor', door(True))
    save(t, 'item/peach_door', sprite(DOOR_ICON, WOOD | BRASS))


def storage(t):
    save(t, 'block/peach_medicine_drawer', drawer())
    save(t, 'block/peach_cabinet_brass', handle())


def generate(root):
    from artwork import make_lattice
    t = root / 'textures'
    surfaces(t)
    accessories(t)
    storage(t)
    save(t, 'block/peach_frame', frame())
    for i, motif in enumerate(('meander', 'dragon')):
        make_lattice(ROOT, t, 'peach', f'peach_{motif}_lattice', i)
    save(t, 'item/peach_nail', nail())
    for level, suffix in enumerate(('', '_blessed', '_tempered')):
        save(t, 'item/peach_sword' + suffix, sword_icon(level))
        save(t, 'item/peach_edge' + suffix, blade(level))


if __name__ == '__main__':
    import sys
    generate(Path(sys.argv[1]) if len(sys.argv) > 1 else ASSETS)
