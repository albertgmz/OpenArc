package org.orvencraft.uicore.cutscene;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.cutscene.config.CutsceneConfigLoader;

class CutsceneCursorTest {
   @Test
   void aSceneWithoutCursorHidesItFromTheFirstMoment() throws Exception {
      assertTrue(manager("{cursor: false}").hidesCursor("intro"));
   }

   @Test
   void otherScenesAndMenusWithoutASceneKeepTheCursor() throws Exception {
      CutsceneManager manager = manager("{cursor: true}");
      assertFalse(manager.hidesCursor("intro"));
      assertFalse(manager.hidesCursor("missing"));
      assertFalse(manager.hidesCursor(""));
   }

   private static CutsceneManager manager(String policy) throws Exception {
      YamlConfiguration scene = new YamlConfiguration();
      scene.loadFromString("id: intro\nstart: wait\npoints:\n  here: {world: world, x: 0, y: 64, z: 0, yaw: 0, pitch: 0}\npolicy: " + policy + "\nsteps:\n  wait: {type: wait, duration: 5, next: end}\n  end: {type: end}\n");
      CutsceneManager manager = new CutsceneManager((CutsceneManager.Host)Proxy.newProxyInstance(CutsceneManager.Host.class.getClassLoader(),
         new Class<?>[]{CutsceneManager.Host.class}, (self, method, arguments) -> null));
      manager.replaceDefinitions(Map.of("intro", CutsceneConfigLoader.load("intro", scene)));
      return manager;
   }
}
