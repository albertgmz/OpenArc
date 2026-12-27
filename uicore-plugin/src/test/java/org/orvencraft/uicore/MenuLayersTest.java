package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.orvencraft.uicore.PanelLayers.Rect;
import org.orvencraft.uicore.camera.MenuCameraFrame;
import org.orvencraft.uicore.camera.MenuCameraGeometry;
import org.orvencraft.uicore.cutscene.model.CameraPose;
import org.orvencraft.uicore.position.DynamicPositionSpec.Position;
import org.orvencraft.uicore.section.MenuConfigLoader;
import org.orvencraft.uicore.section.Section;

/**
 * The client draws letters and items first and then the panels, and keeps whatever is nearer to the camera.
 * An element that has to be seen in front must therefore be nearer, not only drawn later.
 */
class MenuLayersTest {
   private static final double SCALE = 0.08;
   private static final double NETWORK_STEP = 1 / 4096.0;
   /** The server does not send a shorter move at once. */
   private static final double SHORTEST_MOVE = Math.sqrt(7.62939453125E-6);
   /** Letters and items, by z. */
   private static final Map<String, Double> OTHERS = Map.of("art", 3.55, "header", 3.545, "icon", 3.52, "title", 3.5, "price", 3.5);
   private static final List<Rect> PANELS = List.of(
      new Rect("window", -0.6, 0, 3.56, 7.4, 4.2), new Rect("card", -1.4, 0.4, 3.54, 1.9, 1.4), new Rect("other", 2.1, -1.2, 3.54, 1.9, 1.4),
      new Rect("bar", -1.4, -0.1, 3.53, 1.5, 0.06), new Rect("filled", -1.9, -0.1, 3.52, 0.5, 0.06), new Rect("close", 2.4, -1.9, 3.53, 1.3, 0.26));

   @TempDir
   Path directory;

   static Stream<Arguments> views() {
      return DoubleStream.of(0, 45, 90, 135, 180, 225, 270).boxed()
         .flatMap(yaw -> DoubleStream.of(-60, 0, 60).mapToObj(pitch -> Arguments.of(yaw, pitch)));
   }

   @ParameterizedTest
   @MethodSource("views")
   void whatHasASmallerZIsNearerInEveryDirectionAndFarFromTheOrigin(double yaw, double pitch) {
      var frame = new MenuCameraFrame(new CameraPose("world", 2300.37, 110.62, -2900.81, yaw, pitch));
      Map<String, Double> z = zByElement(), factors = PanelLayers.factors(PANELS, OTHERS);
      Map<String, Double> depth = new LinkedHashMap<>();
      z.forEach((key, value) -> depth.put(key, depth(frame, at(key, value), factors.get(key))));
      for (String back : z.keySet()) {
         for (String front : z.keySet()) {
            if (z.get(front) >= z.get(back) || apart(front, back)) continue;
            assertTrue(depth.get(back) > depth.get(front) * 1.005, front + " in front of " + back + ": " + depth);
         }
      }
   }

   @Test
   void aCardThatMovesBackDoesNotGoBehindTheArtOfTheBackground() {
      var factors = PanelLayers.factors(PANELS, OTHERS);
      assertTrue(factors.get("card") * 3.54 > 3.55, "the case that goes wrong if only panels have layers");
      assertTrue(factors.get("art") * 3.55 > factors.get("card") * 3.54);
   }

   @Test
   void lettersAtTheSameDepthStayWhereTheyWereDeclared() {
      var factors = PanelLayers.factors(List.of(), Map.of("a", 3.5, "b", 3.5, "c", 4.0));
      assertEquals(Map.of("a", 1.0, "b", 1.0, "c", 1.0), factors);
   }

   @Test
   void theOrderOfDeclarationDoesNotMatterForDifferentDepths() {
      List<Rect> reversed = new ArrayList<>(PANELS);
      java.util.Collections.reverse(reversed);
      assertEquals(PanelLayers.factors(PANELS, OTHERS), PanelLayers.factors(reversed, OTHERS));
   }

   @Test
   void everyChangeOfLayerIsLongEnoughForTheServerToSendIt() {
      List<Double> used = new ArrayList<>(PanelLayers.factors(PANELS, OTHERS).values());
      used.addAll(PanelLayers.factors(PANELS.subList(0, 2), OTHERS).values());
      for (double from : used) {
         for (double to : used) {
            if (from != to) assertTrue(Math.abs(from - to) * 3.5 * SCALE > SHORTEST_MOVE, from + " to " + to);
         }
      }
   }

   @Test
   void aMenuAtTheEyesIsMeasuredFromTheEyesSoItDoesNotShiftWithThePitch() throws Exception {
      Section eyes = load("eyes"), feet = load("feet");
      assertTrue(eyes.cameraViewpointCoordinates);
      assertTrue(eyes.copyWithCamera("world", 1, 2, 3, 90, -60).cameraViewpointCoordinates);
      assertFalse(feet.cameraViewpointCoordinates);
   }

   private Section load(String anchor) throws Exception {
      Files.writeString(directory.resolve("menu.yml"), "example:\n  camera-position: {type: player, anchor: " + anchor + "}\n");
      return MenuConfigLoader.loadMenuSections(directory.toFile()).get("example");
   }

   private static Map<String, Double> zByElement() {
      Map<String, Double> z = new LinkedHashMap<>(OTHERS);
      PANELS.forEach(panel -> z.put(panel.owner(), panel.z()));
      return z;
   }

   private static Position at(String key, double z) {
      return PANELS.stream().filter(panel -> panel.owner().equals(key)).findFirst()
         .map(panel -> new Position(panel.x(), panel.y(), z)).orElse(new Position(-2.7, 1.3, z));
   }

   /** Two panels that never cover each other keep their places. */
   private static boolean apart(String first, String second) {
      return !OTHERS.containsKey(first) && !OTHERS.containsKey(second)
         && PanelLayers.factors(PANELS.stream().filter(panel -> List.of(first, second).contains(panel.owner())).toList()).values().stream().allMatch(factor -> factor == 1);
   }

   /** How far the client puts an element: its position arrives in steps and is then taken from the camera's in single precision. */
   private static double depth(MenuCameraFrame frame, Position declared, double factor) {
      Position position = MenuCameraGeometry.fromEye(MenuCameraGeometry.fromEye(declared, new Position(0, 0, 0), factor), new Position(0, 0, 0), SCALE);
      Vector offset = frame.right().multiply(position.x()).add(frame.up().multiply(position.y())).add(frame.forward().multiply(position.z()));
      Vector seen = new Vector(seen(frame.pose().x(), offset.getX()), seen(frame.pose().y(), offset.getY()), seen(frame.pose().z(), offset.getZ()));
      return seen.dot(frame.forward());
   }

   private static float seen(double camera, double offset) {
      return (float)(Math.round((camera + offset) / NETWORK_STEP) * NETWORK_STEP - camera);
   }
}
