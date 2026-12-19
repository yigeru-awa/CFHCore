package com.onehumanawa.cfhcore.content.slate.core;

import com.onehumanawa.cfhcore.content.slate.core.config.CoreConfig;
import com.onehumanawa.cfhcore.content.slate.core.config.JsonConfig;
import com.onehumanawa.cfhcore.content.slate.core.net.blob.BlobChannel;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Slate {
   public static final String MOD_ID = "slate";
   public static final Logger LOGGER = LoggerFactory.getLogger("Slate");
   private static volatile boolean initialised;
   private static JsonConfig<CoreConfig> config;

   public static synchronized void init() {
      if (!initialised) {
         initialised = true;
         config = JsonConfig.of("core", CoreConfig.class, CoreConfig::new);
         boolean unmatched = !config.fileHas("betterInventoryStyle");
         if (unmatched) {
            config.get().betterInventoryStyle = "";
         }

         boolean settled = CoreConfig.settle(config);
         if (settled || unmatched) {
            config.save();
         }

         BlobChannel.register();
         LOGGER.info("[Slate] core {} on {}", version(), SlatePlatform.get().loader());
      }
   }

   public static CoreConfig config() {
      init();
      return config.get();
   }

   public static JsonConfig<CoreConfig> configFile() {
      init();
      return config;
   }

   public static String version() {
      return SlatePlatform.get().modInfo("slate").map(i -> i.version()).orElse("dev");
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("slate", path);
   }

   private Slate() {
   }
}
