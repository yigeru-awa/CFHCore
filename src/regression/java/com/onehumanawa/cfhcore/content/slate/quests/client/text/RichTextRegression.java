package com.onehumanawa.cfhcore.content.slate.quests.client.text;

import java.util.List;

import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** Exercises the quest book's actual layout with deterministic glyph advances and no Minecraft client. */
public final class RichTextRegression {
	private static final StringSplitter METRICS = new StringSplitter((c, style) ->
		(c == ' ' ? 3 : c > 127 ? 9 : 5) + (style.isBold() ? 1 : 0));

	private RichTextRegression() {}

	public static void verify() {
		verifyLongSpans();
		String han = Character.toString(0x94C1).repeat(7);
		RichText body = RichText.of(List.of("[" + han + "](quest:iron)"));
		RichText.Layout narrow = body.new Layout(27, METRICS);
		require(narrow.height() == 30 && body.new Layout(63, METRICS).height() == 10, "CJK reflow");
		for (int y : new int[]{1, 11, 21}) {
			RichText.Run run = narrow.at(1, y);
			require(run != null && "iron".equals(run.quest()) && run.x + run.w <= 27, "wrapped quest link");
		}
		require(narrow.at(15, 21) == null, "short final link hit box");
		RichText.Run link = layout("[**abcdefgh**](https://example.org)", 25).at(2, 11);
		require(link != null && link.w == 24 && "https://example.org".equals(link.url()), "styled URL continuation");
		require(layout("**abcdefgh**", 25).height() == 20 && layout("abcdefgh", 40).height() == 10,
			"unbroken identifiers");
		require(layout("**abcde**", 25).height() == 20, "bold glyph advances");
		require(layout("one two three", 33).height() == 20 && layout("one\n\ntwo", 64).height() == 28, "paragraphs");
		require(layout("#### abcde", 25).height() == 24, "styled heading");
		require(layout("1. [abcde](quest:q)", 28).at(14, 11) != null, "hanging list indent");
		require(layout("> " + han, 36).height() == 30, "quote wrap");
		require(layout("```txt\n**abc**\n```", 25).height() == 20, "literal fenced code");
		Component title = QuestText.text("**A** *B* _C_ ~~D~~ __E__ `*F*`");
		require(title.getString().equals("A B C D E *F*"), "inline Markdown");
		var spans = title.getSiblings();
		require(spans.getFirst().getStyle().isBold() && spans.get(2).getStyle().isItalic()
			&& spans.get(4).getStyle().isItalic() && spans.get(6).getStyle().isStrikethrough()
			&& spans.get(8).getStyle().isUnderlined(), "styled title");
		require(QuestText.text("create:iron_sheet \\*raw\\* **open").getString().equals("create:iron_sheet *raw* **open"),
			"identifier, escape and incomplete delimiter");
		System.out.println("PASS: quest Markdown, styled wrapping, responsive hit boxes");
	}

	private static void verifyLongSpans() {
		var narrow = new StringSplitter((c, style) -> c == 'x' ? 0 : c == 0x1D400 ? 3.25F : .5F);
		String pair = Character.toString(0x1D400);
		String text = ("x".repeat(63) + pair + "a".repeat(30)).repeat(18);
		for (int from : new int[] {0, 1, 62, 63, 65, 96, 200, text.length()}) {
			for (int room : new int[] {0, 1, 3, 4, 8, 64, 256, 1024}) {
				int expected = from + narrow.plainIndexAtWidth(text.substring(from), room, Style.EMPTY);
				require(RichText.Layout.fittingEnd(narrow, text, from, room, Style.EMPTY) == expected,
					"long text fitting, surrogate pairs and zero-width glyphs");
			}
		}
		require(layout("abc\r\ndef", 30).height() == 24, "CRLF must leave one four-pixel paragraph gap");
	}

	private static RichText.Layout layout(String source, int width) {
		return RichText.of(List.of(source)).new Layout(width, METRICS);
	}

	private static void require(boolean condition, String name) {
		if (!condition) {
			throw new AssertionError(name);
		}
	}
}
