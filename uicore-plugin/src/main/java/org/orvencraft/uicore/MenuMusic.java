package org.orvencraft.uicore;

import org.bukkit.entity.Player;

/** The sound that plays while a menu is open. No other sound of the player is touched. */
final class MenuMusic {
   private MenuMusic() {
   }

   static void play(Player player, String name, float volume, float pitch) {
      if (!isSet(name)) return;
      player.stopSound(name);
      player.playSound(player.getLocation(), name, volume, pitch);
   }

   static void stop(Player player, String name) {
      if (isSet(name)) player.stopSound(name);
   }

   static boolean isSet(String name) {
      return name != null && !name.isBlank();
   }
}
