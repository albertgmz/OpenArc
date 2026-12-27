package org.orvencraft.uicore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The client draws text backgrounds from the farthest center to the nearest, so a translucent panel away from the middle
 * can be drawn before the large panel behind it and lose that background. Moving the back panel away along the camera ray
 * and enlarging it by the same factor looks identical and restores the order.
 */
final class PanelLayers {
   /** Keeps the order while edge pan shifts the client camera slightly. */
   private static final double MARGIN = 1.02;

   private PanelLayers() {
   }

   /** A panel or a piece of its border, centered at camera-relative coordinates. */
   record Rect(String owner, double x, double y, double z, double width, double height) {
      private double distance() {
         return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
      }

      private boolean overlaps(Rect other) {
         return overlaps(this.x, this.width, this.z, other.x, other.width, other.z)
            && overlaps(this.y, this.height, this.z, other.y, other.height, other.z);
      }

      private static boolean overlaps(double a, double sizeA, double depthA, double b, double sizeB, double depthB) {
         return Math.abs(a / depthA - b / depthB) < sizeA / 2 / depthA + sizeB / 2 / depthB;
      }
   }

   /** Factor by owner. Lower z is in front; at the same z the later one is. */
   static Map<String, Double> factors(List<Rect> rects) {
      Map<String, List<Rect>> owners = new HashMap<>();
      List<Rect> frontToBack = new ArrayList<>(rects);
      frontToBack.removeIf(rect -> rect.z() <= 0);
      Collections.reverse(frontToBack);
      frontToBack.sort(Comparator.comparingDouble(Rect::z));
      List<String> order = new ArrayList<>();
      for (Rect rect : frontToBack) {
         owners.computeIfAbsent(rect.owner(), owner -> { order.add(owner); return new ArrayList<>(); }).add(rect);
      }
      Map<String, Double> factors = new HashMap<>();
      for (String back : order) {
         double factor = 1;
         for (Map.Entry<String, Double> front : factors.entrySet()) {
            factor = Math.max(factor, factorBehind(owners.get(back), owners.get(front.getKey()), front.getValue()));
         }
         factors.put(back, factor);
      }
      return factors;
   }

   private static double factorBehind(List<Rect> back, List<Rect> front, double frontFactor) {
      double factor = 1;
      for (Rect behind : back) {
         for (Rect ahead : front) {
            if (!behind.overlaps(ahead)) continue;
            double farther = Math.max(ahead.distance() / behind.distance(), ahead.z() / behind.z());
            factor = Math.max(factor, farther * frontFactor * MARGIN);
         }
      }
      return factor;
   }
}
