package org.orvencraft.uicore;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.orvencraft.uicore.layout.PanelStyle;

/**
 * Places what a text display draws. The client renders text at 0.025 blocks per font pixel and one line sits on the origin.
 * Behind a single space (4 px advance) it draws a 5x10 px background whose center is half a pixel right of the origin.
 */
final class TextDisplayGeometry {
   private static final float PIXEL = 0.025F;
   private static final float BACKGROUND_WIDTH = 5 * PIXEL;
   private static final float BACKGROUND_HEIGHT = 10 * PIXEL;
   private static final Vector3f BACKGROUND_CENTER = new Vector3f(0.5F * PIXEL, BACKGROUND_HEIGHT / 2, 0);
   /** Upper-left corner of a regular glyph, 8 px wide with ascent 7. */
   private static final Vector3f GLYPH_TIP = new Vector3f(-3.5F * PIXEL, 9 * PIXEL, 0);

   private TextDisplayGeometry() {
   }

   /** Depth scale stays at 1, so later uniform scaling can be read back from it. */
   static Transformation panel(PanelStyle style, float tiltX, float tiltY, float tiltZ) {
      Vector3f scale = new Vector3f((float)style.width() / BACKGROUND_WIDTH, (float)style.height() / BACKGROUND_HEIGHT, 1);
      Quaternionf tilt = new Quaternionf().rotationYXZ((float)Math.toRadians(tiltY), (float)Math.toRadians(tiltX), (float)Math.toRadians(tiltZ));
      Vector3f translation = new Vector3f((float)style.offsetX(), (float)style.offsetY(), 0).sub(new Vector3f(BACKGROUND_CENTER).mul(scale));
      return new Transformation(tilt.transform(translation), tilt, scale, new Quaternionf());
   }

   /** Grows a panel from its anchor; its translation centers it, so it has to grow with the scale. */
   static Transformation resize(Transformation transform, float factor) {
      return new Transformation(new Vector3f(transform.getTranslation()).mul(factor), transform.getLeftRotation(),
         new Vector3f(transform.getScale()).mul(factor), transform.getRightRotation());
   }

   /** Puts the upper-left corner of the glyph on the origin; offsets are font pixels to the right and up. */
   static Transformation cursor(Vector3f scale, double offsetX, double offsetY) {
      Vector3f translation = new Vector3f((float)offsetX * PIXEL, (float)offsetY * PIXEL, 0).sub(GLYPH_TIP).mul(scale);
      return new Transformation(translation, new Quaternionf(), new Vector3f(scale), new Quaternionf());
   }

   static Vector3f backgroundCenter(Transformation transform) {
      Vector3f center = new Vector3f(BACKGROUND_CENTER).mul(transform.getScale());
      return transform.getLeftRotation().transform(center).add(transform.getTranslation());
   }
}
