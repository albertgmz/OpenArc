package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class MenuMusicTest {
   private final List<String> calls = new ArrayList<>();

   @Test
   void closingStopsOnlyTheMusicOfTheMenu() {
      MenuMusic.stop(player(), "music.menu");
      assertEquals(List.of("stopSound music.menu"), calls);
   }

   @Test
   void playingSilencesOnlyItselfAndTheMusicOfTheGame() {
      MenuMusic.play(player(), "music.menu", 1, 1);
      assertEquals(List.of("stopSound MUSIC", "stopSound music.menu", "playSound music.menu"), calls);
   }

   @ParameterizedTest
   @NullSource
   @ValueSource(strings = {"", " "})
   void aMenuWithoutMusicDoesNothing(String name) {
      MenuMusic.play(player(), name, 1, 1);
      MenuMusic.stop(player(), name);
      assertEquals(List.of(), calls);
   }

   private Player player() {
      return (Player)Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (self, method, arguments) -> switch (method.getName()) {
         case "getLocation" -> null;
         case "stopSound" -> { calls.add("stopSound " + arguments[0]); yield null; }
         case "playSound" -> { calls.add("playSound " + arguments[1]); yield null; }
         default -> throw new UnsupportedOperationException(method.getName());
      });
   }
}
