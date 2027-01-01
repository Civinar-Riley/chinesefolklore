"""Fit axis-aligned furniture geometry into Minecraft's 16-pixel GUI item area."""
from itertools import product
from math import cos, radians, sin


def fitted_gui(elements, rotation, max_scale, size=14):
    # ItemTransform applies Rx * Ry * Rz after scaling, around model point (8, 8, 8).
    rx, ry, rz = map(radians, rotation)
    projected = []
    for element in elements:
        for point in product(*zip(element['from'], element['to'])):
            x, y, z = (value - 8 for value in point)
            x, y = cos(rz) * x - sin(rz) * y, sin(rz) * x + cos(rz) * y
            x, z = cos(ry) * x + sin(ry) * z, -sin(ry) * x + cos(ry) * z
            y, z = cos(rx) * y - sin(rx) * z, sin(rx) * y + cos(rx) * z
            projected.append((x, y))
    bounds = [(min(p[i] for p in projected), max(p[i] for p in projected)) for i in range(2)]
    scale = min(max_scale, *(size / (high - low) for low, high in bounds))
    return dict(rotation=rotation,
                translation=[*(round(-(low + high) * scale / 2, 6) for low, high in bounds), 0],
                scale=[round(scale, 6)] * 3)
