package com.onehumanawa.cfhcore.content.slate.core.screen.slot;

import com.onehumanawa.cfhcore.content.slate.core.theme.Skin;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

public enum Style {
   SLATE,
   VANILLA;

   public static Style parse(@Nullable String s, Style fallback) {
      if (s == null) {
         return fallback;
      } else {
         String v = s.trim().toUpperCase(Locale.ROOT);
         if (v.equals("VANILLA")) {
            return VANILLA;
         } else {
            return !v.equals("SLATE") && !v.equals("DARK") ? fallback : SLATE;
         }
      }
   }

   public static Style of(Skin skin) {
      return skin == Skin.VANILLA ? VANILLA : SLATE;
   }

   public Skin skin() {
      return this == VANILLA ? Skin.VANILLA : Skin.DARK;
   }

   public String key() {
      return this.name().toLowerCase(Locale.ROOT);
   }
}
