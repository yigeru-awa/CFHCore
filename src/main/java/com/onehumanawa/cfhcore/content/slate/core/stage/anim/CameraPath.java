package com.onehumanawa.cfhcore.content.slate.core.stage.anim;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import java.util.Locale;

public interface CameraPath {
   void sample(float var1, CameraPose var2);

   float durationMs();

   Ease ease();

   default void begin(CameraPose current) {
   }

   static Ease parseEase(String name) {
      if (name == null) {
         return Ease.OUT_CUBIC;
      } else {
         String var1 = name.trim().toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");

         return switch (var1) {
            case "linear" -> Ease.LINEAR;
            case "inoutcubic" -> Ease.IN_OUT_CUBIC;
            case "outquint" -> Ease.OUT_QUINT;
            case "outback" -> Ease.OUT_BACK;
            case "outexpo" -> Ease.OUT_EXPO;
            case "spring" -> Ease.SPRING;
            default -> Ease.OUT_CUBIC;
         };
      }
   }
}
