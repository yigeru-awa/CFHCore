package com.onehumanawa.cfhcore.content.slate.quests.client.text;

import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.quests.client.QuestsState;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.ItemSpecs;
import com.onehumanawa.cfhcore.content.slate.quests.logic.BookIndex;
import java.io.DataInputStream;
import java.io.InputStream;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class RichText {
   private static final int PARA = 0;
   private static final int HEADING = 1;
   private static final int SUBHEADING = 2;
   private static final int BULLET = 3;
   private static final int RULE = 4;
   private static final int IMAGE = 5;
   private static final int GAP = 6;
	// CFH: Additional Markdown blocks use the same runs and hit boxes as Slate paragraphs.
	private static final int QUOTE = 7;
	private static final int ORDERED = 8;
	private static final int CODE = 9;
	private static final Pattern NUMBERED = Pattern.compile("([0-9]{1,9}[.)])\\s+");
	private static final Pattern HEADING_MARK = Pattern.compile("(#{1,6})\\s+");
	// CFH: Reuse the Unicode newline pattern across every row of a description and its live preview.
	private static final Pattern NEWLINE = Pattern.compile("\\R");
   private static final int LINE = 10;
   private static final int ICON = 10;
   private static final int BULLET_INDENT = 9;
   private final List<RichText.Block> blocks = new ArrayList<>();
   private final Map<Integer, RichText.Layout> layouts = new HashMap<>();
   private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();

   private RichText() {
   }

	// CFH: Titles, task labels and subtitles share the body parser, without resolving
	// item/quest references that could recurse back into the title being rendered.
	static boolean hasMarkup(String text) {
		return text.indexOf('*') >= 0 || text.indexOf('`') >= 0 || text.contains("~~")
			|| text.contains("](") || text.indexOf('\\') >= 0
			|| text.indexOf('_') != text.lastIndexOf('_');
	}

	static MutableComponent inline(String text) {
		List<Atom> atoms = new ArrayList<>();
		Reader reader = new Reader(atoms, Style.EMPTY);
		reader.label = true;
		reader.read(text);
		reader.word();
		MutableComponent result = Component.empty();
		for (Atom atom : atoms) {
			Style style = atom.style;
			if (atom.code) {
				style = style.withColor(ChatFormatting.GOLD);
			} else if (atom.url != null || atom.quest != null) {
				style = style.withUnderlined(true);
			}
			result.append(Component.literal(atom.text).withStyle(style));
		}
		return result;
	}

   public boolean isEmpty() {
      return this.blocks.isEmpty();
   }

   public static RichText of(@Nullable List<String> lines) {
      RichText text = new RichText();
      if (lines == null) {
         return text;
      } else {
			// CFH: A fence may span several editor rows or one multiline translation.
			String fence = null;
			for (String raw : lines) {
				if (raw == null) {
					continue;
				}
				for (String line : NEWLINE.split(fence == null ? translate(raw) : raw, -1)) {
					String trimmed = line.strip();
					if (fence != null) {
						if (trimmed.startsWith(fence) && trimmed.chars().allMatch(c -> c == trimmed.charAt(0))) {
							fence = null;
						} else {
							Block code = new Block();
							code.type = CODE;
							Atom literal = new Atom();
							literal.code = true;
							literal.text = line.replace("\t", "    ");
							code.atoms.add(literal);
							text.blocks.add(code);
						}
					} else if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
						int size = 3;
						while (size < trimmed.length() && trimmed.charAt(size) == trimmed.charAt(0)) {
							size++;
						}
						fence = trimmed.substring(0, size);
					} else {
						text.blocks.add(block(line));
					}
				}
			}

         while (!text.blocks.isEmpty() && text.blocks.get(0).type == 6) {
            text.blocks.remove(0);
         }

         while (!text.blocks.isEmpty() && text.blocks.get(text.blocks.size() - 1).type == 6) {
            text.blocks.remove(text.blocks.size() - 1);
         }

         return text;
      }
   }

   private static String translate(String line) {
      String s = line.trim();
      if (s.length() > 2 && s.charAt(0) == '{' && s.charAt(s.length() - 1) == '}' && s.indexOf(32) < 0 && s.indexOf(58) < 0 && s.indexOf(125) == s.length() - 1
         )
       {
         String key = s.substring(1, s.length() - 1);
         if (I18n.exists(key)) {
            return I18n.get(key, new Object[0]);
         }
      }

      return line;
   }

   private static RichText.Block block(String raw) {
      RichText.Block b = new RichText.Block();
      String s = raw.strip();
      if (s.isEmpty()) {
         b.type = 6;
         return b;
      } else if (s.length() < 3 || !s.chars().allMatch(c -> c == 45) && !s.chars().allMatch(c -> c == 95) && !s.chars().allMatch(c -> c == 42)) {
         if (s.startsWith("![")) {
            int close = s.indexOf("](");
            int end = close < 0 ? -1 : s.indexOf(41, close + 2);
            ResourceLocation id = end < 0 ? null : ResourceLocation.tryParse(s.substring(close + 2, end).trim());
            if (id != null) {
               b.type = 5;
               b.image = id;
               int[] size = imageSize(id);
               b.imageW = size[0];
               b.imageH = size[1];
               int brace = s.indexOf(123, end);
               if (brace >= 0 && s.endsWith("}")) {
                  int w = 0;
                  int h = 0;

                  for (String part : s.substring(brace + 1, s.length() - 1).split("[ ,]+")) {
                     try {
                        if (part.startsWith("w=")) {
                           w = Integer.parseInt(part.substring(2));
                        } else if (part.startsWith("h=")) {
                           h = Integer.parseInt(part.substring(2));
                        }
                     } catch (NumberFormatException var15) {
                     }
                  }

                  if (w > 0) {
                     b.imageH = h > 0 ? h : Math.max(1, Math.round((float)w * ((float)b.imageH / (float)Math.max(1, b.imageW))));
                     b.imageW = w;
                  } else if (h > 0) {
                     b.imageW = Math.max(1, Math.round((float)h * ((float)b.imageW / (float)Math.max(1, b.imageH))));
                     b.imageH = h;
                  }
               }

               return b;
            }
         }

         String rest = s;
			// CFH: Keep list markers outside the wrapping text column.
			var heading = HEADING_MARK.matcher(s);
			var number = NUMBERED.matcher(s);
			if (heading.lookingAt()) {
				b.type = heading.group(1).length() == 1 ? HEADING : SUBHEADING;
				rest = s.substring(heading.end());
			} else if (number.lookingAt()) {
				b.type = ORDERED;
				b.marker = number.group(1);
				rest = s.substring(number.end());
			} else if (s.startsWith(">")) {
				b.type = QUOTE;
				rest = s.substring(1);
			} else if (s.startsWith("- ") || s.startsWith("* ") || s.startsWith("+ ") || s.startsWith("\u2022 ")) {
            b.type = 3;
            rest = s.substring(2);
         }

			// CFH: The pack uses the body font for headings, so emphasize them explicitly.
			Style base = b.type == HEADING || b.type == SUBHEADING
				? Theme.current().headingStyle().withBold(true) : Style.EMPTY;
			RichText.Reader r = new RichText.Reader(b.atoms, base);
         r.read(rest.strip());
         r.word();
         return b;
      } else {
         b.type = 4;
         return b;
      }
   }

   private static int[] imageSize(ResourceLocation id) {
      return SIZES.computeIfAbsent(id, k -> {
         try {
            int[] var5;
            try (
               InputStream in = Minecraft.getInstance().getResourceManager().open(k);
               DataInputStream data = new DataInputStream(in);
            ) {
               data.skipBytes(16);
               int w = data.readInt();
               int h = data.readInt();
               if (w <= 0 || h <= 0 || w >= 8192 || h >= 8192) {
                  return new int[]{16, 16};
               }

               var5 = new int[]{w, h};
            }

            return var5;
         } catch (Exception var10) {
            return new int[]{16, 16};
         }
      });
   }

   public RichText.Layout layout(int width) {
		// CFH: Use the active font's styled advances for wrapping and hit testing.
		return this.layouts.computeIfAbsent(Math.max(1, width), w -> new Layout(w, SlateDraw.font().getSplitter()));
   }

   private static final class Atom {
      String text = "";
      Style style = Style.EMPTY;
      boolean space;
      boolean code;
      @Nullable
      String url;
      @Nullable
      String quest;
      @Nullable
      String item;
      @Nullable
      ItemStack icon;

      boolean sameRun(RichText.Atom o) {
         return this.icon == null
            && o.icon == null
            && this.code == o.code
            && this.style.equals(o.style)
            && Objects.equals(this.url, o.url)
            && Objects.equals(this.quest, o.quest)
            && Objects.equals(this.item, o.item);
      }
   }

   private static final class Block {
      int type = 0;
		String marker = "";
      final List<RichText.Atom> atoms = new ArrayList<>();
      @Nullable
      ResourceLocation image;
      int imageW;
      int imageH;
   }

   public interface Host {
      void quest(String var1);

      void url(String var1);
   }

   public final class Layout {
      private final int width;
      private final List<RichText.Run> runs = new ArrayList<>();
      private int height;
      @Nullable
      private RichText.Run hovered;

		// CFH: Keep the metrics injectable for headless layout checks.
		Layout(int width, StringSplitter metrics) {
            this.width = width;
            int y = 0;
            block5: for (int bi = 0; bi < RichText.this.blocks.size(); ++bi) {
                Block b = RichText.this.blocks.get(bi);
                switch (b.type) {
                    case 6: {
                        y += 4;
                        continue block5;
                    }
                    case 4: {
                        Run r = new Run();
                        r.rule = true;
                        r.x = 0;
                        r.y = y + 3;
                        r.w = width;
                        r.h = 1;
                        this.runs.add(r);
                        y += 9;
                        continue block5;
                    }
                    case 5: {
                        Run r = new Run();
                        r.image = b.image;
                        float s = Math.min(1.0f, (float)width / (float)Math.max(1, b.imageW));
                        r.w = Math.max(1, Math.round((float)b.imageW * s));
                        r.h = Math.max(1, Math.round((float)b.imageH * s));
                        r.x = (width - r.w) / 2;
                        r.y = y + 1;
                        this.runs.add(r);
                        y += r.h + 5;
                        continue block5;
                    }
                    default: {
                        int indent;
                        if (b.type == 1 && y > 0) {
                            y += 3;
                        }
                        int lineH = b.type == 1 ? 13 : (b.type == 2 ? 12 : 10);
						// CFH: Continuation lines retain the marker or quote indentation.
						indent = switch (b.type) {
							case BULLET, QUOTE -> BULLET_INDENT;
							case ORDERED -> (int)Math.ceil(metrics.stringWidth(b.marker + " "));
							default -> 0;
						};
						if (b.type == ORDERED && indent + ICON > width) {
							// A long ordinal may consume the whole column in a narrow preview.
							Block marker = new Block();
							Atom label = new Atom();
							label.text = b.marker;
							marker.atoms.add(label);
							y = this.wrap(metrics, marker, 0, y, LINE);
							indent = 0;
						} else if (b.type == ORDERED) {
							Run number = new Run();
							number.text = Component.literal(b.marker).getVisualOrderText();
							number.w = indent;
							number.y = y;
							number.h = LINE;
							this.runs.add(number);
						}
                        if (b.type == 3) {
                            Run dot = new Run();
                            dot.bullet = true;
                            dot.x = 2;
                            dot.y = y + 3;
                            dot.w = 3;
                            dot.h = 3;
                            this.runs.add(dot);
                        }
						int top = y;
						y = this.wrap(metrics, b, indent, y, lineH);
						if (b.type == QUOTE) {
							Run bar = new Run();
							bar.bullet = true;
							bar.x = 2;
							bar.y = top;
							bar.w = 2;
							bar.h = y - top;
							this.runs.add(bar);
						}
						y += b.type == HEADING ? 3 : b.type == CODE ? 1 : 4;
                    }
                }
            }
			this.height = Math.max(0, y - (blocks.isEmpty() ? 0 : switch (blocks.getLast().type) {
				case CODE -> 1;
				case HEADING -> 3;
				default -> 4;
			}));
        }

		// CFH: Wrap a styled span at Unicode line boundaries, falling back to a complete
		// grapheme for long identifiers. Each visual line gets its own clickable run.
		private int wrap(StringSplitter metrics, Block block, int indent, int top, int lineH) {
			int x = indent;
			int y = top;
			for (int i = 0; i < block.atoms.size(); i++) {
				Atom atom = block.atoms.get(i);
				int space = atom.space && x > indent ? width(metrics, " ", atom.style) : 0;
				if (atom.icon != null) {
					if (x > indent && x + space + ICON > this.width) {
						x = indent;
						y += lineH;
						space = 0;
					}
					Run icon = this.start(atom, x + space, y + lineH - LINE);
					icon.icon = atom.icon;
					icon.w = ICON;
					x = icon.x + ICON;
					continue;
				}

				// CFH: A single styled word or fenced code line already owns its complete string.
				String text = atom.text;
				if (i + 1 < block.atoms.size() && atom.sameRun(block.atoms.get(i + 1))) {
					StringBuilder span = new StringBuilder(text);
					do {
						Atom next = block.atoms.get(++i);
						if (next.space) {
							span.append(' ');
						}
						span.append(next.text);
					} while (i + 1 < block.atoms.size() && atom.sameRun(block.atoms.get(i + 1)));
					text = span.toString();
				}
				BreakIterator breaks = null;
				BreakIterator clusters = null;
				int nextBreak = 0;
				for (int from = 0; from < text.length();) {
					int room = Math.max(0, this.width - x - space);
					int end = fittingEnd(metrics, text, from, room, atom.style);
					if (end < text.length() && (atom.code || text.charAt(end) != ' ')) {
						if (breaks == null) {
							breaks = BreakIterator.getLineInstance(Locale.ROOT);
							breaks.setText(text);
						}
						// CFH: Consume each soft break once. Looking backward on every line repeatedly
						// scans a long identifier all the way to its beginning.
						int boundary = BreakIterator.DONE;
						while (nextBreak != BreakIterator.DONE && nextBreak <= end) {
							boundary = nextBreak;
							nextBreak = breaks.next();
						}
						if (boundary > from) {
							end = boundary;
						} else if (x > indent) {
							x = indent;
							y += lineH;
							space = 0;
							continue;
						} else {
							if (clusters == null) {
								clusters = BreakIterator.getCharacterInstance(Locale.ROOT);
								clusters.setText(text);
							}
							int cut = clusters.preceding(end + 1);
							end = cut > from ? cut : clusters.following(from);
						}
					}
					String part = text.substring(from, end);
					if (!atom.code) {
						part = part.stripTrailing();
						while (end < text.length() && text.charAt(end) == ' ') {
							end++;
						}
					}
					Run run = this.start(atom, x + space, y + lineH - LINE);
					run.text = Component.literal(part).withStyle(atom.style).getVisualOrderText();
					run.w = width(metrics, part, atom.style);
					x = run.x + run.w;
					from = end;
					if (from < text.length()) {
						x = indent;
						y += lineH;
						space = 0;
					}
				}
			}
			return y + lineH;
		}

		// CFH: Avoid copying the entire remaining paragraph for every wrapped line. Widen the probe
		// for narrow or zero-width glyphs, and never split a surrogate pair at a probe boundary.
		static int fittingEnd(StringSplitter metrics, String text, int from, int room, Style style) {
			int remaining = text.length() - from;
			int probe = Math.min(remaining, Math.max(64, room));
			while (true) {
				int limit = from + probe;
				if (limit < text.length() && Character.isSurrogatePair(text.charAt(limit - 1), text.charAt(limit))) {
					limit++;
				}
				int end = from + metrics.plainIndexAtWidth(text.substring(from, limit), room, style);
				if (end < limit || limit == text.length()) {
					return end;
				}
				probe += Math.min(probe, remaining - probe);
			}
		}

		private static int width(StringSplitter metrics, String text, Style style) {
			return (int)Math.ceil(metrics.stringWidth(FormattedText.of(text, style)));
		}

		private Run start(Atom atom, int x, int y) {
			Run run = new Run();
			run.x = x;
			run.y = y;
			run.h = LINE;
			run.code = atom.code;
			run.url = atom.url;
			run.quest = atom.quest;
			run.item = atom.item;
			this.runs.add(run);
			return run;
		}

      public int height() {
         return this.height;
      }

      public int width() {
         return this.width;
      }

      public void draw(GuiGraphics g, int x, int y, int mouseX, int mouseY, float alpha) {
         Theme t = Theme.current();
         Palette p = t.palette();
         boolean van = t.isVanilla();
         Font font = SlateDraw.font();
         int body = van ? -2039584 : p.text();
         int link = van ? -8406785 : p.accentInk();
         int codeC = van ? -8054 : Colors.mix(p.text(), p.warning(), 0.55F);
         this.hovered = null;

         for (RichText.Run r : this.runs) {
            int rx = x + r.x;
            int ry = y + r.y;
            boolean over = r.interactive() && mouseX >= rx - 1 && mouseX < rx + r.w + 1 && mouseY >= ry - 1 && mouseY < ry + r.h;
            if (over) {
               this.hovered = r;
            }
         }

         RichText.Run hot = this.hovered;

         for (RichText.Run rx : this.runs) {
            int rxx = x + rx.x;
            int ry = y + rx.y;
            if (rx.rule) {
               g.fill(rxx, ry, rxx + rx.w, ry + 1, Colors.scaleAlpha(van ? -9474193 : p.border(), alpha));
            } else if (rx.bullet) {
               g.fill(rxx, ry, rxx + rx.w, ry + rx.h, Colors.scaleAlpha(van ? -6250336 : p.accent(), alpha));
            } else if (rx.image != null) {
               SlateDraw.blit(g, rx.image, rxx, ry, rx.w, rx.h, 0.0F, 0.0F, 16, 16, 16, 16, alpha);
            } else {
               boolean lit = hot != null
                  && rx.interactive()
                  && Objects.equals(rx.url, hot.url)
                  && Objects.equals(rx.quest, hot.quest)
                  && Objects.equals(rx.item, hot.item);
               if (rx.icon != null) {
                  if (alpha > 0.6F) {
                     g.pose().pushPose();
                     g.pose().translate((float)rxx, (float)(ry - 1), 0.0F);
                     g.pose().scale(0.625F, 0.625F, 1.0F);
                     g.renderFakeItem(rx.icon, 0, 0);
                     g.pose().popPose();
                  }
               } else if (rx.text != null) {
                  int color = body;
                  if (rx.code) {
                     color = codeC;
						// CFH: Keep code backgrounds inside the text column on continuation lines.
						g.fill(Math.max(x, rxx - 2), ry - 1, Math.min(x + this.width, rxx + rx.w + 2), ry + 9,
							Colors.scaleAlpha(van ? 1610612736 : Colors.withAlpha(p.surfaceActive(), 192), alpha));
                  }

                  if (rx.url == null && rx.quest == null) {
                     if (rx.item != null) {
                        color = lit ? (van ? -96 : Colors.brighten(p.text(), 0.4F)) : (van ? -1 : Colors.brighten(p.text(), 0.15F));
                     }
                  } else {
                     color = lit ? Colors.brighten(link, 0.3F) : link;
                     g.fill(rxx, ry + 9, rxx + rx.w, ry + 10, Colors.scaleAlpha(Colors.withAlpha(color, lit ? 255 : 112), alpha));
                  }

                  g.drawString(font, rx.text, rxx, ry, Colors.scaleAlpha(color, Math.max(0.02F, alpha)), van);
               }
            }
         }
      }

      @Nullable
      public RichText.Run hovered() {
         return this.hovered;
      }

      @Nullable
      public RichText.Run at(double x, double y) {
         for (RichText.Run r : this.runs) {
            if (r.interactive() && x >= (double)(r.x - 1) && x < (double)(r.x + r.w + 1) && y >= (double)(r.y - 1) && y < (double)(r.y + r.h)) {
               return r;
            }
         }

         return null;
      }

      public boolean click(double x, double y, RichText.Host host) {
         RichText.Run r = this.at(x, y);
         if (r == null) {
            return false;
         } else if (r.quest != null) {
            host.quest(r.quest);
            return true;
         } else if (r.url != null) {
            host.url(r.url);
            return true;
         } else {
            return false;
         }
      }
   }

   private static final class Reader {
      final List<RichText.Atom> out;
      final Style base;
      final StringBuilder word = new StringBuilder();
      boolean bold;
      boolean italic;
      boolean underline;
      boolean strike;
      boolean code;
		boolean label;
      boolean space;
      @Nullable
      ChatFormatting color;
      @Nullable
      String url;
      @Nullable
      String quest;
      @Nullable
      String item;

      Reader(List<RichText.Atom> out, Style base) {
         this.out = out;
         this.base = base;
      }

      Style style() {
         Style s = this.base;
         if (this.bold) {
            s = s.withBold(true);
         }

         if (this.italic) {
            s = s.withItalic(true);
         }

         if (this.underline) {
            s = s.withUnderlined(true);
         }

         if (this.strike) {
            s = s.withStrikethrough(true);
         }

         if (this.color != null) {
            s = s.withColor(this.color);
         }

         return s;
      }

      void word() {
         if (this.word.length() != 0) {
            RichText.Atom a = new RichText.Atom();
            a.text = this.word.toString();
            a.style = this.style();
            a.space = this.space;
            a.code = this.code;
            a.url = this.url;
            a.quest = this.quest;
            a.item = this.item;
            this.out.add(a);
            this.word.setLength(0);
            this.space = false;
         }
      }

      void plain(String s) {
         for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
               this.word();
               this.space = true;
            } else {
               this.word.append(c);
            }
         }
      }

		// CFH: Only consume matched delimiters. A half-typed marker stays visible in the preview.
		private static int closing(String text, String mark, int from) {
			char marker = mark.charAt(0);
			for (int i = from; i < text.length(); i++) {
				char c = text.charAt(i);
				if (c == '\\' && marker != '`') {
					i++;
				} else if (c == '`' && marker != '`') {
					int end = text.indexOf('`', i + 1);
					if (end >= 0) {
						i = end;
					}
				} else if (c == marker) {
					int end = i + 1;
					while (end < text.length() && text.charAt(end) == marker) {
						end++;
					}
					if (end - i >= mark.length() && i > from && (marker == '`' || !Character.isWhitespace(text.charAt(i - 1)))
							&& (mark.length() != 1 || end - i != 2)
							&& (marker != '_' || end == text.length() || !identifier(text.charAt(end)))) {
						return end - mark.length();
					}
					i = end - 1;
				}
			}
			return -1;
		}

		private static boolean identifier(char c) {
			return c < 128 && Character.isLetterOrDigit(c);
		}

		private int span(String text, int start) {
			char marker = text.charAt(start);
			int from = start + 1;
			while (from < text.length() && text.charAt(from) == marker) {
				from++;
			}
			String mark = text.substring(start, from);
			boolean literal = marker == '`';
			if (from == text.length() || !literal && (Character.isWhitespace(text.charAt(from))
					|| marker == '_' && start > 0 && identifier(text.charAt(start - 1))
					|| marker == '~' && mark.length() != 2 || mark.length() > 3)) {
				this.word.append(mark);
				return from;
			}
			int end = closing(text, mark, from);
			if (end < 0) {
				this.word.append(mark);
				return from;
			}

			this.word();
			if (literal) {
				this.code = true;
				this.word.append(text, from, end);
				this.word();
				this.code = false;
			} else {
				Style nested = switch (mark) {
					case "**" -> this.style().withBold(true);
					case "***", "___" -> this.style().withBold(true).withItalic(true);
					case "__" -> this.style().withUnderlined(true); // Slate's existing editor shortcut.
					case "~~" -> this.style().withStrikethrough(true);
					default -> this.style().withItalic(true);
				};
				Reader child = new Reader(this.out, nested);
				child.label = this.label;
				child.url = this.url;
				child.quest = this.quest;
				child.space = this.space;
				child.read(text.substring(from, end));
				child.word();
				this.space = child.space;
			}
			return end + mark.length();
		}

		void read(String s) {
			for (int i = 0; i < s.length(); i++) {
				char c = s.charAt(i);
				char next = i + 1 < s.length() ? s.charAt(i + 1) : 0;
				if (c == '\\' && next > 32 && next < 127 && !Character.isLetterOrDigit(next)) {
					this.word.append(next);
					i++;
				} else if (c == '`' || c == '*' || c == '_' || c == '~' && next == '~') {
					i = this.span(s, i) - 1;
				} else if (!this.label && Character.isWhitespace(c)) {
					this.word();
					this.space = true;
				} else {
               if (c == '&' && next != 0) {
                  if (next == '&') {
                     this.word.append('&');
                     i++;
                     continue;
                  }

                  ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(next));
                  if (f != null) {
                     this.word();
                     i++;
                     if (f == ChatFormatting.RESET) {
                        this.bold = this.italic = this.underline = this.strike = false;
                        this.color = null;
                     } else if (f.isColor()) {
                        this.bold = this.italic = this.underline = this.strike = false;
                        this.color = f;
                     } else if (f == ChatFormatting.BOLD) {
                        this.bold = true;
                     } else if (f == ChatFormatting.ITALIC) {
                        this.italic = true;
                     } else if (f == ChatFormatting.UNDERLINE) {
                        this.underline = true;
                     } else if (f == ChatFormatting.STRIKETHROUGH) {
                        this.strike = true;
                     }
                     continue;
                  }
               }

               if (c == '[') {
                  int close = s.indexOf("](", i + 1);
                  int end = close < 0 ? -1 : s.indexOf(41, close + 2);
                  if (end > 0) {
                     this.word();
                     String target = s.substring(close + 2, end).trim();
                     String hadUrl = this.url;
                     String hadQuest = this.quest;
                     if (target.startsWith("quest:")) {
                        this.quest = target.substring(6).trim();
                     } else {
                        this.url = target;
                     }

                     this.read(s.substring(i + 1, close));
                     this.word();
                     this.url = hadUrl;
                     this.quest = hadQuest;
                     i = end;
                     continue;
                  }
               }

				// CFH: Label rendering must never resolve its own quest reference.
				if (c == '{' && !this.label) {
                  int end = s.indexOf(125, i + 1);
                  if (end > 0 && this.braces(s.substring(i + 1, end).trim())) {
                     i = end;
                     continue;
                  }
               }

               this.word.append(c);
            }
         }
      }

      private boolean braces(String inside) {
         if (inside.startsWith("item:")) {
            String spec = inside.substring(5).trim();
            ItemStack stack = ItemSpecs.stack(spec);
            this.word();
            String had = this.item;
            this.item = spec;
            if (!stack.isEmpty()) {
               RichText.Atom a = new RichText.Atom();
               a.icon = stack;
               a.space = this.space;
               a.item = spec;
               this.out.add(a);
               this.space = true;
            }

            boolean wasBold = this.bold;
            this.plain(ItemSpecs.name(spec).getString());
            this.word();
            this.bold = wasBold;
            this.item = had;
            return true;
         } else if (inside.startsWith("quest:")) {
            String key = inside.substring(6).trim();
            BookIndex.Entry e = QuestsState.entry(key);
            this.word();
            String had = this.quest;
            this.quest = key;
            this.plain(e == null ? key : QuestText.title(e).getString());
            this.word();
            this.quest = had;
            return true;
         } else if (!inside.isEmpty() && inside.indexOf(32) < 0 && I18n.exists(inside)) {
            this.plain(I18n.get(inside, new Object[0]));
            return true;
         } else {
            return false;
         }
      }
   }

   public static final class Run {
      int x;
      int y;
      int w;
      int h;
      @Nullable
      FormattedCharSequence text;
      @Nullable
      ItemStack icon;
      @Nullable
      ResourceLocation image;
      boolean code;
      boolean rule;
      boolean bullet;
      @Nullable
      String url;
      @Nullable
      String quest;
      @Nullable
      String item;

      @Nullable
      public String url() {
         return this.url;
      }

      @Nullable
      public String quest() {
         return this.quest;
      }

      @Nullable
      public String item() {
         return this.item;
      }

      public boolean interactive() {
         return this.url != null || this.quest != null || this.item != null;
      }
   }
}
