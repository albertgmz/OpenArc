package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.layout.AppearanceMotion;

class DisplayMotionTest {
   private static final Color BLUE = Color.fromARGB(200, 10, 20, 30);
   private static final Color GOLD = Color.fromARGB(220, 250, 200, 0);
   private final Map<String, Object> state = new HashMap<>();
   private final Set<String> tags = new HashSet<>();
   private final TreeMap<Long, List<Runnable>> scheduled = new TreeMap<>();
   private final List<Float> ratios = new ArrayList<>();
   private long now;
   private int interpolationStarts;
   private final DisplayMotion motion = new DisplayMotion(
      (display, ticks, step) -> scheduled.computeIfAbsent(now + ticks, at -> new ArrayList<>()).add(step), (id, ratio) -> ratios.add(ratio));

   @Test
   void aPanelGrowsFromItsCentreWhileItsColorAppears() {
      TextDisplay panel = panel();
      Vector3f centre = TextDisplayGeometry.backgroundCenter(panel.getTransformation());
      Vector3f size = new Vector3f(panel.getTransformation().getScale());
      AppearanceMotion appearance = new AppearanceMotion(0.9F, true, 4);

      motion.stage(panel, appearance);
      assertVector(centre, TextDisplayGeometry.backgroundCenter(panel.getTransformation()));
      assertVector(new Vector3f(size).mul(0.9F), panel.getTransformation().getScale());
      assertEquals(BLUE.setAlpha(0), panel.getBackgroundColor());

      motion.enter(panel, appearance, () -> BLUE);
      assertEquals(0, interpolationStarts, "the client must know the first size before it can grow");
      runTo(2);
      assertVector(size, panel.getTransformation().getScale());
      assertEquals(BLUE, panel.getBackgroundColor());
      assertEquals(4, state.get("InterpolationDuration"));
      assertEquals(1, interpolationStarts);
      assertTrue(scheduled.isEmpty(), "nothing keeps running");
   }

   @Test
   void aRefreshDoesNotRevealAPanelThatIsWaitingForItsTurn() {
      TextDisplay panel = panel();
      AppearanceMotion appearance = new AppearanceMotion(1, true, 4);
      motion.stage(panel, appearance);
      DisplayMotion.recolor(panel, GOLD, 0);
      assertEquals(0, panel.getBackgroundColor().getAlpha());
      motion.enter(panel, appearance, () -> GOLD);
      runTo(2);
      DisplayMotion.recolor(panel, BLUE, 0);
      assertEquals(BLUE, panel.getBackgroundColor());
   }

   /** The client interpolates opacity as a signed number: crossing from 127 to 128 would pass through invisible. */
   @Test
   void aTextFadesInWithoutPassingThroughInvisible() {
      TextDisplay text = text();
      AppearanceMotion appearance = new AppearanceMotion(0.9F, true, 6);
      motion.stage(text, appearance);
      motion.enter(text, appearance, () -> BLUE);
      List<String> steps = new ArrayList<>(List.of(opacity()));
      while (!scheduled.isEmpty()) {
         runTo(scheduled.firstKey());
         steps.add(opacity() + " in " + state.get("InterpolationDuration"));
      }
      assertEquals(List.of("26", "127 in 3", "128 in 0", "255 in 3"), steps);
      assertVector(new Vector3f(1), text.getTransformation().getScale());
   }

   @Test
   void anItemOnlyChangesItsSize() {
      ItemDisplay item = display(ItemDisplay.class);
      AppearanceMotion appearance = new AppearanceMotion(0.5F, true, 4);
      motion.stage(item, appearance);
      assertVector(new Vector3f(0.5F), item.getTransformation().getScale());
      motion.enter(item, appearance, () -> BLUE);
      runTo(2);
      assertVector(new Vector3f(1), item.getTransformation().getScale());
   }

   @Test
   void repeatedClicksDoNotKeepShrinkingAnElement() {
      TextDisplay panel = panel();
      Vector3f size = new Vector3f(panel.getTransformation().getScale());
      motion.press(panel, 0.97F, 3);
      motion.press(panel, 0.97F, 3);
      assertVector(new Vector3f(size).mul(0.97F), panel.getTransformation().getScale());
      runTo(3);
      assertVector(size, panel.getTransformation().getScale());
      assertEquals(1, ratios.stream().reduce(1F, (a, b) -> a * b), 1e-5, "the hover size follows every change");
      motion.press(panel, 0.97F, 3);
      assertVector(new Vector3f(size).mul(0.97F), panel.getTransformation().getScale());
   }

   @Test
   void anElementIsRemovedOnlyAfterItHasGoneAway() {
      TextDisplay panel = panel();
      List<Long> removed = new ArrayList<>();
      motion.exit(panel, new AppearanceMotion(0.9F, true, 3), () -> removed.add(now));
      assertEquals(0, panel.getBackgroundColor().getAlpha());
      assertEquals(1, interpolationStarts);
      runTo(2);
      assertEquals(List.of(), removed);
      runTo(10);
      assertEquals(1, removed.size());
      assertTrue(removed.get(0) >= 3 && removed.get(0) <= 4);
   }

   @Test
   void aTextThatLeavesWhileItEntersDoesNotAppearAgain() {
      TextDisplay text = text();
      AppearanceMotion appearance = new AppearanceMotion(0.9F, true, 6);
      motion.stage(text, appearance);
      motion.enter(text, appearance, () -> BLUE);
      runTo(3);
      motion.exit(text, new AppearanceMotion(0.9F, true, 3), () -> { });
      Vector3f leaving = new Vector3f(text.getTransformation().getScale());
      runTo(20);
      assertEquals("26", opacity(), "from below half, 128 is only reached through opaque");
      assertVector(leaving, text.getTransformation().getScale());
   }

   @Test
   void aPanelThatLeavesBeforeItEntersStaysInvisible() {
      TextDisplay panel = panel();
      AppearanceMotion appearance = new AppearanceMotion(0.9F, true, 4);
      motion.stage(panel, appearance);
      motion.enter(panel, appearance, () -> BLUE);
      motion.exit(panel, new AppearanceMotion(0.9F, true, 3), () -> { });
      runTo(20);
      assertEquals(0, panel.getBackgroundColor().getAlpha());
   }

   @Test
   void aTextFadesOutTowardsTheSameSideOfTheByte() {
      TextDisplay text = text();
      motion.exit(text, new AppearanceMotion(1, true, 3), () -> { });
      assertEquals("128", opacity());
   }

   @Test
   void aSmoothHoverStartsAnInterpolationAndAnInstantOneDoesNot() {
      TextDisplay panel = panel();
      DisplayMotion.recolor(panel, GOLD, 3);
      assertEquals(GOLD, panel.getBackgroundColor());
      assertEquals(3, state.get("InterpolationDuration"));
      assertEquals(1, interpolationStarts);
      DisplayMotion.recolor(panel, BLUE, 0);
      assertEquals(BLUE, panel.getBackgroundColor());
      assertEquals(1, interpolationStarts);
   }

   private String opacity() {
      return String.valueOf(Byte.toUnsignedInt((byte)state.get("TextOpacity")));
   }

   private void runTo(long tick) {
      while (!scheduled.isEmpty() && scheduled.firstKey() <= tick) {
         var due = scheduled.pollFirstEntry();
         now = due.getKey();
         due.getValue().forEach(Runnable::run);
      }
      now = tick;
   }

   private TextDisplay panel() {
      TextDisplay display = display(TextDisplay.class);
      tags.add(TextDisplayHitBox.PANEL_HITBOX_TAG);
      state.put("BackgroundColor", BLUE);
      Vector3f scale = new Vector3f(8, 4, 1);
      state.put("Transformation", new Transformation(new Vector3f(-0.1F, -0.5F, 0), new Quaternionf(), scale, new Quaternionf()));
      return display;
   }

   private TextDisplay text() {
      return display(TextDisplay.class);
   }

   private <T extends Display> T display(Class<T> type) {
      state.put("Transformation", new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1), new Quaternionf()));
      state.put("BackgroundColor", Color.fromARGB(0, 0, 0, 0));
      state.put("TextOpacity", (byte)-1);
      UUID id = UUID.randomUUID();
      return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, arguments) -> {
         String name = method.getName();
         switch (name) {
            case "getUniqueId": return id;
            case "getScoreboardTags": return tags;
            case "addScoreboardTag": return tags.add((String)arguments[0]);
            case "removeScoreboardTag": return tags.remove(arguments[0]);
            case "setInterpolationDelay": interpolationStarts++; return null;
            default:
               if (name.startsWith("set")) { state.put(name.substring(3), arguments[0]); return null; }
               if (state.containsKey(name.substring(3))) return state.get(name.substring(3));
               throw new UnsupportedOperationException(name);
         }
      }));
   }

   private static void assertVector(Vector3f expected, Vector3f actual) {
      assertTrue(expected.distance(actual) < 1e-4, expected + " but was " + actual);
   }
}
