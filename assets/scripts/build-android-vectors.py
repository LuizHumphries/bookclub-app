#!/usr/bin/env python3
"""Generate the Android vector drawables from the SVG masters (streak-frame accents and
reading-volume markers). Deterministic: the same masters always yield the same XML.

    python3 assets/scripts/build-android-vectors.py           # write the drawables
    python3 assets/scripts/build-android-vectors.py --check   # fail if any committed drawable drifts

Supported SVG subset (all the masters use): <path> with absolute M/L/H/V/C/Q/Z data, fill and
stroke as #hex or url(#linearGradient), stroke-width/linecap/linejoin, opacity/stroke-opacity,
objectBoundingBox linear gradients, and translate/rotate/scale transforms on <path> or <g>.
Anything else raises, so a new construct is never silently dropped.
"""
import math
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app-android/app/src/main/res/drawable"
SVG = "{http://www.w3.org/2000/svg}"
SOURCES = [
    ("illustration/streak-frame", "streak_frame_"),
    ("illustration/reading-markers", "ic_reading_"),
]


def num(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def fixed(v):
    return f"{v:.2f}"


def color(c):
    c = c.strip()
    if not c.startswith("#"):
        raise ValueError(f"unsupported colour {c}")
    h = c[1:]
    if len(h) == 3:
        h = "".join(ch * 2 for ch in h)
    if len(h) != 6:
        raise ValueError(f"unsupported colour {c}")
    return "#FF" + h.upper()


def tokens(d):
    return re.findall(r"[MLHVCQZ]|-?\d*\.?\d+(?:e-?\d+)?", d)


def segments(d):
    """Yield (cmd, [absolute points]) with the current point folded in as the first point."""
    toks, i, cur, start, cmd = tokens(d), 0, (0.0, 0.0), (0.0, 0.0), None
    arity = {"M": 1, "L": 1, "H": 1, "V": 1, "C": 3, "Q": 2}
    while i < len(toks):
        if toks[i] in "MLHVCQZ":
            cmd = toks[i]
            i += 1
            if cmd == "Z":
                yield "Z", [cur, start]
                cur = start
                continue
        elif cmd is None or cmd == "Z":
            raise ValueError("number without command")
        n = arity[cmd]
        if cmd in "HV":
            v = float(toks[i]); i += 1
            pt = (v, cur[1]) if cmd == "H" else (cur[0], v)
            yield "L", [cur, pt]
            cur = pt
            continue
        pts = [(float(toks[i + 2 * k]), float(toks[i + 2 * k + 1])) for k in range(n)]
        i += 2 * n
        if cmd == "M":
            cur = start = pts[0]
            if i < len(toks) and toks[i] not in "MLHVCQZ":
                cmd = "L"
            continue
        yield cmd, [cur] + pts
        cur = pts[-1]


def bbox(d):
    xs, ys = [], []
    for cmd, pts in segments(d):
        for axis, out in ((0, xs), (1, ys)):
            v = [p[axis] for p in pts]
            out.extend([v[0], v[-1]])
            if cmd == "C":
                a = -v[0] + 3 * v[1] - 3 * v[2] + v[3]
                b = 2 * (v[0] - 2 * v[1] + v[2])
                c = v[1] - v[0]
                A, B, C = 3 * a, 3 * b, 3 * c
                ts = []
                if abs(A) < 1e-12:
                    if abs(B) > 1e-12:
                        ts = [-C / B]
                else:
                    disc = B * B - 4 * A * C
                    if disc >= 0:
                        r = math.sqrt(disc)
                        ts = [(-B + r) / (2 * A), (-B - r) / (2 * A)]
                for t in ts:
                    if 0 < t < 1:
                        m = 1 - t
                        out.append(m**3 * v[0] + 3 * m * m * t * v[1] + 3 * m * t * t * v[2] + t**3 * v[3])
            elif cmd == "Q":
                den = v[0] - 2 * v[1] + v[2]
                if abs(den) > 1e-12:
                    t = (v[0] - v[1]) / den
                    if 0 < t < 1:
                        m = 1 - t
                        out.append(m * m * v[0] + 2 * m * t * v[1] + t * t * v[2])
    return min(xs), min(ys), max(xs), max(ys)


def gradients(root):
    out = {}
    for g in root.iter(SVG + "linearGradient"):
        if g.get("gradientUnits", "objectBoundingBox") != "objectBoundingBox" or g.get("gradientTransform"):
            raise ValueError("unsupported gradient")
        stops = [(float(s.get("offset", "0")), color(s.get("stop-color"))) for s in g.iter(SVG + "stop")]
        out[g.get("id")] = (
            [float(g.get(k, dflt)) for k, dflt in (("x1", "0"), ("y1", "0"), ("x2", "1"), ("y2", "0"))],
            stops,
        )
    return out


def gradient_xml(ref, grads, box, indent):
    (x1, y1, x2, y2), stops = grads[ref]
    x0, y0, xe, ye = box
    w, h = xe - x0, ye - y0
    pad = " " * indent
    lines = [
        f'{pad}<gradient',
        f'{pad}    android:type="linear"',
        f'{pad}    android:startX="{fixed(x0 + x1 * w)}"',
        f'{pad}    android:startY="{fixed(y0 + y1 * h)}"',
        f'{pad}    android:endX="{fixed(x0 + x2 * w)}"',
        f'{pad}    android:endY="{fixed(y0 + y2 * h)}">',
    ]
    lines += [f'{pad}<item android:offset="{num(o)}" android:color="{c}"/>' for o, c in stops]
    lines.append(f"{pad}</gradient>")
    return "\n".join(lines)


def paint(value, grads):
    if value in (None, "none"):
        return None
    m = re.fullmatch(r"url\(#([^)]+)\)", value)
    return ("grad", m.group(1)) if m else ("solid", color(value))


def group_attrs(transform):
    """translate/rotate/scale in SVG order -> Android group attrs (same scale, rotate, translate order)."""
    attrs, order = [], []
    for name, args in re.findall(r"(\w+)\(([^)]*)\)", transform or ""):
        a = [float(x) for x in re.split(r"[ ,]+", args.strip())]
        order.append(name)
        if name == "translate":
            attrs += [("translateX", a[0]), ("translateY", a[1] if len(a) > 1 else 0.0)]
        elif name == "rotate":
            if len(a) != 1:
                raise ValueError("rotate about a point is unsupported")
            attrs.append(("rotation", a[0]))
        elif name == "scale":
            attrs += [("scaleX", a[0]), ("scaleY", a[1] if len(a) > 1 else a[0])]
        else:
            raise ValueError(f"unsupported transform {name}")
    if order != sorted(order, key=["translate", "rotate", "scale"].index):
        raise ValueError(f"transform order {order} is not translate, rotate, scale")
    return [(k, v) for k, v in attrs if not (k.startswith("scale") and v == 1.0)]


def path_xml(el, grads, indent):
    pad = " " * indent
    d = el.get("d")
    box = bbox(d)
    fill, stroke = paint(el.get("fill"), grads), paint(el.get("stroke"), grads)
    nested, attrs = [], [f'android:pathData="{d}"']
    for prop, p in (("fillColor", fill), ("strokeColor", stroke)):
        if not p:
            continue
        if p[0] == "solid":
            attrs.append(f'android:{prop}="{p[1]}"')
        else:
            nested.append(
                f'{pad}    <aapt:attr name="android:{prop}">\n'
                f"{gradient_xml(p[1], grads, box, indent + 8)}\n{pad}    </aapt:attr>"
            )
    if stroke:
        attrs.append(f'android:strokeWidth="{num(float(el.get("stroke-width", "1")))}"')
        attrs.append(f'android:strokeLineCap="{el.get("stroke-linecap", "butt")}"')
        if el.get("stroke-linejoin"):
            attrs.append(f'android:strokeLineJoin="{el.get("stroke-linejoin")}"')
    for src, props in (("stroke-opacity", ["strokeAlpha"]), ("opacity", [p for p, v in (("fillAlpha", fill), ("strokeAlpha", stroke)) if v])):
        if el.get(src) is not None:
            attrs += [f'android:{p}="{num(float(el.get(src)))}"' for p in props]
    body = "\n".join(f"{pad}    {a}" for a in attrs)
    head = f"{pad}<path\n{body}"
    return head + (f'>\n' + "\n".join(nested) + f"\n{pad}</path>" if nested else "/>")


def convert(svg_path):
    root = ET.parse(svg_path).getroot()
    grads = gradients(root)
    vb = [float(x) for x in root.get("viewBox").split()]
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- Generated by assets/scripts/build-android-vectors.py from the SVG master; do not edit. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    xmlns:aapt="http://schemas.android.com/aapt"',
        f'    android:width="{num(float(root.get("width")))}dp"',
        f'    android:height="{num(float(root.get("height")))}dp"',
        f'    android:viewportWidth="{num(vb[2])}"',
        f'    android:viewportHeight="{num(vb[3])}">',
    ]

    def walk(el, indent, inherited_fill):
        for child in el:
            tag = child.tag.replace(SVG, "")
            if tag in ("defs", "title", "desc"):
                continue
            if tag not in ("path", "g"):
                raise ValueError(f"unsupported element <{tag}> in {svg_path.name}")
            if child.get("fill") is None and tag == "path":
                child.set("fill", inherited_fill)
            ga = group_attrs(child.get("transform"))
            sub = indent
            if ga:
                lines.append(" " * indent + "<group\n" + "\n".join(f'{" " * indent}    android:{k}="{num(v)}"' for k, v in ga) + ">")
                sub = indent + 4
            if tag == "g":
                walk(child, sub, inherited_fill)
            else:
                lines.append(path_xml(child, grads, sub))
            if ga:
                lines.append(" " * indent + "</group>")

    walk(root, 4, root.get("fill", "black"))
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def main():
    check = "--check" in sys.argv
    drift = []
    for rel, prefix in SOURCES:
        for svg in sorted((ROOT / "assets" / rel).glob("*.svg")):
            name = prefix + svg.stem.replace("-", "_") + ".xml"
            if prefix == "ic_reading_" and not svg.stem.startswith("book-"):
                continue
            out, text = RES / name, convert(svg)
            if check:
                if not out.exists() or out.read_text() != text:
                    drift.append(name)
            else:
                out.write_text(text)
    if drift:
        print("Android vector drawables drift from the SVG masters: " + ", ".join(drift), file=sys.stderr)
        sys.exit(1)
    print("ok" if check else "written")


if __name__ == "__main__":
    main()
