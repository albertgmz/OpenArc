package org.orvencraft.uicore.session;

import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;

/** A menu around the player seats them on their own spot, which ends riding, gliding and lying poses. */
public final class PlayerStance {
   private static final double STANDING_EYES = 1.62;

   private PlayerStance() {
   }

   public static boolean canStayInPlace(Player player) {
      return !isCarried(player) && !isInWater(player) && hasHeadroom(player);
   }

   private static boolean isCarried(Player player) {
      return player.isInsideVehicle() || player.isGliding() || player.isRiptiding() || player.isSleeping();
   }

   private static boolean isInWater(Player player) {
      return player.isSwimming() || player.isUnderWater();
   }

   /** A seated player always has the standing height, even where they could only sneak or crawl. */
   private static boolean hasHeadroom(Player player) {
      Pose pose = player.getPose();
      if (pose == Pose.STANDING) return true;
      return pose != Pose.SWIMMING && !player.getWorld().getBlockAt(player.getLocation().add(0, STANDING_EYES, 0)).isSolid();
   }
}
