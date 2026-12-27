"""Crops the HUD out of every smoke test screenshot into one sheet: hud_sheet.py <screenshot folder> <out.png>"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw
folder, out = Path(sys.argv[1]), sys.argv[2]
files = sorted(folder.glob("smoke_*.png"))
tiles = []
for f in files:
    im = Image.open(f).convert("RGB")
    w, h = im.size
    crop = im.crop((w // 2 - 420, h - 200, w // 2 + 300, h))
    ImageDraw.Draw(crop).text((6, 4), f.stem, fill=(255, 255, 0))
    tiles.append(crop)
cols = 2
rows = (len(tiles) + 1) // cols
sheet = Image.new("RGB", (720 * cols, 200 * rows))
for i, t in enumerate(tiles):
    sheet.paste(t, (720 * (i % cols), 200 * (i // cols)))
sheet.save(out)
print(sheet.size)