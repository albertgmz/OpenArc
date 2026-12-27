package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PluginIdentityTest {
   @Test
   void isNamedOpenArcAndStillProvidesUIcore() throws Exception {
      try (var stream = getClass().getResourceAsStream("/plugin.yml")) {
         var plugin = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
         assertEquals("OpenArc", plugin.getString("name"));
         assertEquals(List.of("UIcore"), plugin.getStringList("provides"));
         assertTrue(plugin.getStringList("commands.uicore.aliases").containsAll(List.of("ui", "openarc")));
      }
   }

   @Test
   void menuViewersCanUseEveryNameOfThePluginCommand() {
      for (String command : List.of("uicore stop", "ui stop", "openarc stop", "openarc:uicore stop", "OpenArc:openarc", "uicore:ui stop"))
         assertTrue(MenuListener.isPluginCommand(command), command);
      assertFalse(MenuListener.isPluginCommand("openarcade"));
      assertFalse(MenuListener.isPluginCommand("spawn"));
   }
}
