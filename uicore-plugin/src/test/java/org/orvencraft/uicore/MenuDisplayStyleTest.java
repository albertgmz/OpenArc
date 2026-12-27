package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Color;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.layout.MenuLayout;

class MenuDisplayStyleTest {
   private final Set<String> tags = new HashSet<>();
   private Transformation transform = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1), new Quaternionf());
   private Display.Brightness brightness;
   private Color background;

   @Test
   void textKeepsItsUniformSizeAndGetsFullBrightnessByDefault() throws Exception {
      MenuDisplayStyle.applyText(display(), layout("text-size: 0.4"), Color.fromARGB(0));
      assertEquals(new Display.Brightness(15, 15), brightness);
      assertEquals(Color.fromARGB(0), background);
      assertEquals(new Vector3f(0.4F), transform.getScale());
      assertEquals(new Vector3f(), transform.getTranslation());
   }

   @Test
   void brightnessStaysBetweenZeroAndFifteen() throws Exception {
      assertEquals(15, layout("type: item, material: DIAMOND").getBrightness());
      assertEquals(0, layout("brightness: 0").getBrightness());
      assertEquals(7, layout("brightness: 7").getBrightness());
      assertEquals(0, layout("brightness: -3").getBrightness());
      assertEquals(15, layout("brightness: 99").getBrightness());
      assertEquals(15, layout("brightness: bright").getBrightness());
      MenuDisplayStyle.applyText(display(), layout("brightness: 7"), Color.fromARGB(0));
      assertEquals(new Display.Brightness(7, 7), brightness);
   }

   @Test
   void panelGetsItsSizeAndBackground() throws Exception {
      MenuDisplayStyle.applyText(display(), layout("type: panel, width: 2, height: 1, color: '#80112233'"), Color.fromARGB(0x80112233));
      assertEquals(Color.fromARGB(0x80112233), background);
      assertEquals(new Vector3f(16, 4, 1), transform.getScale());
   }

   @Test
   void panelHitboxEndsAtItsEdges() throws Exception {
      TextDisplay display = panel("width: 2, height: 1");
      assertTrue(hits(display, 0, 0));
      assertTrue(hits(display, 0.99, 0.49));
      assertTrue(hits(display, -0.99, -0.49));
      assertFalse(hits(display, 1.03, 0));
      assertFalse(hits(display, 0, -0.53));
   }

   @Test
   void panelHitboxFollowsZoomAndCustomSize() throws Exception {
      TextDisplay display = panel("width: 2, height: 1, hitbox: {width: 1, height: 0.5}");
      assertTrue(hits(display, 0.49, 0.24));
      assertFalse(hits(display, 0.55, 0));
      transform = new Transformation(new Vector3f(transform.getTranslation()).mul(2), transform.getLeftRotation(),
         new Vector3f(transform.getScale()).mul(2), transform.getRightRotation());
      assertTrue(hits(display, 0.99, 0.49));
      assertFalse(hits(display, 1.05, 0));
   }

   private TextDisplay panel(String fields) throws Exception {
      MenuLayout layout = layout("type: panel, color: '#112233', " + fields);
      tags.add(String.format(java.util.Locale.US, "uicore_hitbox:%.3f:%.3f:%.3f",
         layout.getHitboxWidth(), layout.getHitboxHeight(), layout.getHitboxDepth()));
      TextDisplay display = display();
      MenuDisplayStyle.applyText(display, layout, Color.WHITE);
      return display;
   }

   private static boolean hits(TextDisplay display, double x, double y) {
      return TextDisplayHitBox.snapshot(display).intersectsRay(new Vector(x, y, -3), new Vector(x, y, -1));
   }

   private static MenuLayout layout(String fields) throws Exception {
      YamlConfiguration config = new YamlConfiguration();
      config.loadFromString("element: {" + fields + "}");
      MenuLayout layout = new MenuLayout("element", "element", List.of(), false, 0, 0, 3.5, false, false, null, false, List.of(),
         0, 0, 0, "", false, "", "");
      layout.loadConfig(config.getConfigurationSection("element"));
      return layout;
   }

   private TextDisplay display() {
      return (TextDisplay)java.lang.reflect.Proxy.newProxyInstance(TextDisplay.class.getClassLoader(), new Class<?>[]{TextDisplay.class},
         (proxy, method, args) -> switch (method.getName()) {
            case "setBrightness" -> { brightness = (Display.Brightness)args[0]; yield null; }
            case "setBackgroundColor" -> { background = (Color)args[0]; yield null; }
            case "setTransformation" -> { transform = (Transformation)args[0]; yield null; }
            case "getTransformation" -> transform;
            case "addScoreboardTag" -> tags.add((String)args[0]);
            case "getScoreboardTags" -> tags;
            case "getText" -> " ";
            case "setLineWidth", "setAlignment" -> null;
            default -> throw new UnsupportedOperationException(method.getName());
         });
   }
}
