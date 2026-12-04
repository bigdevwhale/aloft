"""
Draws the app's pictures with Codex image generation and cuts them out for the app.

    python tools/art.py gen [names...]   # ask Codex for the missing pictures (or the named ones again)
    python tools/art.py cut              # key out the backgrounds into app/src/main/res/drawable-nodpi

Every picture is generated on a flat chroma-key colour, then the colour is keyed out, despilled,
trimmed and scaled down to a WebP. Raw generations are kept in tools/art/raw so a cut can be redone
without asking Codex again. Spirits at other stages are drawn from their grown picture as a reference,
so a spirit stays the same character as it grows.
"""
import json
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RAW = ROOT / "tools" / "art" / "raw"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"

STYLE = (
    "Fantasy bestiary illustration in the style of an old hand-coloured engraving: fine black etched linework with "
    "careful cross-hatching for the shading, limited hand-tinted watercolour colours laid flat over the lines, many small "
    "details, like a page from a medieval book of magical creatures and curiosities. Cute and friendly, never scary. "
    "No 3D render look, no glossy highlights, no airbrushed gradients, no text, no letters, no frame, no border, no ground, "
    "no cast shadow, no scenery. One single subject, centred, fully visible with a generous empty margin on every side. "
)
GREEN = "#00FF00"
MAGENTA = "#FF00FF"


def bg(key):
    return f"The whole background is one perfectly flat solid {key} colour (a chroma key), with no gradient, no vignette and no texture. Never use that colour on the subject."


# name: (key colour, reference picture or None, size in px of the longest side, prompt)
A = {}


def add(name, prompt, key=MAGENTA, ref=None, size=512, aspect="square"):
    A[name] = dict(key=key, ref=ref, size=size, aspect=aspect, prompt=prompt)


SPIRIT = {
    "air": ("a sylph, the spirit of air: a soft pale sky-blue wispy little ghost with a round head, a flowing "
            "tail of wind instead of legs, two small wispy arms, a happy face with closed smiling eyes and rosy cheeks", GREEN),
    "earth": ("a golem, the spirit of earth: a sturdy rounded little stone golem of warm grey-brown boulders, short "
              "stubby legs and big round fists, a tuft of green moss on its head, a small glowing amber diamond rune on its chest, "
              "two warm amber eyes, calm and kind", GREEN),
    "water": ("an undine, the spirit of water: a cute translucent water-drop spirit girl, the body one big rounded droplet "
              "of clear blue water with a wavy crest like hair, little bubbles inside, big friendly eyes and a giggling smile", GREEN),
    "wood": ("a dryad, the spirit of wood: a small cute tree spirit with a big round fluffy crown of fresh green leaves "
             "with two tiny pink blossoms, a short warm-brown bark body with a gentle sleepy face and tiny root feet", MAGENTA),
    "fire": ("a salamander, the spirit of fire: a cute chubby red-orange salamander lizard on four short legs, warm "
             "yellow spots along its back, a cheerful face, and a little bright flame burning on the tip of its curled tail", GREEN),
}
for e, (who, key) in SPIRIT.items():
    add(f"spirit_{e}_2", f"Character design: {who}. A full-body, standing, three-quarter view.", key)
    add(f"spirit_{e}_1", f"The same character as the reference picture, as a baby: smaller, rounder, simpler and younger, "
        f"with the same colours and features. It is {who}.", key, ref=f"spirit_{e}_2")
    great = {
        "air": "with a small glowing crystal floating above its head and a longer, grander tail of wind",
        "earth": "bigger and grander, with pale blue crystals growing from its shoulders and a brighter rune",
        "water": "grander, with a string of white pearls round its crest and a small swirl of water around it",
        "wood": "grander, with small branching antlers of twigs, more blossoms and a few floating leaves",
        "fire": "grander, with a crown of glowing embers along its back and a bigger, brighter tail flame",
    }[e]
    add(f"spirit_{e}_3", f"The same character as the reference picture, fully grown into a great spirit: {great}. "
        f"Keep the same colours, face and style. It is {who}.", key, ref=f"spirit_{e}_2")
    add(f"spirit_{e}_sleep", f"The same character as the reference picture, peacefully asleep: eyes closed, curled up "
        f"comfortably, calm. Keep the same colours and style. It is {who}.", key, ref=f"spirit_{e}_2")

GUEST = {
    "wanderer": ("a mysterious little wanderer in a long hooded violet cloak with a walking staff and a small lantern, only two "
                 "glowing eyes visible under the hood", GREEN),
    "thunderbird": ("a thunderbird: a proud storm bird of deep indigo and electric yellow with small lightning-shaped crest "
                    "feathers, wings spread", MAGENTA),
    "frost": ("Jack Frost as a small frost sprite: a round icy-white and pale-blue little old fellow with a long frosty beard, "
              "a snowflake-tipped hat and rosy cheeks", GREEN),
    "sunhare": ("a sunbeam hare: a glowing golden-yellow hare made of warm sunlight with long ears and a soft halo", MAGENTA),
    "snowowl": ("a snowy owl: a round fluffy white owl with a few grey speckles and big golden eyes", MAGENTA),
    "mistling": ("a mistling: a small shy creature made of soft grey-lavender fog, a round misty body fading at the edges, "
                 "two small dark eyes", GREEN),
    "drizzle": ("Drizzle: a small round grey-blue rain cloud with a happy face, a few raindrops falling from it", MAGENTA),
    "robin": ("a dawn robin: a small round robin bird with an orange-red breast and brown back, perched upright", GREEN),
    "firefly": ("a midnight firefly: a cute small firefly with a deep blue body, transparent wings and a big warm glowing "
                "yellow-green light at its tail", MAGENTA),
}
for g, (who, key) in GUEST.items():
    add(f"guest_{g}", f"Character design: {who}. Full body.", key)

DECOR = {
    "feather": ("a thin wooden flagpole with a single big white goose feather tied to its top like a flag", MAGENTA),
    "telescope": ("a small brass spyglass telescope on a wooden tripod, pointing up to the right", GREEN),
    "oak": ("a young oak sapling with a few broad oak leaves and one acorn, in the ground", MAGENTA),
    "lantern": ("an old iron lantern hanging from a short wooden post, glowing with warm orange fire", GREEN),
    "crystal": ("a tall pale blue-violet glass crystal cluster standing upright, glowing softly", GREEN),
    "kite": ("a diamond-shaped red and yellow kite with a ribbon tail, flying", GREEN),
    "apple": ("a small round apple tree with red apples", MAGENTA),
    "well": ("a small round stone well with a little wooden roof and a bucket", GREEN),
    "aurora": ("a glass jar holding swirling green and violet northern lights", MAGENTA),
    "hive": ("a round straw beehive on a little wooden stand with two bees", GREEN),
    "orrery": ("a small brass orrery: planets on curved arms around a golden sun, on a stand", GREEN),
    "nest": ("a bird's nest of twigs with three pale blue eggs", MAGENTA),
    "tent": ("a small striped canvas tent, cream and teal, with a pennant on top", MAGENTA),
    "signpost": ("a wooden signpost with three blank arrow-shaped boards pointing different ways", GREEN),
    "birdhouse": ("a small wooden birdhouse with a red roof on a tall thin pole", GREEN),
    "swing": ("a simple wooden A-frame with a rope swing and a plank seat", MAGENTA),
    "bell": ("a small bronze bell hanging under a little wooden gable frame", GREEN),
    "windvane": ("a weathervane: a black iron rooster on a tall thin rod with N E S W arms without letters", GREEN),
}
for d, (what, key) in DECOR.items():
    add(f"decor_{d}", f"Object: {what}. Side view.", key)

BUILD = {
    "mill": ("a small white windmill with a terracotta cap and four cream sails", GREEN),
    "forge": ("a tiny stone smithy with a red tiled roof, a chimney with a puff of smoke and a glowing orange doorway", GREEN),
    "spring": ("a small hot spring: a round pool of turquoise water in a ring of smooth grey stones, with soft white steam rising", MAGENTA),
    "garden": ("a tiny garden: a round blue pond with lily pads, surrounded by small pink and yellow flowers and green bushes", MAGENTA),
    "tower": ("a slender cream stone lookout tower with a pointed blue roof, two small windows and a red pennant on top", GREEN),
    "grove": ("a big old lush round tree with a thick trunk and a wide dense crown of green leaves", MAGENTA),
    "tree": ("a small round young tree with a thin brown trunk and a fluffy green crown", MAGENTA),
    "airship": ("a small cosy airship: a warm orange striped balloon with a little wooden gondola, flying to the right", GREEN),
    "campfire": ("a campfire: crossed logs with warm orange and yellow flames and a few sparks", GREEN),
}
for b, (what, key) in BUILD.items():
    add(f"build_{b}", f"Object: {what}. Side view, slightly from above.", key)

add("isle", "A floating sky island seen from the side and slightly from above: a wide flat oval of fresh green grass on top "
    "with a few tiny flowers, and under it a big inverted cone of warm brown and grey layered rock tapering to a point, with "
    "a few roots and small rocks hanging below. The grass top is completely empty: no trees, no houses, no people. "
    "Very wide, landscape composition, the island fills the width.", MAGENTA, size=1024, aspect="landscape")
add("isle_mini", "A tiny floating sky island icon: a small oval of green grass on top of an inverted cone of brown rock, "
    "seen from the side. Very simple.", MAGENTA, size=256)
# Tab bar icons: bold, simple, readable at 28dp.
TAB = "A small icon, bold and simple, few strong lines, readable at a very small size. "
add("tab_isle", TAB + "A tiny floating sky island: a round tuft of green grass with one small tree, on an inverted cone of brown rock with two little hanging roots.", MAGENTA, size=256)
add("tab_voyage", TAB + "An old brass ship's compass seen from above: a round brass case and a pale parchment face with an eight-pointed compass rose, the north needle red.", MAGENTA, size=256)
add("tab_log", TAB + "An open old leather-bound book with cream pages and a red ribbon bookmark, a white goose quill standing in it.", MAGENTA, size=256)
add("tab_spirits", TAB + "A small old brass lantern with a glass pane, inside it a glowing cute little round spirit wisp with two dot eyes, warm golden light.", MAGENTA, size=256)
add("icon", "An app icon in the style of an old hand-coloured engraving with fine black etched linework and cross-hatching: a small floating sky island with green grass and a white windmill, a cute pale-blue wispy sylph spirit "
    "flying beside it, on a pale hand-tinted sky-blue background with a few engraved clouds. "
    "Simple, bold, readable at small size, centred, no text, no border, square, fills the whole canvas.", None, size=1024)


def codex():
    """The Codex CLI; on Windows its npm shim is a .cmd, so go through node to keep the prompt's quoting intact."""
    if sys.platform == "win32":
        js = Path(shutil.which("codex.cmd") or "").parent / "node_modules" / "@openai" / "codex" / "bin" / "codex.js"
        if js.exists():
            return [shutil.which("node"), str(js)]
    return [shutil.which("codex") or "codex"]


def gen(name):
    a = A[name]
    RAW.mkdir(parents=True, exist_ok=True)
    msg = RAW / f"{name}.txt"
    prompt = (
        "Use your image generation tool to create exactly one image. Do not write or run any code. "
        + (f"Picture: {a['prompt']} " if a["key"] is None else f"{STYLE}{a['prompt']} {bg(a['key'])} ")
        + f"Composition: {a['aspect']}. "
        "When done, reply with only the absolute path of the generated PNG file and nothing else."
    )
    cmd = [*codex(), "exec", "--skip-git-repo-check", "--ephemeral", "-s", "read-only", "-o", str(msg)]
    if a["ref"]:
        cmd += ["-i", str(RAW / f"{a['ref']}.png")]
        prompt = "The attached picture is the reference character. " + prompt
    # --image takes several files, so the prompt has to come after "--".
    cmd += ["--", prompt]
    for attempt in range(3):
        subprocess.run(cmd, stdin=subprocess.DEVNULL, capture_output=True, text=True, encoding="utf-8", errors="replace", cwd=RAW)
        text = msg.read_text(encoding="utf-8", errors="replace") if msg.exists() else ""
        m = re.findall(r"[A-Za-z]:\S+?\.png", text)
        if m and Path(m[-1]).exists():
            shutil.copy(m[-1], RAW / f"{name}.png")
            print("ok  ", name, flush=True)
            return True
        print("retry", name, text[-200:].replace("\n", " "), flush=True)
    print("FAIL", name, flush=True)
    return False


def run_gen(names, force):
    todo = [n for n in (names or A) if force or not (RAW / f"{n}.png").exists()]
    first = [n for n in todo if not A[n]["ref"]]
    later = [n for n in todo if A[n]["ref"]]
    with ThreadPoolExecutor(6) as ex:
        list(ex.map(gen, first))
    with ThreadPoolExecutor(6) as ex:
        list(ex.map(gen, [n for n in later if (RAW / f"{A[n]['ref']}.png").exists()]))


def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def cut(name):
    import numpy as np
    from PIL import Image

    a = A[name]
    im = Image.open(RAW / f"{name}.png").convert("RGB")
    if a["key"] is None:
        im.resize((a["size"], a["size"]), Image.LANCZOS).save(OUT / f"art_{name}.webp", quality=92)
        return
    px = np.asarray(im).astype(np.float32) / 255
    # The key is whatever the corners really are; the generator rarely hits the exact colour.
    h, w, _ = px.shape
    corners = np.concatenate([px[:8, :8], px[:8, -8:], px[-8:, :8], px[-8:, -8:]]).reshape(-1, 3)
    key = np.median(corners, axis=0)
    green = a["key"] == GREEN
    r, g, b = px[..., 0], px[..., 1], px[..., 2]
    # How much more of the key's own channel(s) a pixel has than the others: high on the backdrop, zero on the subject.
    spill = g - np.maximum(r, b) if green else np.minimum(r, b) - g
    kspill = (key[1] - max(key[0], key[2])) if green else (min(key[0], key[2]) - key[1])
    alpha = 1 - np.clip((spill - kspill * .25) / (kspill * .5), 0, 1)
    # Despill: pull the key channel(s) back to the others where the backdrop bled into the edges.
    out = px.copy()
    if green:
        out[..., 1] = np.minimum(g, np.maximum(r, b))
    else:
        m = np.maximum(spill, 0)
        out[..., 0] = r - m
        out[..., 2] = b - m
    rgba = np.dstack([out, alpha])
    img = Image.fromarray((rgba * 255).round().astype(np.uint8), "RGBA")
    box = Image.fromarray(((alpha > .08) * 255).astype(np.uint8)).getbbox()
    if box:
        pad = 6
        box = (max(0, box[0] - pad), max(0, box[1] - pad), min(w, box[2] + pad), min(h, box[3] + pad))
        img = img.crop(box)
    s = a["size"] / max(img.size)
    if s < 1:
        img = img.resize((round(img.width * s), round(img.height * s)), Image.LANCZOS)
    img.save(OUT / f"art_{name}.webp", quality=90, method=6)


def run_cut(names):
    OUT.mkdir(parents=True, exist_ok=True)
    for n in names or A:
        if (RAW / f"{n}.png").exists():
            cut(n)
        else:
            print("missing", n)
    meta = {}
    from PIL import Image
    for n in A:
        f = OUT / f"art_{n}.webp"
        if f.exists():
            with Image.open(f) as im:
                meta[n] = im.size
    (RAW.parent / "sizes.json").write_text(json.dumps(meta, indent=1))


if __name__ == "__main__":
    cmd, *rest = sys.argv[1:] or ["gen"]
    force = "-f" in rest
    rest = [r for r in rest if r != "-f"]
    if cmd == "gen":
        run_gen(rest, force)
    elif cmd == "cut":
        run_cut(rest)
    elif cmd == "list":
        print("\n".join(A))
