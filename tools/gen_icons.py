#!/usr/bin/env python3
"""Neon outline icons (gradient stroke + faint tinted glass fill), matching the user's icon pack.

Usage: python3 -I gen_icons2.py <drawable_out_dir> <layers.json> <preview.svg>
Icons live on a 48x48 viewport. Output: Android VectorDrawables, a JSON layer description
(for the HTML mockups) and a contact-sheet SVG.
"""
import json
import math
import sys

from shapely.geometry import LineString, Point
from shapely.ops import unary_union

SW = 2.6   # stroke width
PAL = {
    "orange": ("#FFD23F", "#FF8A00"),
    "blue": ("#2FA8FF", "#1A4BFF"),
    "violet": ("#A78BFF", "#5B3DFF"),
    "pink": ("#B26BFF", "#FF4FB0"),
}
FILL_ALPHA = 0x38


def f(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def circle(cx, cy, r):
    return (f"M{f(cx - r)},{f(cy)}a{f(r)},{f(r)} 0 1,1 {f(2 * r)},0"
            f"a{f(r)},{f(r)} 0 1,1 {f(-2 * r)},0z")


def rrect(x, y, w, h, r):
    return (f"M{f(x + r)},{f(y)}h{f(w - 2 * r)}a{f(r)},{f(r)} 0 0 1 {f(r)},{f(r)}"
            f"v{f(h - 2 * r)}a{f(r)},{f(r)} 0 0 1 {f(-r)},{f(r)}"
            f"h{f(-(w - 2 * r))}a{f(r)},{f(r)} 0 0 1 {f(-r)},{f(-r)}"
            f"v{f(-(h - 2 * r))}a{f(r)},{f(r)} 0 0 1 {f(r)},{f(-r)}z")


def poly(points):
    head, *rest = points
    return f"M{f(head[0])},{f(head[1])}" + "".join(f"L{f(x)},{f(y)}" for x, y in rest) + "z"


def line(x1, y1, x2, y2):
    return f"M{f(x1)},{f(y1)}L{f(x2)},{f(y2)}"


def geom_path(geom):
    geom = geom.simplify(0.02)
    coords = list(geom.exterior.coords)
    return "M" + "L".join(f"{f(x)},{f(y)}" for x, y in coords[:-1]) + "z"


def cloud(ox, oy, s):
    """Single closed outline of a cloud (pill + two bumps), 36 x 21 local units scaled by s."""
    pill = LineString([(ox + 7 * s, oy + 14 * s), (ox + 29 * s, oy + 14 * s)]).buffer(7 * s, quad_segs=24)
    b1 = Point(ox + 11 * s, oy + 9 * s).buffer(6 * s, quad_segs=24)
    b2 = Point(ox + 21 * s, oy + 8 * s).buffer(8 * s, quad_segs=24)
    return geom_path(unary_union([pill, b1, b2]))


def rays(cx, cy, r1, r2, angles):
    out = ""
    for deg in angles:
        a = math.radians(deg)
        dx, dy = math.sin(a), -math.cos(a)
        out += line(cx + dx * r1, cy + dy * r1, cx + dx * r2, cy + dy * r2)
    return out


def arc_flags(center, start, end, via):
    def ang(p):
        return math.atan2(p[1] - center[1], p[0] - center[0])
    a1, a2, av = ang(start), ang(end), ang(via)
    tau = 2 * math.pi
    if (av - a1) % tau < (a2 - a1) % tau:
        return (1 if (a2 - a1) % tau > math.pi else 0), 1
    return (1 if (a1 - a2) % tau > math.pi else 0), 0


def crescent(cx, cy, R, dx, dy, r2):
    d = math.hypot(dx, dy)
    a = (R * R - r2 * r2 + d * d) / (2 * d)
    h = math.sqrt(R * R - a * a)
    ux, uy = dx / d, dy / d
    mx, my = cx + ux * a, cy + uy * a
    p1 = (mx - uy * h, my + ux * h)
    p2 = (mx + uy * h, my - ux * h)
    far = (cx - ux * R, cy - uy * R)
    near = (cx + dx - ux * r2, cy + dy - uy * r2)
    l1, s1 = arc_flags((cx, cy), p1, p2, far)
    l2, s2 = arc_flags((cx + dx, cy + dy), p2, p1, near)
    return (f"M{f(p1[0])},{f(p1[1])}A{f(R)},{f(R)} 0 {l1},{s1} {f(p2[0])},{f(p2[1])}"
            f"A{f(r2)},{f(r2)} 0 {l2},{s2} {f(p1[0])},{f(p1[1])}z")


def closed(d, pal):
    return {"closed": True, "d": d, "pal": pal}


def opened(d, pal):
    return {"closed": False, "d": d, "pal": pal}


def icons():
    drops = "".join(line(x, 30, x - 2.5, 40.5) for x in (17, 24, 31))
    flakes = "".join(circle(x, y, 1.6) for x, y in (
        (15, 33.5), (24, 33.5), (33, 33.5), (19.5, 40), (28.5, 40)))
    bell = ("M24,5c-7.5,0 -12,5.5 -12,13v7l-4.5,6v2.5h33v-2.5l-4.5,-6v-7c0,-7.5 -4.5,-13 -12,-13z")
    return {
        "ic_wx_sun": [closed(circle(24, 24, 8), "orange"),
                      opened(rays(24, 24, 13, 19, range(0, 360, 45)), "orange")],
        "ic_wx_moon": [closed(crescent(23, 25, 16, 8, -6, 13), "violet")],
        "ic_wx_sun_cloud": [closed(circle(17, 15, 5.5), "orange"),
                            opened(rays(17, 15, 9, 12.5, [0, 45, 90, 225, 270, 315]), "orange"),
                            closed(cloud(12, 22, 0.72), "blue")],
        "ic_wx_moon_cloud": [closed(crescent(16, 14, 8.5, 4.5, -3, 7), "violet"),
                             closed(cloud(13, 23, 0.72), "blue")],
        "ic_wx_cloud": [closed(cloud(6, 13.5, 1), "blue")],
        "ic_wx_fog": [closed(cloud(7, 4, 0.9), "blue"),
                      opened(line(9, 30, 39, 30) + line(13, 36, 35, 36) + line(9, 42, 39, 42), "blue")],
        "ic_wx_rain": [closed(cloud(7, 5, 0.9), "blue"), opened(drops, "blue")],
        "ic_wx_snow": [closed(cloud(7, 5, 0.9), "blue"), closed(flakes, "blue")],
        "ic_wx_storm": [closed(cloud(7, 3, 0.9), "blue"),
                        closed(poly([(27, 25), (19, 36), (24.5, 36), (21.5, 45), (31.5, 32.5),
                                     (26, 32.5), (29.5, 25)]), "orange")],
        "ic_calendar": [closed(rrect(8, 10, 32, 30, 6), "blue"),
                        opened(line(16, 5, 16, 13) + line(32, 5, 32, 13) + line(8, 19, 40, 19), "blue")],
        "ic_alarm": [closed(bell, "pink"), opened("M20.5,38.5a3.5,3.5 0 0 0 7,0", "pink")],
    }


def merge(layers):
    """Merge layers that share palette + closed flag so each icon has few <path>s."""
    merged = {}
    order = []
    for layer in layers:
        key = (layer["pal"], layer["closed"])
        if key not in merged:
            merged[key] = {"closed": layer["closed"], "d": "", "pal": layer["pal"]}
            order.append(key)
        merged[key]["d"] += layer["d"]
    return [merged[k] for k in order]


def grad_xml(attr, pal, alpha=None, indent="        "):
    top, bottom = PAL[pal]
    if alpha is not None:
        top, bottom = f"#{alpha:02X}{top[1:]}", f"#{alpha:02X}{bottom[1:]}"
    else:
        top, bottom = f"#FF{top[1:]}", f"#FF{bottom[1:]}"
    return (f'{indent}<aapt:attr name="android:{attr}">\n'
            f'{indent}    <gradient android:endX="24" android:endY="48" android:startX="24" '
            f'android:startY="0" android:type="linear">\n'
            f'{indent}        <item android:color="{top}" android:offset="0" />\n'
            f'{indent}        <item android:color="{bottom}" android:offset="1" />\n'
            f'{indent}    </gradient>\n'
            f'{indent}</aapt:attr>\n')


def vector_xml(layers):
    body = ""
    for layer in merge(layers):
        body += (f'    <path\n        android:pathData="{layer["d"]}"\n'
                 f'        android:strokeLineCap="round"\n        android:strokeLineJoin="round"\n'
                 f'        android:strokeWidth="{SW}">\n')
        body += grad_xml("strokeColor", layer["pal"])
        if layer["closed"]:
            body += grad_xml("fillColor", layer["pal"], FILL_ALPHA)
        body += "    </path>\n"
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- Generated by tools/gen_icons.py. Edit the generator, not this file. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    xmlns:aapt="http://schemas.android.com/aapt"\n'
            '    android:width="48dp"\n    android:height="48dp"\n'
            '    android:viewportWidth="48"\n    android:viewportHeight="48">\n'
            f'{body}</vector>\n')


def svg_defs():
    out = "<defs>"
    for name, (top, bottom) in PAL.items():
        out += (f'<linearGradient id="g-{name}" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="48">'
                f'<stop offset="0" stop-color="{top}"/><stop offset="1" stop-color="{bottom}"/></linearGradient>'
                f'<linearGradient id="gf-{name}" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="48">'
                f'<stop offset="0" stop-color="{top}" stop-opacity=".22"/>'
                f'<stop offset="1" stop-color="{bottom}" stop-opacity=".22"/></linearGradient>')
    return out + "</defs>"


def svg_paths(layers):
    out = ""
    for layer in merge(layers):
        fill = f'url(#gf-{layer["pal"]})' if layer["closed"] else "none"
        out += (f'<path d="{layer["d"]}" fill="{fill}" stroke="url(#g-{layer["pal"]})" '
                f'stroke-width="{SW}" stroke-linecap="round" stroke-linejoin="round"/>')
    return out


def preview(all_icons):
    cell, cols = 120, 4
    rows = math.ceil(len(all_icons) / cols)
    body = ""
    for i, (name, layers) in enumerate(all_icons.items()):
        x, y = (i % cols) * cell + 12, (i // cols) * cell + 8
        body += (f'<g transform="translate({x},{y}) scale(1.9)">{svg_paths(layers)}</g>'
                 f'<text x="{x + 46}" y="{y + 104}" font-size="9" fill="#bbb" text-anchor="middle" '
                 f'font-family="sans-serif">{name}</text>')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{cols * cell}" height="{rows * cell + 8}">'
            f'{svg_defs()}<rect width="100%" height="100%" fill="#0a0814"/>{body}</svg>')


def main():
    out_dir, layers_json, preview_svg = sys.argv[1:4]
    all_icons = icons()
    for name, layers in all_icons.items():
        with open(f"{out_dir}/{name}.xml", "w", encoding="utf-8") as fh:
            fh.write(vector_xml(layers))
    json.dump({n: merge(l) for n, l in all_icons.items()}, open(layers_json, "w"))
    open(preview_svg, "w", encoding="utf-8").write(preview(all_icons))
    print(f"wrote {len(all_icons)} icons")


if __name__ == "__main__":
    main()
