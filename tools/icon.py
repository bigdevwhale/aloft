"""Writes the launcher icon and docs/logo.png from the Codex picture tools/art/raw/icon.png (see tools/art.py).

python tools/icon.py

The adaptive icon's background layer is the picture itself, scaled into the safe zone over its own edge colour
with feathered edges, so any mask shape crops only sky. The foreground is empty. The monochrome layer and the
notification icon are one smooth vector silhouette: the island with the sylph above it.
"""
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
SRC = ROOT / "tools/art/raw/icon.png"

# The island and the sylph, on a 24×24 grid.
SILHOUETTE = (
    "M3,11.2C3,9.4 7,8 12,8C17,8 21,9.4 21,11.2C21,12.2 20.2,12.9 19,13.3"
    "L13.3,21.4C12.7,22.3 11.3,22.3 10.7,21.4L5,13.3C3.8,12.9 3,12.2 3,11.2Z"
    "M15.5,1.6C17.1,1.6 18.3,2.8 18.3,4.2C18.3,5.6 17.2,6.6 15.8,6.7C15,7.4 13.6,7.6 12.6,7.2"
    "C13.4,6.9 13.6,6.3 13.4,5.7C12.9,5.3 12.7,4.8 12.7,4.2C12.7,2.8 13.9,1.6 15.5,1.6Z"
)


def vector(size_dp, viewport, path, inset=0.0):
    scale = (viewport - 2 * inset) / 24
    group = f'    <group android:translateX="{inset}" android:translateY="{inset}" android:scaleX="{scale:.4f}" android:scaleY="{scale:.4f}">\n'
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{size_dp}dp"\n    android:height="{size_dp}dp"\n    android:viewportWidth="{viewport}"\n    android:viewportHeight="{viewport}">\n'
        + group + f'        <path android:fillColor="#FFFFFFFF" android:pathData="{path}" />\n    </group>\n</vector>\n'
    )


def main():
    src = Image.open(SRC).convert("RGB")
    n = 432
    # The edge colour, from a thin frame round the picture.
    small = src.resize((32, 32), Image.LANCZOS)
    edge = [small.getpixel((x, y)) for x in range(32) for y in range(32) if x in (0, 31) or y in (0, 31)]
    bg = tuple(sum(c[i] for c in edge) // len(edge) for i in range(3))
    layer = Image.new("RGB", (n, n), bg)
    inner = round(n * 0.86)
    pic = src.resize((inner, inner), Image.LANCZOS)
    mask = Image.new("L", (inner, inner), 0)
    pad = inner // 14
    ImageDraw.Draw(mask).rounded_rectangle((pad, pad, inner - pad, inner - pad), radius=inner // 5, fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(pad * .7))
    off = (n - inner) // 2
    layer.paste(pic, (off, off), mask)
    nodpi = RES / "drawable-nodpi"
    nodpi.mkdir(parents=True, exist_ok=True)
    layer.save(nodpi / "ic_launcher_art.webp", quality=92)

    draw = RES / "drawable"
    (draw / "ic_launcher_background.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n<bitmap xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:src="@drawable/ic_launcher_art"\n    android:filter="true"\n    android:gravity="fill" />\n', encoding="utf-8", newline="\n")
    (draw / "ic_launcher_foreground.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n<shape xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <solid android:color="#00000000" />\n</shape>\n', encoding="utf-8", newline="\n")
    (draw / "ic_launcher_monochrome.xml").write_text(vector(108, 108, SILHOUETTE, inset=27), encoding="utf-8", newline="\n")
    (draw / "ic_stat_isle.xml").write_text(vector(24, 24, SILHOUETTE), encoding="utf-8", newline="\n")
    xml = RES / "mipmap-anydpi-v26/ic_launcher.xml"
    xml.write_text(xml.read_text(encoding="utf-8").replace("@drawable/ic_launcher_foreground\" />\n    <monochrome android:drawable=\"@drawable/ic_launcher_foreground",
                                                           "@drawable/ic_launcher_foreground\" />\n    <monochrome android:drawable=\"@drawable/ic_launcher_monochrome"),
                   encoding="utf-8", newline="\n")

    # The logo for the README: the picture with rounded corners.
    logo = src.resize((512, 512), Image.LANCZOS).convert("RGBA")
    m = Image.new("L", (512, 512), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, 511, 511), radius=112, fill=255)
    logo.putalpha(ImageChops.multiply(logo.getchannel("A"), m))
    (ROOT / "docs").mkdir(exist_ok=True)
    logo.save(ROOT / "docs/logo.png")


if __name__ == "__main__":
    main()
