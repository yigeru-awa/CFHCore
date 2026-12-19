"""Check CFHCore static sprites and render paired previews without editing inputs."""
import argparse
from pathlib import Path
from statistics import median

from PIL import Image


def inspect(path, kind):
	with Image.open(path) as source:
		if source.size != (16, 16) or source.is_animated:
			raise ValueError(f"{path} requires a static 16x16 PNG")
		im = source.convert("RGBA")
	box = im.getbbox()
	if not box or set(im.getchannel("A").getdata()) - {0, 255}:
		raise ValueError(f"{path} has empty or partial coverage")
	if kind == "item" and (min(box[:2]) < 1 or max(box[2:]) > 15):
		raise ValueError(f"{path} touches an edge")
	pixels = {(x, y): im.getpixel((x, y)) for y in range(16) for x in range(16) if im.getpixel((x, y))[3]}
	if kind == "block" and len(pixels) != 256:
		raise ValueError(f"{path} has holes")
	neighbors = [(x, y) for x in (-1, 0, 1) for y in (-1, 0, 1) if x or y]
	singles = sum(all(pixels.get((x + u, y + v)) != c for u, v in neighbors) for (x, y), c in pixels.items())
	stats = len(set(pixels.values())), len(pixels), singles
	print(path.stem, *stats)
	return im, stats


def main():
	parser = argparse.ArgumentParser()
	parser.add_argument("kind", choices=["item", "block"])
	parser.add_argument("source", type=Path)
	parser.add_argument("output", type=Path)
	args = parser.parse_args()
	files = sorted(args.source.glob("*.png")) if args.source.is_dir() else [args.source]
	if not files or args.output.resolve() in {path.resolve() for path in files}:
		parser.error("Choose PNG inputs and a separate output file")
	print("sprite colors occupied isolated")
	results = [inspect(path, args.kind) for path in files]
	print("median", *(median(col) for col in zip(*(stats for _, stats in results))))
	block = args.kind == "block"
	cols = min(3 if block else 6, len(files))
	size = 144 if block else 80
	sheet = Image.new("RGB", (cols * size * 2, ((len(files) + cols - 1) // cols) * size))
	for i, (im, _) in enumerate(results):
		for side, bg in enumerate(("#252531", "#c6c6c6")):
			cell = Image.new("RGB", (size, size), bg)
			if block:
				tile = im.resize((48, 48), Image.Resampling.NEAREST)
				for x in range(3):
					for y in range(3):
						cell.paste(tile, (48*x, 48*y))
			else:
				icon = im.resize((64, 64), Image.Resampling.NEAREST)
				cell.paste(icon, (8, 0), icon)
				cell.paste(im, (32, 64), im)
			sheet.paste(cell, ((i % cols * 2 + side) * size, i // cols * size))
	args.output.parent.mkdir(parents=True, exist_ok=True)
	sheet.save(args.output)


if __name__ == "__main__":
	main()
