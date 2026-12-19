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


def stacked_preview(tile):
	"""Approximate a two-digit stack count. Actual font and UI scale can differ."""
	overlay = tile.copy()
	digits = (
		".###...#..#",
		"#.....#...#",
		"#.....#...#",
		"####..#####",
		"#...#.....#",
		"#...#.....#",
		".###......#",
	)
	for offset, shade in ((1, (46, 46, 46)), (0, (255, 255, 255))):
		for y, row in enumerate(digits):
			for x, dot in enumerate(row):
				if dot == "#":
					overlay.putpixel((4 + x + offset, 8 + y + offset), shade)
	return overlay


def edge_views(im):
	"""Preserve the actual colors of exterior and hole boundaries for visual comparison."""
	alpha = im.getchannel("A")
	edge = Image.new("L", im.size)
	# Static item sprites have a transparent outer margin, so all four neighbors exist.
	for y in range(1, im.height - 1):
		for x in range(1, im.width - 1):
			if not alpha.getpixel((x, y)):
				continue
			neighbors = ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))
			if any(alpha.getpixel(point) == 0 for point in neighbors):
				edge.putpixel((x, y), 255)
	for background in ("#252531", "#c6c6c6"):
		for mask in (alpha, edge):
			tile = Image.new("RGB", im.size, background)
			tile.paste(im, mask=mask)
			yield tile


def study_views(im):
	mask = im.getchannel("A")
	silhouette = Image.new("RGB", im.size, "#252531")
	silhouette.paste("#e6e6e6", mask=mask)
	color = Image.new("RGB", im.size, "#252531")
	color.paste(im, mask=mask)
	gray = Image.new("RGB", im.size, "#252531")
	gray.paste(im.convert("L"), mask=mask)
	return silhouette, gray, color, stacked_preview(color)


def study_sheet(results, views=study_views):
	"""Keep source order so related items can be compared without labels at 1x and 4x."""
	cols = min(3, len(results))
	rows = (len(results) + cols - 1) // cols
	sheet = Image.new("RGB", (cols * 288, rows * 88), "#252531")
	for i, (im, _) in enumerate(results):
		for j, tile in enumerate(views(im)):
			x = i % cols * 288 + j * 72
			y = i // cols * 88
			sheet.paste(tile, (x + 28, y + 2))
			sheet.paste(tile.resize((64, 64), Image.Resampling.NEAREST), (x + 4, y + 21))
	return sheet


def main():
	parser = argparse.ArgumentParser()
	parser.add_argument("kind", choices=["item", "block"])
	parser.add_argument("source", type=Path)
	parser.add_argument("output", type=Path)
	mode = parser.add_mutually_exclusive_group()
	mode.add_argument("--study", action="store_true", help="Show shape, values, color and stack count at 1x and 4x")
	mode.add_argument("--edges", action="store_true", help="Compare full items and exposed edges on dark and light slots")
	args = parser.parse_args()
	if (args.study or args.edges) and args.kind != "item":
		parser.error("--study and --edges require item mode")
	files = sorted(args.source.glob("*.png")) if args.source.is_dir() else [args.source]
	if not files or args.output.resolve() in {path.resolve() for path in files}:
		parser.error("Choose PNG inputs and a separate output file")
	print("sprite colors occupied isolated")
	results = [inspect(path, args.kind) for path in files]
	print("median", *(median(col) for col in zip(*(stats for _, stats in results))))
	args.output.parent.mkdir(parents=True, exist_ok=True)
	if args.study or args.edges:
		study_sheet(results, edge_views if args.edges else study_views).save(args.output)
		return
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
	sheet.save(args.output)


if __name__ == "__main__":
	main()
