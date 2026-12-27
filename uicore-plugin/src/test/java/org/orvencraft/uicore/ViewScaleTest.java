package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.orvencraft.uicore.camera.MenuCameraFrame;
import org.orvencraft.uicore.camera.MenuCameraGeometry;
import org.orvencraft.uicore.cutscene.model.CameraPose;
import org.orvencraft.uicore.position.DynamicPositionSpec.Position;
import org.orvencraft.uicore.section.MenuConfigLoader;
import org.orvencraft.uicore.section.Section;

class ViewScaleTest {
   private static final double SCALE = 0.08;
   /** Entity moves reach the client in steps of this size on every world axis. */
   private static final double NETWORK_STEP = 1 / 4096.0;
   private static final Position EYE = MenuCameraGeometry.eye(0.765, 12);
   private static final MenuCameraFrame FRAME = new MenuCameraFrame(new CameraPose("world", 1234.567, 64.3, -987.123, 37, 12));

   @TempDir
   Path directory;

   @Test
   void movesTheMenuTowardsTheEyeWithoutChangingWhereItIsSeen() {
      Position declared = new Position(-2.5, 1.1, 3.5), scaled = MenuCameraGeometry.fromEye(declared, EYE, SCALE);
      Vector before = direction(declared), after = direction(scaled);
      assertEquals(before.getX(), after.getX(), 1e-12);
      assertEquals(before.getY(), after.getY(), 1e-12);
      assertEquals(SCALE * (declared.z() - EYE.z()), scaled.z() - EYE.z(), 1e-12);
      assertEquals(declared, MenuCameraGeometry.fromEye(declared, EYE, 1));
   }

   @Test
   void theEyeIsStraightAboveTheCameraEntityAtAnyPitch() {
      Vector eye = FRAME.right().multiply(EYE.x()).add(FRAME.up().multiply(EYE.y())).add(FRAME.forward().multiply(EYE.z()));
      assertEquals(0, eye.getX(), 1e-9);
      assertEquals(0.765, eye.getY(), 1e-9);
      assertEquals(0, eye.getZ(), 1e-9);
   }

   @Test
   void layersOneHundredthApartKeepTheirOrderAfterNetworkRounding() {
      for (double x = -3; x <= 3; x += 0.07) {
         double back = received(new Position(x, 0.4, 3.51)).getZ(), front = received(new Position(x, 0.4, 3.50)).getZ();
         assertTrue(front < back, "x " + x + ": " + front + " is not in front of " + back);
      }
   }

   @Test
   void networkRoundingMovesTheCursorLessThanOnePixel() {
      double pixel = 2 * Math.tan(Math.toRadians(35)) / 1080;
      for (double x = -2; x <= 2; x += 0.013) {
         Position cursor = new Position(x, 0.3, 2.5);
         Vector seen = received(cursor), exact = direction(cursor);
         assertEquals(exact.getX(), seen.getX() / seen.getZ(), pixel);
         assertEquals(exact.getY(), seen.getY() / seen.getZ(), pixel);
      }
   }

   @Test
   void theSamePointsStayClickable() {
      Position text = new Position(-1.7, 0.9, 3.5);
      int hits = 0;
      for (double x = -2.4; x <= -0.2; x += 0.01) {
         Position cursor = new Position(x, 0.85, 2.5);
         boolean declared = hits(text, cursor, 1);
         assertEquals(declared, hits(text, cursor, SCALE), "x " + x);
         if (declared) hits++;
      }
      assertTrue(hits > 20 && hits < 200);
   }

   @Test
   void menusAreDrawnAtFullSizeUnlessTheySayOtherwise() throws Exception {
      assertEquals(1, load("").viewScale);
      assertEquals(0.08, load("  view-scale: 0.08\n").viewScale);
   }

   @Test
   void theViewersCopyOfAMenuKeepsItsScaleAndCameraAnchor() throws Exception {
      Files.writeString(directory.resolve("menu.yml"),
         "example:\n  view-scale: 0.1\n  camera-position: {type: player, anchor: eyes}\n");
      Section copy = MenuConfigLoader.loadMenuSections(directory.toFile()).get("example").copyWithCamera("world", 1, 2, 3, 0, 0);
      assertEquals(0.1, copy.viewScale);
      assertTrue(copy.cameraAtEyes);
   }

   @Test
   void rejectsUnusableValues() {
      for (String value : new String[]{"0", "0.04", "1.01", "-1", "'0.08'", "true"}) {
         var error = assertThrows(IllegalArgumentException.class, () -> load("  view-scale: " + value + "\n"), value);
         assertTrue(error.getMessage().contains("example.view-scale"));
      }
      var error = assertThrows(IllegalArgumentException.class, () -> {
         Files.writeString(directory.resolve("menu.yml"), "example:\n  camera-position: {type: player, anchor: nose}\n");
         MenuConfigLoader.loadMenuSections(directory.toFile());
      });
      assertTrue(error.getMessage().contains("example.camera-position.anchor"));
   }

   private Section load(String field) throws Exception {
      Files.writeString(directory.resolve("menu.yml"), "example:\n" + field + "  camera-position: {type: player}\n");
      return MenuConfigLoader.loadMenuSections(directory.toFile()).get("example");
   }

   private static boolean hits(Position text, Position cursor, double scale) {
      Vector anchor = vector(MenuCameraGeometry.fromEye(text, EYE, scale));
      return TextDisplayHitBox.snapshot(text((float)scale))
         .intersectsRay(vector(EYE).subtract(anchor), vector(MenuCameraGeometry.fromEye(cursor, EYE, scale)).subtract(anchor));
   }

   private static TextDisplay text(float scale) {
      var transform = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.6F * scale), new Quaternionf());
      return (TextDisplay)Proxy.newProxyInstance(TextDisplay.class.getClassLoader(), new Class[]{TextDisplay.class}, (proxy, method, arguments) ->
         switch (method.getName()) {
            case "getText" -> "Buy this";
            case "getTransformation" -> transform;
            case "getScoreboardTags" -> Set.of();
            default -> throw new UnsupportedOperationException(method.getName());
         });
   }

   private static Vector vector(Position position) {
      return new Vector(position.x(), position.y(), position.z());
   }

   private static Vector direction(Position position) {
      double depth = position.z() - EYE.z();
      return new Vector((position.x() - EYE.x()) / depth, (position.y() - EYE.y()) / depth, 1);
   }

   /** What the client gets, relative to the eye and in screen axes. */
   private static Vector received(Position declared) {
      Vector world = world(MenuCameraGeometry.fromEye(declared, EYE, SCALE));
      Vector rounded = new Vector(round(world.getX()), round(world.getY()), round(world.getZ()));
      Vector delta = rounded.subtract(world(EYE));
      return new Vector(delta.dot(FRAME.right()), delta.dot(FRAME.up()), delta.dot(FRAME.forward()));
   }

   private static Vector world(Position position) {
      return new Vector(FRAME.pose().x(), FRAME.pose().y(), FRAME.pose().z()).add(FRAME.right().multiply(position.x()))
         .add(FRAME.up().multiply(position.y())).add(FRAME.forward().multiply(position.z()));
   }

   private static double round(double value) {
      return Math.round(value / NETWORK_STEP) * NETWORK_STEP;
   }
}
