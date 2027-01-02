#!/usr/bin/env python3
"""Writes the launch icons of Android: ic_splash_logo.xml (the logo, before Android 12) and ic_splash_logo_animated.xml
(the trail of light, Android 12+), which the system draws before any of the app runs.

The numbers are the ones of SplashTrail (sharedUi, ui/splash/SplashTrail.kt), where the same trail is drawn on iOS:
change them there and here together, then run this from the root of the repository.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/res/drawable"
SOURCE = ROOT / "sharedUi/src/commonMain/kotlin/com/emanuel5014/trainable/ui/redesign/ScreenBackgroundLayer.kt"

DURATION, LAYERS, LOGO_BOX = 1000, 7, 1184.22
ICON, BOX, GLYPH_X = 288, 187, 0.5034          # dp: the icon of the system and the logo's box in it
VIEWPORT = round(LOGO_BOX * ICON / BOX, 2)
SHIFT_X, SHIFT_Y = round(VIEWPORT / 2 - LOGO_BOX * GLYPH_X, 2), round((VIEWPORT - LOGO_BOX) / 2, 2)


def bezier(a, b, c, d):
    def ease(x):
        if x <= 0: return 0.0
        if x >= 1: return 1.0
        low, high = 0.0, 1.0
        for _ in range(40):
            t = (low + high) / 2; u = 1 - t
            if 3 * u * u * t * a + 3 * u * t * t * c + t ** 3 < x: low = t
            else: high = t
        u = 1 - t
        return 3 * u * u * t * b + 3 * u * t * t * d + t ** 3
    return ease


part = lambda t, start, length: min(1.0, max(0.0, (t - start) / length))
turn_ease, fade = bezier(.45, 0, .35, 1), bezier(.2, 0, 0, 1)
turn = lambda t: turn_ease(part(t, 40, 860))
length = lambda i, v: .42 * min(1, v * 3) * (1 - i / LAYERS)
head = lambda s, v: v * 1.12 + (.3 if s == 0 else 0)
light = lambda i, t: (1 if i == LAYERS - 1 else .2 + i * .05) * (1 - part(t, 800, 180))
ghost = lambda t: part(t, 0, 160) * (1 - part(t, 820, 160))
fill = lambda s, t: fade(part(t, 640 if s == 1 else 680, 320))

number = lambda v: f"{v:.4f}".rstrip("0").rstrip(".")


def frames(name, value, step=25):
    points = [(t, value(t)) for t in range(0, DURATION + 1, step)]
    # A point on the line between its neighbours says nothing
    kept = [p for i, p in enumerate(points) if i in (0, len(points) - 1) or
            abs(p[1] - (points[i - 1][1] + points[i + 1][1]) / 2) > 1e-5]
    rows = "".join(f'\n                    <keyframe android:fraction="{number(t / DURATION)}" android:value="{number(v)}" />' for t, v in kept)
    return f'''
                <propertyValuesHolder android:propertyName="{name}" android:valueType="floatType">{rows}
                </propertyValuesHolder>'''


def target(name, *holders):
    return f'''
    <target android:name="{name}">
        <aapt:attr name="android:animation">
            <objectAnimator android:duration="{DURATION}" android:interpolator="@android:interpolator/linear">{"".join(holders)}
            </objectAnimator>
        </aapt:attr>
    </target>'''


def gradient(attribute, pad):
    return f'''
{pad}<aapt:attr name="android:{attribute}">
{pad}    <gradient android:type="linear" android:startX="0" android:startY="0" android:endX="{LOGO_BOX}" android:endY="{LOGO_BOX}"
{pad}        android:startColor="?attr/splashStart" android:endColor="?attr/splashEnd" />
{pad}</aapt:attr>'''


NAMESPACES = 'xmlns:android="http://schemas.android.com/apk/res/android"\n    xmlns:aapt="http://schemas.android.com/aapt"'
VECTOR = f'''android:width="{ICON}dp" android:height="{ICON}dp" android:viewportWidth="{VIEWPORT}" android:viewportHeight="{VIEWPORT}"'''
GROUP = f'<group android:translateX="{SHIFT_X}" android:translateY="{SHIFT_Y}">'
HEAD = '<?xml version="1.0" encoding="utf-8"?>\n<!-- {} Written by tools/splash_icon.py. -->\n'

block = SOURCE.read_text().split("val logoPaths", 1)[1].split(").map", 1)[0]
paths = re.findall(r'"(M[^"]+)"', block)
assert len(paths) == 2
# The outline alone: a scrap of the leg's path is a contour of its own, with no length to run along
outlines = [p[:p.index("Z") + 1] for p in paths]

still = "".join(f'''
        <path android:pathData="{p}">{gradient("fillColor", " " * 12)}
        </path>''' for p in paths)
(OUT / "ic_splash_logo.xml").write_text(HEAD.format("The logo in the gradient of the theme, for the launch screen before Android 12.") + f'''<vector {NAMESPACES}
    {VECTOR}>
    {GROUP}{still}
    </group>
</vector>
''')

shapes, targets = [], []
for s, outline in enumerate(outlines):
    shapes.append(f'''
                <path android:name="ghost_{s}" android:pathData="{outline}" android:strokeColor="?attr/splashGhost" android:strokeWidth="13" android:strokeAlpha="0" />''')
    targets.append(target(f"ghost_{s}", frames("strokeAlpha", ghost, 20)))
    for i in range(LAYERS):
        shapes.append(f'''
                <path android:name="trail_{s}_{i}" android:pathData="{outline}" android:strokeWidth="{number(12 + i * 2.2)}" android:strokeLineCap="round" android:strokeLineJoin="round" android:strokeAlpha="0" android:trimPathEnd="0">{gradient("strokeColor", " " * 20)}
                </path>''')
        # The offset is kept over 0: the system wraps it with a remainder that keeps the sign
        targets.append(target(
            f"trail_{s}_{i}",
            frames("trimPathEnd", lambda t: length(i, turn(t))),
            frames("trimPathOffset", lambda t: 1 + head(s, turn(t)) - length(i, turn(t))),
            frames("strokeAlpha", lambda t: light(i, t) if t > 40 else 0, 20)))
for s, path in enumerate(paths):
    shapes.append(f'''
                <path android:name="fill_{s}" android:pathData="{path}" android:fillAlpha="0">{gradient("fillColor", " " * 20)}
                </path>''')
    targets.append(target(f"fill_{s}", frames("fillAlpha", lambda t: fill(s, t), 20)))

(OUT / "ic_splash_logo_animated.xml").write_text(HEAD.format(
    "The launch screen's icon on Android 12+: a light runs around the logo, then fills it.") + f'''<animated-vector {NAMESPACES}>
    <aapt:attr name="android:drawable">
        <vector {VECTOR}>
            {GROUP}{"".join(shapes)}
            </group>
        </vector>
    </aapt:attr>{"".join(targets)}
</animated-vector>
''')
