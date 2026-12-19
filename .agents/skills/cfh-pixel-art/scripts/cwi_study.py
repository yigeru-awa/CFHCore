"""Compare selected references from the supplied CWI.zip in local study sheets."""
import argparse
from io import BytesIO
from pathlib import Path
from zipfile import BadZipFile, ZipFile

from PIL import Image, ImageDraw, ImageFont


ROOT = "overrides/kubejs/assets/kubejs/textures/"
STAGES = (
	"steel_bearing", "planetary_gearbox", "engine_cylinder", "integrated_electron_tube",
	"steam_apparatus", "industrial_pump", "steel_ring", "industrial_iron_blade",
)
METALS = ("industrial_iron", "rusted_iron", "stainless_steel", "silver", "cobalt", "titanium")
FORMS = ("ingot", "sheet", "rod", "spring", "wire", "nugget")


def read_png(archive, name, size=(16, 16)):
	entry = archive.getinfo(f"{ROOT}{name}.png")
	if entry.file_size > 1024 * 1024:
		raise ValueError(f"Unexpected reference size for {name}")
	with Image.open(BytesIO(archive.read(entry)), formats=["PNG"]) as image:
		if image.size != size or image.is_animated:
			raise ValueError(f"Expected a single {size[0]}x{size[1]} image for {name}")
		return image.convert("RGBA")


def changed_pixels(before, after):
	"""Separate changes in coverage from changes on pixels visible in both stages."""
	diff = Image.new("RGB", before.size, "#252731")
	for y in range(16):
		for x in range(16):
			a, b = before.getpixel((x, y)), after.getpixel((x, y))
			if a == b or not (a[3] or b[3]):
				continue
			if not a[3]:
				color = (84, 225, 192)
			elif not b[3]:
				color = (255, 130, 121)
			else:
				color = (255, 202, 112)
			diff.putpixel((x, y), color)
	return diff.convert("RGBA")


def sheet(path, title, columns, rows, note):
	"""Show each native tile above a nearest-neighbor enlargement."""
	width = 184 + len(columns) * 122
	height = 86 + len(rows) * 114 + 32
	canvas = Image.new("RGB", (width, height), "#1d2028")
	draw = ImageDraw.Draw(canvas)
	label = ImageFont.load_default(size=14)
	draw.text((16, 12), title, "#ffe1ae", font=ImageFont.load_default(size=20))
	draw.text((16, 40), note, "#cad1dd", font=label)
	for index, column in enumerate(columns):
		draw.text((232 + index * 122, 72), column, "#ccd3df", font=label, anchor="mm")
	for row, (name, tiles) in enumerate(rows):
		y = 86 + row * 114
		draw.rectangle((8, y, width - 9, y + 111), "#30343e" if row % 2 else "#363b47")
		draw.text((18, y + 56), name.replace("_", " ").capitalize(), "#f4f6f8", font=label, anchor="lm")
		for index, tile in enumerate(tiles):
			x = 232 + index * 122
			canvas.paste(tile, (x - 8, y + 4), tile)
			large = tile.resize((80, 80), Image.Resampling.NEAREST)
			canvas.paste(large, (x - 40, y + 26), large)
	draw.text((16, height - 24), "CWI.zip   /   1x and 5x   /   Local reference", "#a3afc1", font=label)
	canvas.save(path)


def study(archive, folder):
	def tile(name):
		return read_png(archive, name)

	stages = []
	for name in STAGES:
		before = tile(f"item/incomplete_items/incomplete_{name}")
		after = tile(f"item/machine_parts/{name}")
		stages.append((name, [before, after, changed_pixels(before, after)]))
	sheet(folder / "stages.png", "Assembly stages", ["Incomplete", "Complete", "Changes"], stages,
		"Mint = added     Coral = removed     Gold = changed in place")

	metals = [(metal, [tile(f"item/materials/{metal}_{form}") for form in FORMS]) for metal in METALS]
	sheet(folder / "metals.png", "Metal forms", [form.capitalize() for form in FORMS], metals,
		"Read across for shape and down for material. Compare thickness, openings and reflections.")

	forms = ("ingot", "sheet", "rod", "nugget")
	molds = [(body, [tile(f"item/molds/{body}_{form}_mold") for form in forms])
		for body in ("clay", "terracotta", "fireproof_brick")]
	sheet(folder / "recesses.png", "Raised and recessed shapes", [form.capitalize() for form in forms],
		[("silver", [tile(f"item/materials/silver_{form}") for form in forms]), *molds],
		"Follow the upper shadow and the lit lip of each cavity.")

	parts = ("steel_bearing", "engine_cylinder", "precise_optical_lens", "integrated_electron_tube")
	frames = ("steel", "brass", "copper", "aluminum")
	braces = [read_png(archive, f"block/model/building_blocks/frames/{metal}_frame", (32, 32)).crop((0, 0, 16, 16))
		for metal in frames]
	observer = [tile(f"block/observer/observer_{face}{state}") for face in ("side", "back") for state in ("", "_on")]
	strip = read_png(archive, "block/furnace_front_on", (16, 96))
	fire = [strip.crop((0, y, 16, y + 16)) for y in range(0, 96, 16)]
	stones = ("andesite", "basalt", "claystone", "granite", "quartzite")
	rows = [
		("machine_parts", [tile(f"item/machine_parts/{part}") for part in parts]),
		("frame_braces", braces),
		("observer_off_/_on", observer),
		("furnace_frames", fire),
		("gravel", [tile(f"block/stones/{stone}_gravel") for stone in stones]),
	]
	sheet(folder / "surfaces.png", "Light and surface detail", list("123456"), rows,
		"Compare the size of the reflection, the fixed casing across frames and the shared layout of the gravel.")


def main():
	parser = argparse.ArgumentParser(description=__doc__)
	parser.add_argument("archive", type=Path)
	args = parser.parse_args()
	folder = Path(".temp/cwi-study")
	try:
		with ZipFile(args.archive) as archive:
			folder.mkdir(parents=True, exist_ok=True)
			study(archive, folder)
	except (BadZipFile, KeyError, OSError, ValueError) as error:
		parser.error(str(error))
	print(f"Saved study sheets to {folder}")


if __name__ == "__main__":
	main()
