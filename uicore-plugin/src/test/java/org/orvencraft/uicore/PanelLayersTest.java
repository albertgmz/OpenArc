package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.PanelLayers.Rect;

/** The client draws the panel whose center is farthest from the camera first, so the back panel must have the farthest center. */
class PanelLayersTest {
   private static final Rect WINDOW = new Rect("window", 0, 0, 3.56, 6, 4);
   private static final Rect CORNER = new Rect("corner", -2.5, 0, 3.54, 0.8, 0.7);

   @Test
   void backgroundIsDrawnBeforeAPanelInItsCorner() {
      assertTrue(distance(WINDOW, 1) < distance(CORNER, 1), "the case that goes wrong without layers");
      assertDrawnBefore(WINDOW, CORNER, PanelLayers.factors(List.of(WINDOW, CORNER)));
      assertDrawnBefore(WINDOW, CORNER, PanelLayers.factors(List.of(CORNER, WINDOW)));
   }

   @Test
   void theFrontPanelStaysWhereItWasDeclared() {
      assertEquals(1, PanelLayers.factors(List.of(WINDOW, CORNER)).get("corner"));
   }

   @Test
   void everyLevelOfAStackKeepsItsOrder() {
      Rect button = new Rect("button", -2.7, 0.1, 3.52, 0.3, 0.2);
      Rect wall = new Rect("wall", 0.5, 0, 3.6, 8, 5);
      var factors = PanelLayers.factors(List.of(wall, WINDOW, CORNER, button));
      assertDrawnBefore(CORNER, button, factors);
      assertDrawnBefore(WINDOW, CORNER, factors);
      assertDrawnBefore(wall, WINDOW, factors);
   }

   @Test
   void atTheSameDepthTheLaterPanelGoesOnTop() {
      Rect first = new Rect("first", 0, 0, 3.5, 2, 2), second = new Rect("second", 0.8, 0, 3.5, 1, 1);
      assertDrawnBefore(first, second, PanelLayers.factors(List.of(first, second)));
      assertDrawnBefore(second, first, PanelLayers.factors(List.of(second, first)));
   }

   @Test
   void panelsThatDoNotOverlapAreLeftAlone() {
      Rect left = new Rect("left", -1, 0, 3.5, 1, 1), right = new Rect("right", 1, 0, 3.4, 1, 1);
      assertEquals(Map.of("left", 1.0, "right", 1.0), PanelLayers.factors(List.of(left, right)));
   }

   @Test
   void aPanelMovesTogetherWithItsBorder() {
      Rect border = new Rect("window", 0, 2.05, 3.56, 6.2, 0.1);
      Rect badge = new Rect("badge", 2.5, 2.05, 3.54, 0.4, 0.4);
      var factors = PanelLayers.factors(List.of(WINDOW, border, badge));
      assertEquals(java.util.Set.of("window", "badge"), factors.keySet());
      assertDrawnBefore(WINDOW, badge, factors);
      assertDrawnBefore(border, badge, factors);
   }

   private static void assertDrawnBefore(Rect back, Rect front, Map<String, Double> factors) {
      double far = factors.get(back.owner()), near = factors.get(front.owner());
      assertTrue(distance(back, far) > distance(front, near), back.owner() + " center must be farther than " + front.owner());
      assertTrue(back.z() * far > front.z() * near, back.owner() + " must stay behind " + front.owner());
   }

   private static double distance(Rect rect, double factor) {
      return factor * Math.sqrt(rect.x() * rect.x() + rect.y() * rect.y() + rect.z() * rect.z());
   }
}
