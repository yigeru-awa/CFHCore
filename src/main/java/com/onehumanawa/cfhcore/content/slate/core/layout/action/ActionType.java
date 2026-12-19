package com.onehumanawa.cfhcore.content.slate.core.layout.action;

import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;

public record ActionType(String id, Component label, List<ActionType.Arg> args, ActionType.Runner runner) {
   public void run(Map<String, String> values) {
      this.runner.run(values);
   }

   public static record Arg(String key, Component label, ActionType.Arg.Kind kind, String defaultValue, List<String> choices) {
      public static ActionType.Arg text(String key, Component label, String def) {
         return new ActionType.Arg(key, label, ActionType.Arg.Kind.TEXT, def, List.of());
      }

      public static ActionType.Arg multiline(String key, Component label, String def) {
         return new ActionType.Arg(key, label, ActionType.Arg.Kind.MULTILINE, def, List.of());
      }

      public static ActionType.Arg bool(String key, Component label, boolean def) {
         return new ActionType.Arg(key, label, ActionType.Arg.Kind.BOOL, Boolean.toString(def), List.of());
      }

      public static ActionType.Arg number(String key, Component label, String def) {
         return new ActionType.Arg(key, label, ActionType.Arg.Kind.NUMBER, def, List.of());
      }

      public static ActionType.Arg choice(String key, Component label, String def, List<String> choices) {
         return new ActionType.Arg(key, label, ActionType.Arg.Kind.CHOICE, def, choices);
      }

      public static ActionType.Arg screen(String key, Component label) {
         return new ActionType.Arg(key, label, ActionType.Arg.Kind.SCREEN_ID, "minecraft:title", List.of());
      }

      public static enum Kind {
         TEXT,
         MULTILINE,
         NUMBER,
         BOOL,
         SCREEN_ID,
         ACTION_LIST,
         CHOICE;
      }
   }

   @FunctionalInterface
   public interface Runner {
      void run(Map<String, String> var1);
   }
}
