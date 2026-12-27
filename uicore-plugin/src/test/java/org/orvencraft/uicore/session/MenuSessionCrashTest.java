package org.orvencraft.uicore.session;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MenuSessionCrashTest {
   @TempDir Path directory;
   private final Map<String, Object> state = new HashMap<>(Map.of("GameMode", GameMode.SURVIVAL, "Invisible", false, "Collidable", true));

   @Test
   void aPlayerSavedInTheMiddleOfAMenuIsRepairedFromTheJournal() throws Exception {
      Map<String, Object> before = Map.copyOf(state);
      Path journal = directory.resolve("player.yml");
      new MenuSession(player()).save(journal);
      // What the server had written to the player's own data when it died.
      state.putAll(Map.of("GameMode", GameMode.ADVENTURE, "Invisible", true, "Collidable", false));

      MenuSession.load(journal, name -> null).restore(player());

      assertEquals(before, state);
   }

   private Player player() {
      World world = (World)Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class}, (self, method, arguments) -> "world");
      return (Player)Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (self, method, arguments) -> {
         String name = method.getName();
         if (name.equals("getLocation")) return new Location(world, 1, 2, 3);
         if (name.startsWith("set")) return state.put(name.substring(3), arguments[0]) == null ? null : null;
         return state.get(name.replaceFirst("^(get|is)", ""));
      });
   }
}
