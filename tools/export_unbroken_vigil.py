#!/usr/bin/env python3
"""Export the approved Vigil art at the Severed Onslaught's native registration, then rebuild reserve overlays."""
from pathlib import Path
from PIL import Image, ImageOps, ImageDraw, ImageFont
from make_lattice_glow import mask, drained

ROOT = Path(__file__).resolve().parents[1]
DIR = ROOT / 'graphics/ships/convergence/onslaught_base'
source = Image.open(ROOT / 'assets/concepts/unbroken-vigil/approved-emerald-ivory.png').convert('RGBA')
reference = Image.open(DIR / 'hybrid.png').convert('RGBA')
bounds = reference.getbbox()
# Uniform scaling preserves proportions; use the existing Severed art's occupied bounds and canvas.
art = ImageOps.contain(source.crop(source.getbbox()), (bounds[2]-bounds[0], bounds[3]-bounds[1]), Image.Resampling.LANCZOS)
native = Image.new('RGBA', reference.size)
native.alpha_composite(art, (bounds[0]+(bounds[2]-bounds[0]-art.width)//2, bounds[1]+(bounds[3]-bounds[1]-art.height)//2))
sprite = DIR / 'unbroken_vigil.png'
native.save(sprite, optimize=True)
# _dead is the existing lattice-reserve-drained overlay, not an unrelated wreck sprite.
mask(str(sprite), True, dense=True).save(DIR / 'unbroken_vigil_glow.png', optimize=True)
drained(str(sprite)).save(DIR / 'unbroken_vigil_dead.png', optimize=True)
preview = Image.new('RGB', (624,450), (15,16,22))
for image,x in [(reference,12),(native,324)]: preview.paste(image,(x,12),image)
draw = ImageDraw.Draw(preview)
font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',18)
for label,x in [('Onslaught (Severed)',156),('Unbroken Vigil',468)]:draw.text((x,418),label,font=font,fill=(220,220,225),anchor='mt')
for output in [ROOT/'wiki/images/vigil.png',ROOT/'forum assets/unbroken_vigil.png']:preview.save(output,optimize=True)
print('Exported Vigil sprite, reserve overlays and comparison previews.')
