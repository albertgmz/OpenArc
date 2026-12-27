package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class EntranceTargetsTest {
   private final EntranceTargets entrances = new EntranceTargets();
   private final UUID display = UUID.randomUUID();

   @Test
   void aSlidingDisplayEndsAtTheLayerItHasNow() {
      Location end = entrances.begin(display, at(10, 5, 3));
      Location now = entrances.redirect(display, at(10, 6, 3), at(10, 5, 4));
      assertEquals(at(10, 6, 4), now, "it keeps sliding from the same distance");
      assertEquals(at(10, 5, 4), end);
      assertEquals(at(10, 6, 5), entrances.redirect(display, now, at(10, 5, 5)));
   }

   @Test
   void aDisplayThatHasArrivedGoesStraightToItsPlace() {
      entrances.begin(display, at(10, 5, 3));
      entrances.end(display);
      assertEquals(at(10, 5, 4), entrances.redirect(display, at(0, 0, 0), at(10, 5, 4)));
   }

   private static Location at(double x, double y, double z) {
      return new Location(null, x, y, z);
   }
}
