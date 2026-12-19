package com.onehumanawa.cfhcore.content.slate.core.stage.platform;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.platform.Services;
import com.onehumanawa.cfhcore.content.slate.core.stage.scene.SceneCommandHandler;
import java.util.ServiceConfigurationError;

public interface StageCommands {
   StageCommands NONE = handler -> Slate.LOGGER.info("[Slate] stage: no client command service on this loader; use the slate:scene_capture action");

   static StageCommands get() {
      try {
         return Services.load(StageCommands.class);
      } catch (ServiceConfigurationError | IllegalStateException var1) {
         return NONE;
      }
   }

   void register(SceneCommandHandler var1);
}
