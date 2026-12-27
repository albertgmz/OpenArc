package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.TextDisplay.TextAlignment;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.orvencraft.uicore.layout.MenuLayout;

class TextWrapTest {
   private int lineWidth;
   private TextAlignment alignment;

   @Test
   void textKeepsTheVanillaWidthAndAlignmentByDefault() throws Exception {
      MenuDisplayStyle.applyText(display(), layout("name: Hi"), Color.fromARGB(0));
      assertEquals(200, lineWidth);
      assertEquals(TextAlignment.CENTER, alignment);
   }

   @ParameterizedTest
   @CsvSource({"left, LEFT", "center, CENTER", "RIGHT, RIGHT"})
   void configuredWidthAndAlignmentReachTheDisplay(String value, TextAlignment expected) throws Exception {
      MenuDisplayStyle.applyText(display(), layout("line-width: 420\ntext-alignment: " + value), Color.fromARGB(0));
      assertEquals(420, lineWidth);
      assertEquals(expected, alignment);
   }

   /** The path that updates a display already on screen when its element is replaced. */
   @Test
   void anExistingDisplayTakesTheNewValues() throws Exception {
      MenuDisplayStyle.wrapText(display(), layout("line-width: 90\ntext-alignment: left"));
      assertEquals(90, lineWidth);
      assertEquals(TextAlignment.LEFT, alignment);
   }

   @ParameterizedTest
   @ValueSource(strings = {
      "line-width: 0", "line-width: -20", "line-width: 1.5", "line-width: wide", "line-width: 99999999999",
      "text-alignment: justify", "text-alignment: ''", "text-alignment: 3"
   })
   void rejectsBadValuesNamingTheElement(String yaml) {
      var error = assertThrows(IllegalArgumentException.class, () -> layout(yaml));
      assertTrue(error.getMessage().contains("menu:text." + yaml.substring(0, yaml.indexOf(':'))), error.getMessage());
   }

   private static MenuLayout layout(String yaml) throws Exception {
      YamlConfiguration config = new YamlConfiguration();
      config.loadFromString(yaml);
      MenuLayout layout = new MenuLayout("text", "text", List.of(), false, 0, 0, 3.5, false, false, null, false, List.of(),
         0, 0, 0, "", false, "", "");
      layout.setOwnerMenuKey("menu");
      layout.loadConfig(config);
      return layout;
   }

   private TextDisplay display() {
      return (TextDisplay)java.lang.reflect.Proxy.newProxyInstance(TextDisplay.class.getClassLoader(), new Class<?>[]{TextDisplay.class},
         (proxy, method, args) -> switch (method.getName()) {
            case "setLineWidth" -> { lineWidth = (int)args[0]; yield null; }
            case "setAlignment" -> { alignment = (TextAlignment)args[0]; yield null; }
            case "getTransformation" -> new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1), new Quaternionf());
            case "getScoreboardTags" -> new HashSet<String>();
            case "setBrightness", "setBackgroundColor", "setTransformation" -> null;
            default -> throw new UnsupportedOperationException(method.getName());
         });
   }
}
