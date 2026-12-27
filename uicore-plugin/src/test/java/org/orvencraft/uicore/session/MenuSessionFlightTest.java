package org.orvencraft.uicore.session;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MenuSessionFlightTest {
   @TempDir Path directory;
   private final List<String> changes = new ArrayList<>();

   @Test
   void aFlyingPlayerKeepsFlyingAfterTheMenuCloses() {
      Player player = player(true, true);
      MenuSession session = new MenuSession(player);
      session.rememberFlight(player);
      session.restoreFlight(player);
      assertEquals(List.of("setAllowFlight true", "setFlying true"), changes);
   }

   @Test
   void flightSurvivesInTheRecoveryJournal() throws Exception {
      Player player = player(true, true);
      MenuSession session = new MenuSession(player);
      session.rememberFlight(player);
      Path journal = directory.resolve("player.yml");
      session.save(journal);
      MenuSession.load(journal, name -> null).restoreFlight(player);
      assertEquals(List.of("setAllowFlight true", "setFlying true"), changes);
   }

   @Test
   void aPlayerOnFootIsLeftAlone() {
      Player player = player(false, false);
      MenuSession session = new MenuSession(player);
      session.rememberFlight(player);
      session.restoreFlight(player);
      assertEquals(List.of(), changes);
   }

   private Player player(boolean allowed, boolean flying) {
      World world = (World)Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class}, (self, method, arguments) -> "world");
      return (Player)Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (self, method, arguments) ->
         switch (method.getName()) {
            case "getGameMode" -> GameMode.SURVIVAL;
            case "isInvisible" -> false;
            case "isCollidable" -> true;
            case "getLocation" -> new Location(world, 1, 2, 3);
            case "getAllowFlight" -> allowed;
            case "isFlying" -> flying;
            case "setAllowFlight", "setFlying" -> { changes.add(method.getName() + " " + arguments[0]); yield null; }
            default -> throw new UnsupportedOperationException(method.getName());
         });
   }
}
