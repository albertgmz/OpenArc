package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CursorDefaultsTest {
   /** Half the height that a 70 degree field of view shows 2.5 blocks away. */
   private static final double HALF_HEIGHT = 2.5 * Math.tan(Math.toRadians(35));
   private ConfigurationSection cursor;

   @BeforeEach
   void shippedConfig() throws Exception {
      try (var stream = getClass().getResourceAsStream("/config.yml")) {
         cursor = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8)).getConfigurationSection("cursor-item");
      }
   }

   @Test
   void theCursorMovesEquallyFastOnBothAxes() {
      assertEquals(3, cursor.getDouble("max-x"));
      assertEquals(3, cursor.getDouble("max-y"));
   }

   @Test
   void theCursorReachesTheEdgesOfAWideScreenWithoutLeavingIt() {
      assertTrue(cursor.getBoolean("movement-range.enabled"));
      assertEdge(HALF_HEIGHT * 16 / 9, "x");
      assertEdge(HALF_HEIGHT, "y");
   }

   private void assertEdge(double screen, String axis) {
      double edge = cursor.getDouble("movement-range." + axis + ".max");
      assertEquals(-edge, cursor.getDouble("movement-range." + axis + ".min"));
      assertTrue(edge <= screen && edge > screen * 0.95, axis + " ends at " + edge + " of " + screen);
   }
}
