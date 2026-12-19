package com.onehumanawa.cfhcore.content.slate.core.media;

import com.onehumanawa.cfhcore.content.slate.core.config.JsonConfig;

public final class MediaConfig {
   public String tenorApiKey = "";
   public String tenorProxy = "https://bigbro-itzamekyros.duckdns.org/slate/tenor/";
   public boolean diskCache = true;
   public int maxDiskCacheMb = 64;
   public int maxEntries = 64;
   public String userAgent = "Slate/1.0 (Minecraft)";
   private static JsonConfig<MediaConfig> file;

   public static synchronized JsonConfig<MediaConfig> file() {
      if (file == null) {
         file = JsonConfig.of("media", MediaConfig.class, MediaConfig::new);
      }

      return file;
   }

   public static MediaConfig get() {
      return file().get();
   }
}
