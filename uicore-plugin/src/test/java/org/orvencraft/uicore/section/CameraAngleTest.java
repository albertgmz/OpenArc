package org.orvencraft.uicore.section;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CameraAngleTest {
   /** The spawn and head packets of a mob carry its angles as 256ths of a turn. */
   private static final float STEP = 360F / 256;

   @ParameterizedTest
   @CsvSource({"37.3, 12.4", "-179.6, -89.9", "359.9, 0.6", "0, 0"})
   void theMenuFacesAnAngleThatTheCameraCanTake(float yaw, float pitch) {
      Section menu = menu(yaw, pitch).alignedToCamera();
      assertEquals(Math.rint(menu.yaw / STEP) * STEP, menu.yaw, "yaw is a whole step");
      assertEquals(Math.rint(menu.pitch / STEP) * STEP, menu.pitch, "pitch is a whole step");
      assertEquals(yaw, menu.yaw, STEP / 2);
      assertEquals(pitch, menu.pitch, STEP / 2);
   }

   @Test
   void theCursorStillStartsAtTheCentre() {
      Section menu = menu(37.3F, 12.4F);
      menu.playerYawOffset = 5;
      menu.playerPitchOffset = -2;
      Section aligned = menu.alignedToCamera();
      // The player faces the menu's angle minus the offset; the turn towards the menu must stay zero.
      assertEquals(aligned.yaw, 37.3F - 5 + aligned.playerYawOffset, 1e-4);
      assertEquals(aligned.pitch, 12.4F + 2 + aligned.playerPitchOffset, 1e-4);
   }

   private static Section menu(float yaw, float pitch) {
      return new Section(1.5, "world", 1, 2, 3, yaw, pitch, "", List.of(), List.of(), false);
   }
}
