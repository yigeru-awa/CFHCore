package com.onehumanawa.cfhcore.content.gui.client.artwork;

/** Texture coordinates used by vanilla and the optional recipe viewers. */
public final class RecipeArtworkRegression {
	private RecipeArtworkRegression() {}

	public static void verify() {
		String pot = "textures/gui/jei/cooking_pot.png";
		require(CreateRecipeArtwork.part(0, 21, 18, 14) == CreateRecipeArtwork.Part.DOWN
			&& CreateRecipeArtwork.part(0, 56, 52, 11) == CreateRecipeArtwork.Part.SHADOW
			&& CreateRecipeArtwork.part(20, 156, 18, 18) == CreateRecipeArtwork.Part.CHANCE
			&& CreateRecipeArtwork.part(0, 75, 144, 66) == null && CreateRecipeArtwork.part(0, 21, 17, 14) == null,
			"Create recipe replacements must leave unrelated or clipped artwork untouched");
		require(EmiRecipeArtwork.buttonIcon(12, 48, 72) == RecipeGlyph.HEART
			&& EmiRecipeArtwork.buttonIcon(12, 24, 24) == RecipeGlyph.ADD
			&& EmiRecipeArtwork.buttonIcon(16, 240, 32) == RecipeGlyph.NEXT
			&& EmiRecipeArtwork.buttonIcon(12, 48, 24) == null && EmiRecipeArtwork.buttonIcon(16, 24, 0) == null,
			"EMI viewer controls must match both dimensions and state rows");
		String board = "textures/gui/jei/cutting_board.png";
		require(crop(pot, 0, 0, 116, 56) == CookingRecipeArtwork.Slice.POT && crop(pot, 0, 0, 22, 72) == null
			&& crop(board, 4, 7, 107, 44) == CookingRecipeArtwork.Slice.BOARD_COMPACT
			&& crop(board, 0, 0, 117, 57) == CookingRecipeArtwork.Slice.BOARD
			&& crop(board, 18, 58, 18, 18) == CookingRecipeArtwork.Slice.CHANCE
			&& crop("textures/gui/cooking_pot.png", 176, 15, 1, 17) == CookingRecipeArtwork.Slice.FLOW
			&& crop("textures/gui/other.png", 0, 0, 116, 56) == null, "recipe crops must match both the viewer and the atlas");
		String grindstone = "textures/gui/container/grindstone.png";
		String brewing = "textures/gui/container/brewing_stand.png";
		require(vanillaCrop(grindstone, 30, 15, 116, 56) != 0 && vanillaCrop(grindstone, 0, 0, 176, 166) == 0
			&& vanillaCrop(brewing, 16, 14, 103, 61) != 0 && vanillaCrop(brewing, 176, 0, 9, 1) != 0
			&& vanillaCrop(brewing, 185, 28, 12, 1) != 0 && vanillaCrop(brewing, 185, 28, 12, 2) == 0
			&& VanillaRecipeArtwork.vanillaPart(brewing, 103, 61, 16, 14, 16 / 256F, 14 / 256F, 1F, 1F) == 0,
			"vanilla recipe backgrounds and clipped progress must match without replacing a whole container or a scaled draw");
	}

	private static int vanillaCrop(String path, int u, int v, int w, int h) {
		return VanillaRecipeArtwork.vanillaPart(path, w, h, u, v, u / 256F, v / 256F, (u + w) / 256F, (v + h) / 256F);
	}

	private static CookingRecipeArtwork.Slice crop(String path, int u, int v, int w, int h) {
		return CookingRecipeArtwork.slice(path, w, h, u / 256F, v / 256F, (u + w) / 256F, (v + h) / 256F);
	}

	private static void require(boolean satisfied, String message) {
		if (!satisfied) {
			throw new AssertionError(message);
		}
	}
}
