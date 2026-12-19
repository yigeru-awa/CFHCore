package com.onehumanawa.cfhcore.content.slate.core.layout.editor;

import com.onehumanawa.cfhcore.content.slate.core.client.CoreActions;
import com.onehumanawa.cfhcore.content.slate.core.layout.LayoutStore;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.screen.ScreenIds;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateDropdown;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToggle;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

final class EditorForms {
   static final int FIELD_H = 20;
   static final int MULTILINE_H = 56;
   static final int ACTION_LIST_H = 44;

   static int height(ActionType.Arg.Kind kind) {
      return switch (kind) {
         case MULTILINE -> 56;
         case ACTION_LIST -> 44;
         default -> 20;
      };
   }

   static boolean captioned(ActionType.Arg.Kind kind) {
      return kind != ActionType.Arg.Kind.BOOL;
   }

   static AbstractWidget field(int x, int y, int w, ActionType.Arg arg, String value, Consumer<String> onChange) {
      String v = value == null ? "" : value;

      return (AbstractWidget)(switch (arg.kind()) {
         case MULTILINE -> new MultiLineField(x, y, w, 56, arg.label()).text(v).onChange(onChange);
         case ACTION_LIST -> new MultiLineField(x, y, w, 44, arg.label()).text(v).placeholder(EditorText.t("props.action_list_hint")).onChange(onChange);
         case BOOL -> new SlateToggle(x, y, w, arg.label(), Boolean.parseBoolean(v), b -> onChange.accept(Boolean.toString(b)));
         case NUMBER -> new EditorTextField(x, y, w, arg.label()).decimal().text(v).onChange(onChange);
         case CHOICE -> {
            List<String> opts = new ArrayList<>(arg.choices());
            if (!v.isEmpty() && !opts.contains(v)) {
               opts.add(0, v);
            }

            String cur = opts.contains(v) ? v : (opts.isEmpty() ? v : opts.get(0));
            // CFH: Translate dropdown captions while keeping the original values for serialization.
            String prefix = "page".equals(arg.key()) ? "slate_teams.page." : "slate_editor.choice.";
            yield new SlateDropdown<>(x, y, w, opts, cur,
               s -> Component.translatableWithFallback(prefix + s.toLowerCase(Locale.ROOT), s), onChange);
         }
         case SCREEN_ID -> new SlateDropdown<>(x, y, w, screenIds(v), v, EditorForms::screenLabel, onChange);
         default -> new EditorTextField(x, y, w, arg.label()).text(v).onChange(onChange);
      });
   }

   static List<String> customScreens() {
      List<String> out = new ArrayList<>();

      try {
         for (String id : LayoutStore.saved()) {
            if (id.startsWith("custom:")) {
               out.add(id.substring(7));
            }
         }
      } catch (Exception var3) {
      }

      out.sort(null);
      return out;
   }

   static List<String> screenIds(String include) {
      Set<String> ids = new LinkedHashSet<>();
      if (include != null && !include.isBlank()) {
         ids.add(include);
      }

      try {
         synchronized (CoreActions.SCREEN_FACTORIES) {
            ids.addAll(CoreActions.SCREEN_FACTORIES.keySet());
         }
      } catch (Exception var6) {
      }

      for (String c : customScreens()) {
         ids.add("custom:" + c);
      }

      try {
         ids.addAll(ScreenIds.known());
      } catch (Exception var4) {
      }

      ids.remove("slate:custom");
      return new ArrayList<>(ids);
   }

   static Component screenLabel(String id) {
      if (id == null || id.isEmpty()) {
         return Component.literal("-");
      } else if (id.startsWith("custom:")) {
         return EditorText.t("props.custom_screen", id.substring(7));
      } else {
         String display = ScreenIds.display(id);
         String path = id.substring(id.indexOf(58) + 1);
         return Component.literal(display.equals(path) ? id : display + "  (" + id + ")");
      }
   }

   private EditorForms() {
   }
}
