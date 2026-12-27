package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Color;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.layout.PanelStyle;

class TextDisplayGeometryTest {
   /** Client 26.3, TextDisplayRenderer: the quad behind one space spans x -2..3 and y 0..10 font pixels of 0.025 blocks. */
   private static final float LEFT = -0.05F, RIGHT = 0.075F, BOTTOM = 0, TOP = 0.25F;

   @Test
   void panelBackgroundMeasuresExactlyItsSizeAroundItsAnchor() {
      Matrix4f matrix = matrix(TextDisplayGeometry.panel(style(1.6, 0.9, 0, 0), 0, 0, 0));
      assertPoint(-0.8F, -0.45F, matrix.transformPosition(new Vector3f(LEFT, BOTTOM, 0)));
      assertPoint(0.8F, 0.45F, matrix.transformPosition(new Vector3f(RIGHT, TOP, 0)));
   }

   @Test
   void offsetMovesThePanelAwayFromItsAnchor() {
      Matrix4f matrix = matrix(TextDisplayGeometry.panel(style(0.1, 1, 0.75, -0.5), 0, 0, 0));
      assertPoint(0.7F, -1, matrix.transformPosition(new Vector3f(LEFT, BOTTOM, 0)));
      assertPoint(0.8F, 0, matrix.transformPosition(new Vector3f(RIGHT, TOP, 0)));
   }

   @Test
   void tiltTurnsThePanelAroundItsAnchorAndKeepsItsSize() {
      Matrix4f matrix = matrix(TextDisplayGeometry.panel(style(2, 1, 0, 0), 0, 0, 90));
      assertPoint(0.5F, -1, matrix.transformPosition(new Vector3f(LEFT, BOTTOM, 0)));
      assertPoint(-0.5F, 1, matrix.transformPosition(new Vector3f(RIGHT, TOP, 0)));
   }

   @Test
   void backgroundCenterFollowsTheOffset() {
      assertPoint(0.3F, 0.2F, TextDisplayGeometry.backgroundCenter(TextDisplayGeometry.panel(style(2, 1, 0.3, 0.2), 0, 0, 0)));
   }

   @Test
   void resizingKeepsThePanelAndItsBorderAroundTheSameAnchor() {
      Transformation panel = TextDisplayGeometry.resize(TextDisplayGeometry.panel(style(2, 1, 0, 0), 0, 0, 0), 1.5F);
      Transformation border = TextDisplayGeometry.resize(TextDisplayGeometry.panel(style(0.1, 1, 1.05, 0), 0, 0, 0), 1.5F);
      assertPoint(-1.5F, -0.75F, matrix(panel).transformPosition(new Vector3f(LEFT, BOTTOM, 0)));
      assertPoint(1.5F, 0.75F, matrix(panel).transformPosition(new Vector3f(RIGHT, TOP, 0)));
      assertPoint(1.5F, -0.75F, matrix(border).transformPosition(new Vector3f(LEFT, BOTTOM, 0)));
   }

   private static PanelStyle style(double width, double height, double offsetX, double offsetY) {
      return new PanelStyle(width, height, offsetX, offsetY, Color.WHITE, null);
   }

   private static void assertPoint(float x, float y, Vector3f actual) {
      assertEquals(x, actual.x, 0.0001F);
      assertEquals(y, actual.y, 0.0001F);
   }

   private static Matrix4f matrix(Transformation transform) {
      return new Matrix4f().translate(transform.getTranslation()).rotate(transform.getLeftRotation())
         .scale(transform.getScale()).rotate(transform.getRightRotation());
   }
}
