package org.orvencraft.uicore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Decides how far each element really is. The client draws letters and items first and then the text backgrounds, from the
 * farthest center to the nearest, and never draws anything behind what is already there. So whatever goes in front has to
 * be nearer by a clear margin, and a translucent panel also needs a nearer center. Moving an element away along the
 * camera ray and enlarging it by the same factor looks identical.
 */
final class PanelLayers {
   /** Keeps the order while edge pan shifts the client camera slightly. */
   private static final double MARGIN = 1.02;
   /** Between any two depths: more than the client loses when it receives a position, even with a small view-scale. */
   private static final double GAP = 1.01;
   /** Factors grow in steps of this ratio, because the server delays moves that are too short. */
   private static final double STEP = 1.02;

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

   /** One element at a camera-relative depth. Only panels have rectangles. */
   private record Layer(String owner, double z, List<Rect> rects) {
   }

   /** Factor by owner. Lower z is in front; at the same z the later one is. */
   static Map<String, Double> factors(List<Rect> rects) {
      return factors(rects, Map.of());
   }

   /** The others are texts and items, with their depth. They count as in front of or behind everything at another depth. */
   static Map<String, Double> factors(List<Rect> rects, Map<String, Double> others) {
      Map<Layer, Double> placed = new LinkedHashMap<>();
      for (Layer back : frontToBack(rects, others)) {
         double factor = 1;
         for (Map.Entry<Layer, Double> front : placed.entrySet()) {
            factor = Math.max(factor, factorBehind(back, front.getKey(), front.getValue()));
         }
         placed.put(back, roundUp(factor));
      }
      Map<String, Double> factors = new HashMap<>();
      placed.forEach((layer, factor) -> factors.put(layer.owner(), factor));
      return factors;
   }

   private static List<Layer> frontToBack(List<Rect> rects, Map<String, Double> others) {
      Map<String, Layer> panels = new LinkedHashMap<>();
      for (Rect rect : rects) {
         if (rect.z() > 0) panels.computeIfAbsent(rect.owner(), owner -> new Layer(owner, rect.z(), new ArrayList<>())).rects().add(rect);
      }
      List<Layer> layers = new ArrayList<>(panels.values());
      Collections.reverse(layers);
      others.forEach((owner, z) -> { if (z > 0) layers.add(new Layer(owner, z, List.of())); });
      layers.sort(Comparator.comparingDouble(Layer::z));
      return layers;
   }

   private static double roundUp(double factor) {
      return Math.pow(STEP, Math.ceil(Math.log(factor) / Math.log(STEP) - 1e-9));
   }

   private static double factorBehind(Layer back, Layer front, double frontFactor) {
      if (!back.rects().isEmpty() && !front.rects().isEmpty()) return factorBehind(back.rects(), front.rects(), frontFactor);
      return front.z() < back.z() ? front.z() / back.z() * frontFactor * GAP : 1;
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
