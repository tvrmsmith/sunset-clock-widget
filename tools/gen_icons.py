#!/usr/bin/env python3
"""Generates the widget's vector icons (Android VectorDrawable XML) plus a preview sheet.

Usage: python3 -I tools/gen_icons.py <drawable_dir> [preview.svg]

Every icon is one filled path with a sunset gradient (amber -> orange -> pink),
drawn on a 48x48 viewport. Shapes are built from circles, rounded rects and polygons
so they are easy to tweak.
"""
import math
import sys

GRADIENT = [(0.0, "#FFFFC247"), (0.55, "#FFFF6A1A"), (1.0, "#FFFF2E7E")]


def f(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def circle(cx, cy, r):
    # sweep=1 keeps circles clockwise, matching rrect, so overlaps merge instead of cancelling.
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


def cloud(ox, oy, s):
    """Cloud whose local box is 36 wide x 21 tall, scaled by s and placed at (ox, oy)."""
    return (rrect(ox, oy + 7 * s, 36 * s, 14 * s, 7 * s)
            + circle(ox + 11 * s, oy + 9 * s, 6 * s)
            + circle(ox + 21 * s, oy + 8 * s, 8 * s))


def rays(cx, cy, r1, r2, width, angles):
    out = ""
    for deg in angles:
        a = math.radians(deg)
        dx, dy = math.sin(a), -math.cos(a)   # 0 deg = up, clockwise
        px, py = -dy, dx
        hw = width / 2
        out += poly([
            (cx + dx * r1 + px * -hw, cy + dy * r1 + py * -hw),
            (cx + dx * r2 + px * -hw, cy + dy * r2 + py * -hw),
            (cx + dx * r2 + px * hw, cy + dy * r2 + py * hw),
            (cx + dx * r1 + px * hw, cy + dy * r1 + py * hw),
        ])
    return out


def arc_flags(center, start, end, via):
    """SVG (large-arc, sweep) flags for the arc start->end on a circle that passes through via."""
    def ang(p):
        return math.atan2(p[1] - center[1], p[0] - center[0])
    a1, a2, av = ang(start), ang(end), ang(via)
    tau = 2 * math.pi
    cw_to_via = (av - a1) % tau
    cw_to_end = (a2 - a1) % tau
    if cw_to_via < cw_to_end:        # clockwise from start reaches via before end
        return (1 if cw_to_end > math.pi else 0), 1
    ccw_span = (a1 - a2) % tau
    return (1 if ccw_span > math.pi else 0), 0


def crescent(cx, cy, R, dx, dy, r2):
    """Circle (cx,cy,R) minus a cutter circle offset by (dx,dy) with radius r2."""
    d = math.hypot(dx, dy)
    a = (R * R - r2 * r2 + d * d) / (2 * d)
    h = math.sqrt(R * R - a * a)
    ux, uy = dx / d, dy / d
    mx, my = cx + ux * a, cy + uy * a
    p1 = (mx - uy * h, my + ux * h)
    p2 = (mx + uy * h, my - ux * h)
    far = (cx - ux * R, cy - uy * R)                      # outer circle, side away from cutter
    near = (cx + dx - ux * r2, cy + dy - uy * r2)         # cutter circle, side facing outer center
    l1, s1 = arc_flags((cx, cy), p1, p2, far)
    l2, s2 = arc_flags((cx + dx, cy + dy), p2, p1, near)
    return (f"M{f(p1[0])},{f(p1[1])}A{f(R)},{f(R)} 0 {l1},{s1} {f(p2[0])},{f(p2[1])}"
            f"A{f(r2)},{f(r2)} 0 {l2},{s2} {f(p1[0])},{f(p1[1])}z")


def icons():
    sun = circle(24, 24, 8.5) + rays(24, 24, 13, 20, 3.4, range(0, 360, 45))
    moon = crescent(23, 25, 16, 8, -6, 13)
    sun_cloud = (circle(17, 15, 6) + rays(17, 15, 9.5, 14.5, 2.8, [0, 45, 90, 225, 270, 315])
                 + cloud(12, 22, 0.72))
    moon_cloud = crescent(16, 14, 8.5, 4.5, -3, 7) + cloud(13, 23, 0.72)
    plain_cloud = cloud(6, 13.5, 1)
    fog = (cloud(7, 4, 0.9) + rrect(9, 28, 30, 3.6, 1.8) + rrect(13, 34, 26, 3.6, 1.8)
           + rrect(9, 40, 30, 3.6, 1.8))
    rain = cloud(7, 5, 0.9) + "".join(
        poly([(x, 29), (x + 3, 29), (x + 0.5, 40.5), (x - 2.5, 40.5)]) for x in (16, 23.5, 31))
    snow = cloud(7, 5, 0.9) + "".join(circle(x, y, 2.3) for x, y in (
        (15, 33.5), (24, 33.5), (33, 33.5), (19.5, 40.5), (28.5, 40.5)))
    storm = cloud(7, 4, 0.9) + poly([(27, 26), (18, 37.5), (24, 37.5), (21, 47), (32, 34), (26, 34), (30, 26)])
    # Calendar: outer body clockwise, window hole counter-clockwise, tabs and date squares clockwise.
    calendar = (rrect(7, 9, 34, 32, 5) + "M11,19v18h26v-18z" + "M14,3h4v8h-4z" + "M30,3h4v8h-4z"
                + "M15,23h6v5h-6z" + "M27,23h6v5h-6z" + "M15,30h6v4h-6z")
    bell = ("M24,5c-7.5,0 -12,5.5 -12,13v7l-4.5,6v2.5h33v-2.5l-4.5,-6v-7c0,-7.5 -4.5,-13 -12,-13z"
            + circle(24, 40.5, 3.5))
    return {
        "ic_wx_sun": sun, "ic_wx_moon": moon, "ic_wx_sun_cloud": sun_cloud,
        "ic_wx_moon_cloud": moon_cloud, "ic_wx_cloud": plain_cloud, "ic_wx_fog": fog,
        "ic_wx_rain": rain, "ic_wx_snow": snow, "ic_wx_storm": storm,
        "ic_calendar": calendar, "ic_alarm": bell,
    }


def vector_xml(path):
    items = "\n".join(
        f'                <item android:color="{c}" android:offset="{o}" />' for o, c in GRADIENT)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by tools/gen_icons.py. Edit the generator, not this file. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="48dp"
    android:height="48dp"
    android:viewportWidth="48"
    android:viewportHeight="48">
    <path android:pathData="{path}">
        <aapt:attr name="android:fillColor">
            <gradient
                android:endX="24"
                android:endY="48"
                android:startX="24"
                android:startY="0"
                android:type="linear">
{items}
            </gradient>
        </aapt:attr>
    </path>
</vector>
'''


def preview_svg(all_icons):
    cell, cols = 120, 4
    rows = math.ceil(len(all_icons) / cols)
    stops = "".join(f'<stop offset="{o}" stop-color="#{c[3:]}"/>' for o, c in GRADIENT)
    body = ""
    for i, (name, path) in enumerate(all_icons.items()):
        x, y = (i % cols) * cell + 12, (i // cols) * cell + 12
        body += (f'<g transform="translate({x},{y}) scale(1.9)"><path d="{path}" fill="url(#g)"/></g>'
                 f'<text x="{x + 46}" y="{y + 108}" font-size="9" fill="#bbb" text-anchor="middle" '
                 f'font-family="sans-serif">{name}</text>')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{cols * cell}" height="{rows * cell + 8}">'
            f'<defs><linearGradient id="g" x1="0" y1="0" x2="0" y2="48" gradientUnits="userSpaceOnUse">'
            f'{stops}</linearGradient></defs><rect width="100%" height="100%" fill="#14102a"/>{body}</svg>')


def main():
    out_dir = sys.argv[1]
    all_icons = icons()
    for name, path in all_icons.items():
        with open(f"{out_dir}/{name}.xml", "w", encoding="utf-8") as fh:
            fh.write(vector_xml(path))
    if len(sys.argv) > 2:
        with open(sys.argv[2], "w", encoding="utf-8") as fh:
            fh.write(preview_svg(all_icons))
    print(f"wrote {len(all_icons)} icons")


if __name__ == "__main__":
    main()
