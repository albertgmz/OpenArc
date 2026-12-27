package org.orvencraft.uicore.session;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlayerStanceTest {
   @Test
   void aStandingPlayerCanOpenTheMenu() {
      assertTrue(PlayerStance.canStayInPlace(player("", Pose.STANDING, false)));
   }

   @ParameterizedTest
   @ValueSource(strings = {"isInsideVehicle", "isGliding", "isSwimming", "isSleeping", "isRiptiding", "isUnderWater"})
   void aPlayerWhoWouldFallOrLoseTheirMountCannot(String state) {
      assertFalse(PlayerStance.canStayInPlace(player(state, Pose.STANDING, false)));
   }

   @Test
   void aCrawlingPlayerHasNoRoomToSit() {
      assertFalse(PlayerStance.canStayInPlace(player("", Pose.SWIMMING, false)));
   }

   @Test
   void aSneakingPlayerNeedsAirWhereTheirEyesWillBe() {
      assertTrue(PlayerStance.canStayInPlace(player("", Pose.SNEAKING, false)));
      assertFalse(PlayerStance.canStayInPlace(player("", Pose.SNEAKING, true)));
   }

   private static Player player(String state, Pose pose, boolean lowCeiling) {
      Block block = proxy(Block.class, (name, arguments) -> name.equals("isSolid") && lowCeiling);
      World world = proxy(World.class, (name, arguments) -> {
         assertTrue(((Location)arguments[0]).getY() == 64 + 1.62, "the ceiling is checked at standing eye height");
         return block;
      });
      return proxy(Player.class, (name, arguments) -> switch (name) {
         case "getPose" -> pose;
         case "getWorld" -> world;
         case "getLocation" -> new Location(null, 10.5, 64, 10.5);
         default -> name.equals(state);
      });
   }

   private interface Answer { Object to(String method, Object[] arguments); }

   private static <T> T proxy(Class<T> type, Answer answer) {
      return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, arguments) -> answer.to(method.getName(), arguments)));
   }
}
