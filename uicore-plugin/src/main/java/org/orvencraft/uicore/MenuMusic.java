package org.orvencraft.uicore;

import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** The sound that plays while a menu is open. It only silences the music of the game; other sounds go on. */
final class MenuMusic {
   private MenuMusic() {
   }

   static void play(Player player, String name, float volume, float pitch) {
      if (!isSet(name)) return;
      player.stopSound(SoundCategory.MUSIC);
      player.stopSound(name);
      player.playSound(player.getLocation(), name, volume, pitch);
   }

   static void stop(Player player, String name) {
      if (isSet(name)) player.stopSound(name);
   }

   private static boolean isSet(String name) {
      return name != null && !name.isBlank();
   }
}
