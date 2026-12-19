package com.onehumanawa.cfhcore.content.slate.core.gfx;

public enum Ease {
   LINEAR,
   OUT_CUBIC,
   IN_OUT_CUBIC,
   OUT_QUINT,
   OUT_BACK,
   OUT_EXPO,
   SPRING;

   public float apply(float t) {
      float x = t <= 0.0F ? 0.0F : Math.min(1.0F, t);

      return switch (this) {
         case LINEAR -> x;
         case OUT_CUBIC -> 1.0F - (1.0F - x) * (1.0F - x) * (1.0F - x);
         case IN_OUT_CUBIC -> x < 0.5F ? 4.0F * x * x * x : 1.0F - (float)Math.pow((double)(-2.0F * x + 2.0F), 3.0) / 2.0F;
         case OUT_QUINT -> 1.0F - (float)Math.pow((double)(1.0F - x), 5.0);
         case OUT_BACK -> {
            float c1 = 1.70158F;
            float c3 = 2.70158F;
            yield 1.0F + 2.70158F * (float)Math.pow((double)(x - 1.0F), 3.0) + 1.70158F * (float)Math.pow((double)(x - 1.0F), 2.0);
         }
         case OUT_EXPO -> x >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, (double)(-10.0F * x));
         case SPRING -> {
            float d = 1.0F - x;
            yield 1.0F - d * d * (float)Math.cos((double)x * Math.PI * 1.5);
         }
      };
   }
}
