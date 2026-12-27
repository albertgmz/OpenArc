package org.orvencraft.uicore;

import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.orvencraft.uicore.layout.MenuLayout;

/** Look shared by every path that creates a menu display. */
final class MenuDisplayStyle {
   static final int FULL_BRIGHTNESS = 15;

   private MenuDisplayStyle() {
   }

   static void brighten(Display display, int level) {
      display.setBrightness(new Display.Brightness(level, level));
   }

   /** The cursor moves every tick; a longer interpolation would leave it behind the pointer. */
   static void followPointer(Display display) {
      display.setTeleportDuration(1);
   }

   /** A panel holds a single space, so wrapping does not apply to it. */
   static void wrapText(TextDisplay display, MenuLayout layout) {
      if (layout.isPanelLayout()) return;
      display.setLineWidth(layout.getLineWidth());
      display.setAlignment(layout.getTextAlignment());
   }

   static void applyCursorText(TextDisplay display, String text, Vector3f scale, double offsetX, double offsetY) {
      display.text(ColorParser.parse(text));
      display.setDefaultBackground(false);
      display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
      display.setShadowed(false);
      display.setBillboard(Display.Billboard.CENTER);
      brighten(display, FULL_BRIGHTNESS);
      display.setTransformation(TextDisplayGeometry.cursor(scale, offsetX, offsetY));
   }

   static void applyText(TextDisplay display, MenuLayout layout, Color background) {
      brighten(display, layout.getBrightness());
      display.setBackgroundColor(background);
      wrapText(display, layout);
      if (layout.isPanelLayout()) {
         display.addScoreboardTag(TextDisplayHitBox.PANEL_HITBOX_TAG);
         display.setTransformation(TextDisplayGeometry.panel(layout.getPanelStyle(), layout.tiltX, layout.tiltY, layout.tiltZ));
         return;
      }
      Transformation previous = display.getTransformation();
      display.setTransformation(new Transformation(
         previous.getTranslation(),
         previous.getLeftRotation().rotationYXZ((float)Math.toRadians(layout.tiltY), (float)Math.toRadians(layout.tiltX), (float)Math.toRadians(layout.tiltZ)),
         new Vector3f((float)layout.getTextSize()),
         previous.getRightRotation()
      ));
   }
}
