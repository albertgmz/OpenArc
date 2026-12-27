package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Color;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class TextCursorTest {
   private static final float PIXEL = 0.025F;
   private final Map<String, Object> applied = new HashMap<>();

   /** Client 26.3: an 8 px wide glyph with ascent 7 starts at x -3.5 and tops out at y 9 font pixels. */
   @Test
   void tipLandsOnTheClickPointAtAnyScale() {
      for (Vector3f scale : new Vector3f[]{new Vector3f(0.5F), new Vector3f(1), new Vector3f(2.5F, 1.5F, 1)}) {
         assertPoint(0, 0, tip(TextDisplayGeometry.cursor(scale, 0, 0), -3.5F, 9));
      }
   }

   /** A 16 px wide glyph with ascent 13 starts at x -7.5 and tops out at y 15 font pixels. */
   @Test
   void offsetsAreFontPixelsRightAndUpSoOtherGlyphsCanBeAligned() {
      assertPoint(0, 0, tip(TextDisplayGeometry.cursor(new Vector3f(2), 4, -6), -7.5F, 15));
   }

   @Test
   void cursorShowsItsTextWithoutBackgroundAtFullBrightness() {
      MenuDisplayStyle.applyCursorText(display(), "<font:auralia:cursor>A</font>", new Vector3f(1), 0, 0);
      TextComponent text = (TextComponent)((Component)applied.get("text")).compact();
      assertEquals("A", text.content());
      assertEquals(Key.key("auralia:cursor"), text.font());
      assertEquals(Color.fromARGB(0), applied.get("setBackgroundColor"));
      assertEquals(new Display.Brightness(15, 15), applied.get("setBrightness"));
      assertEquals(false, applied.get("setShadowed"));
   }

   @Test
   void cursorReachesEachNewPositionInOneTick() {
      MenuDisplayStyle.followPointer(display());
      assertEquals(1, applied.get("setTeleportDuration"));
   }

   @Test
   void theShippedConfigKeepsTheItemCursor() throws Exception {
      try (var stream = getClass().getResourceAsStream("/config.yml")) {
         var config = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
         assertEquals("", config.get("cursor-item.text"));
         assertEquals(0, config.get("cursor-item.offset-x"));
         assertEquals(0, config.get("cursor-item.offset-y"));
      }
   }

   private static Vector3f tip(Transformation transform, float x, float y) {
      return new Matrix4f().translate(transform.getTranslation()).rotate(transform.getLeftRotation())
         .scale(transform.getScale()).rotate(transform.getRightRotation()).transformPosition(new Vector3f(x * PIXEL, y * PIXEL, 0));
   }

   private static void assertPoint(float x, float y, Vector3f actual) {
      assertEquals(x, actual.x, 0.0001F);
      assertEquals(y, actual.y, 0.0001F);
   }

   private TextDisplay display() {
      return (TextDisplay)java.lang.reflect.Proxy.newProxyInstance(TextDisplay.class.getClassLoader(), new Class<?>[]{TextDisplay.class},
         (proxy, method, args) -> {
            applied.put(method.getName(), args[0]);
            return null;
         });
   }
}
