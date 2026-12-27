package org.orvencraft.uicore.camera;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class MenuSeatTest {
   /** Vanilla 26.3: a pig carries its rider 0.86875 above its feet and a player sits 0.6 times their scale above theirs. */
   @Test
   void theRiderStaysExactlyWhereTheyStood() {
      for (double scale : new double[]{0.5, 1, 2}) {
         Location feet = new Location(null, 10.3, 64.5, -7.7, 30, 10);
         Location seat = MenuCameraGeometry.seatUnder(feet, 0.6 * scale);
         assertEquals(64.5, seat.getY() + 0.86875 - 0.6 * scale, 1e-9);
         assertEquals(10.3, seat.getX());
         assertEquals(-7.7, seat.getZ());
         assertEquals(64.5, feet.getY(), "the original location is kept for the way back");
      }
   }
}
