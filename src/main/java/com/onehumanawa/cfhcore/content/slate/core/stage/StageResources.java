package com.onehumanawa.cfhcore.content.slate.core.stage;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.stage.mesh.StageModels;
import com.onehumanawa.cfhcore.content.slate.core.stage.scene.SceneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class StageResources implements ResourceManagerReloadListener {
   private static volatile int generation;
   private static boolean registered;

   public static synchronized void ensureRegistered() {
      if (!registered) {
         if (Minecraft.getInstance().getResourceManager() instanceof ReloadableResourceManager reloadable) {
            reloadable.registerReloadListener(new StageResources());
            registered = true;
         } else {
            Slate.LOGGER.warn("[Slate] stage: resource manager is not reloadable; stage caches will not follow resource reloads");
            registered = true;
         }
      }
   }

   public static int generation() {
      return generation;
   }

   public void onResourceManagerReload(ResourceManager manager) {
      generation++;
      StageModels.clear();
      SceneLoader.clear();
      StagePost.reload();
      StageSoft.reload();
      Slate.LOGGER.debug("[Slate] stage: resources reloaded (generation {})", generation);
   }
}
