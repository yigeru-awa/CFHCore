package com.onehumanawa.cfhcore.content.slate.core.layout.editor;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class EditorText {
   static MutableComponent t(String key) {
      return Component.translatable("slate_editor." + key);
   }

   static MutableComponent t(String key, Object... args) {
      return Component.translatable("slate_editor." + key, args);
   }

   private EditorText() {
   }
}
