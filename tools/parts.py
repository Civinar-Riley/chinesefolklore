"""Geometry in 1/16 block units. North faces the viewer."""
from pathlib import Path

TIMBER = {
    'pillar': [(3,0,3,13,16,13),(2,0,5,3,16,11),(13,0,5,14,16,11),(5,0,2,11,16,3),(5,0,13,11,16,14)],
    'beam': [(0,4,4,16,12,12)],
    'carved_beam': [(0,4,4,16,12,12),(0,3,3,16,5,13),(0,11,3,16,13,13)],
    'dougong': [(4,0,4,12,4,12),(2,4,5,14,7,11),(5,7,1,11,10,15),(0,10,5,16,13,11),
                (1,13,4,5,16,12),(11,13,4,15,16,12),(6,13,5,10,16,11)],
    'spandrel': [(0,12,5,16,16,11),(0,8,5,12,12,11),(0,4,5,8,8,11),(0,0,5,4,4,11)],
    'capital': [(3,0,3,13,8,13),(2,8,2,14,12,14),(1,12,1,15,16,15)]
}
STONE = {
    'sloping_tile': [(0,i*2,2*i,16,2*i+2,2*i+2) for i in range(8)],
    'eave_tile': [(0,7,0,16,10,16)]+[(i,10,0,i+2,11,16) for i in range(1,16,4)]+[(i,5,0,i+2,7,2) for i in range(1,16,4)],
    'upturned_eave': [(0,4,0,16,7,16),(0,7,0,16,9,8),(0,9,0,16,11,5),(0,11,0,16,14,2)],
    'ridge': [(0,0,2,16,3,14),(0,3,5,16,8,11),(0,8,6,16,10,10)],
    'sloping_ridge': [(5,i*2,2*i,11,2*i+3,2*i+2) for i in range(8)],
    'tile_end': [(4,3,5,12,11,9),(5,2,4,11,12,5),(3,4,4,13,10,5)],
    'chiwen': [(3,0,2,13,4,14),(4,4,4,12,10,13),(5,10,8,11,13,15),(6,13,12,10,16,16),(4,5,0,12,8,4),
               (3,8,2,5,11,5),(11,8,2,13,11,5),(7,9,4,9,15,7)],
    'wall_cap': [(0,0,0,16,3,16),(0,3,3,16,5,13),(0,5,6,16,7,10)],
    'square_base': [(0,0,0,16,4,16),(1,4,1,15,7,15),(2,7,2,14,10,14)],
    'round_base': [(0,0,0,16,3,16),(2,3,2,14,9,14),(1,3,4,15,9,12),(4,3,1,12,9,15)],
    'courtyard_wall': [(0,0,4,16,12,12),(0,12,1,16,14,15),(0,14,4,16,16,12)]
}

def generate_java(root):
    names = ', '.join('"'+k+'"' for k in TIMBER)
    path = root / 'src/main/java/com/civinar/chinesefolklore/BuildingParts.java'
    with path.open('w', encoding='utf8', newline=chr(10)) as out:
        print('''package com.civinar.chinesefolklore;

import java.util.*;

// Generated from tools/parts.py. The client models use the same coordinates.
final class BuildingParts {
    static final Set<String> TIMBER = Set.of(''' + names + ''');
    static final Map<String, int[][]> BOXES = new LinkedHashMap<>();
    static {''', file=out)
        for key,parts in (TIMBER | STONE).items():
            boxes = ', '.join('{' + ','.join(map(str, box)) + '}' for box in parts)
            print('        BOXES.put("'+key+'", new int[][]{'+boxes+'});',file=out)
        print('    }',file=out)
        print('}',file=out)

if __name__ == '__main__':
    generate_java(Path(__file__).resolve().parents[1])
