package org.orvencraft.uicore.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PanelLayoutTest {
   private static final String CARD = "type: panel\nwidth: 0.8\nheight: 0.7\ncolor: '#23263A'\n";
   private static final Color CARD_COLOR = Color.fromARGB(0xFF23263A);

   @Test
   void readsSizeAndColorWithAndWithoutAlpha() throws Exception {
      MenuLayout panel = load(CARD);
      assertTrue(panel.isPanelLayout());
      assertFalse(panel.isItemLayout());
      assertEquals(0.8, panel.getPanelStyle().width());
      assertEquals(0.7, panel.getPanelStyle().height());
      assertEquals(CARD_COLOR, panel.resolveBackgroundColor(null, false));
      assertEquals(Color.fromARGB(0x803F5D55),
         load("type: panel\nwidth: 1\nheight: 1\ncolor: '#803F5D55'\n").resolveBackgroundColor(null, false));
   }

   @Test
   void textStaysWithoutBackground() throws Exception {
      MenuLayout text = load("name: Hi\ncolor: nonsense\n");
      assertFalse(text.isPanelLayout());
      assertEquals(Color.fromARGB(0), text.resolveBackgroundColor(null, true));
      assertFalse(text.hasCustomHitbox());
   }

   @ParameterizedTest
   @ValueSource(strings = {
      "height: 1\ncolor: '#112233'", "width: 0\nheight: 1\ncolor: '#112233'", "width: -1\nheight: 1\ncolor: '#112233'",
      "width: wide\nheight: 1\ncolor: '#112233'", "width: 500\nheight: 1\ncolor: '#112233'", "width: .nan\nheight: 1\ncolor: '#112233'",
      "width: 1\nheight: 1", "width: 1\nheight: 1\ncolor: #112233", "width: 1\nheight: 1\ncolor: red",
      "width: 1\nheight: 1\ncolor: '#12345'", "width: 1\nheight: 1\ncolor: '#112233'\nborder: '#FFFFFF'",
      "width: 1\nheight: 1\ncolor: '#112233'\nborder: {color: '#FFFFFF', thickness: 0}",
      "width: 1\nheight: 1\ncolor: '#112233'\nborder: {color: white}",
      "width: 1\nheight: 1\ncolor: '#112233'\nstates: {active: {color: green}}",
      "width: 1\nheight: 1\ncolor: '#112233'\nhover-color: '#GG2233'",
      "width: 1\nheight: 1\ncolor: '#112233'\nhover-border-color: white"
   })
   void rejectsBadValuesNamingTheElement(String yaml) {
      var error = assertThrows(IllegalArgumentException.class, () -> load("type: panel\n" + yaml));
      assertTrue(error.getMessage().contains("menu:card"), error.getMessage());
   }

   @Test
   void hitboxDefaultsToThePanelAndCanBeOverridden() throws Exception {
      MenuLayout panel = load(CARD);
      assertTrue(panel.hasCustomHitbox());
      assertEquals(0.8, panel.getHitboxWidth());
      assertEquals(0.7, panel.getHitboxHeight());
      MenuLayout wide = load(CARD + "hitbox: {width: 1.5}\n");
      assertEquals(1.5, wide.getHitboxWidth());
      assertEquals(0.7, wide.getHitboxHeight());
   }

   @Test
   void panelTextIsAlwaysOneSpaceSoItsSizeHolds() throws Exception {
      MenuLayout panel = load(CARD + "name: Long name\nstyle: {text: Other}\ntypewriter: {enabled: true}\n");
      assertEquals(Component.space(), panel.renderStyledComponent(null, "Long name", true, true, null));
      assertFalse(panel.isTypewriterEnabled());
   }

   @Test
   void hoverColorsReplaceTheRestingOnes() throws Exception {
      MenuLayout panel = load(CARD + "hover-color: '#803F5D55'\nborder: {color: '#FFFFFF'}\nhover-border-color: '#AFF0A8'\n");
      assertEquals(CARD_COLOR, panel.resolveBackgroundColor(null, false));
      assertEquals(Color.fromARGB(0x803F5D55), panel.resolveBackgroundColor(null, true));
      for (MenuLayout part : panel.getPanelBorder()) {
         assertEquals(Color.fromARGB(0xFFFFFFFF), part.resolveBackgroundColor(null, false));
         assertEquals(Color.fromARGB(0xFFAFF0A8), part.resolveBackgroundColor(null, true));
      }
   }

   @Test
   void panelWithoutHoverColorsKeepsItsOwn() throws Exception {
      MenuLayout panel = load(CARD + "border: {color: '#FFFFFF'}\n");
      assertEquals(CARD_COLOR, panel.resolveBackgroundColor(null, true));
      assertEquals(Color.fromARGB(0xFFFFFFFF), panel.getPanelBorder().get(0).resolveBackgroundColor(null, true));
   }

   @Test
   void hoverBorderAloneIsInvisibleUntilHovered() throws Exception {
      for (String border : List.of("", "border: {thickness: 0.03}\n")) {
         MenuLayout panel = load(CARD + border + "hover-border-color: '#AFF0A8'\n");
         assertEquals(4, panel.getPanelBorder().size());
         assertEquals(0, panel.getPanelBorder().get(0).resolveBackgroundColor(null, false).getAlpha());
         assertEquals(Color.fromARGB(0xFFAFF0A8), panel.getPanelBorder().get(0).resolveBackgroundColor(null, true));
      }
   }

   @Test
   void hoverColorWinsOverTheStateColor() throws Exception {
      MenuLayout tab = load(CARD + "hover-color: '#112233'\nstates: {active: {color: '#AFF0A8'}}\n");
      assertEquals(Color.fromARGB(0xFFAFF0A8), tab.resolveBackgroundColor(null, false));
      assertEquals(Color.fromARGB(0xFF112233), tab.resolveBackgroundColor(null, true));
   }

   @Test
   void statesChangeTheColorAndVisibility() throws Exception {
      MenuLayout tab = load(CARD + "initial-state: active\nstates:\n  idle: {visible: true}\n  active: {color: '#AFF0A8'}\n");
      assertEquals(Color.fromARGB(0xFFAFF0A8), tab.resolveBackgroundColor(null, false));
      MenuLayout hidden = load(CARD + "states:\n  hidden: {visible: false}\n");
      assertFalse(hidden.isVisible(null));
      assertEquals(CARD_COLOR, hidden.resolveBackgroundColor(null, false));
   }

   @Test
   void borderSurroundsThePanelWithoutOverlapping() throws Exception {
      List<MenuLayout> border = load(CARD + "border: {color: '#80FFFFFF', thickness: 0.1}\n").getPanelBorder();
      assertEquals(4, border.size());
      double area = 0;
      for (MenuLayout part : border) {
         PanelStyle style = part.getPanelStyle();
         area += style.width() * style.height();
         assertTrue(Math.abs(style.offsetX()) >= 0.4 + style.width() / 2 - 1e-9
            || Math.abs(style.offsetY()) >= 0.35 + style.height() / 2 - 1e-9, part.key);
         assertEquals(Color.fromARGB(0x80FFFFFF), part.resolveBackgroundColor(null, false));
      }
      assertEquals(1.0 * 0.9 - 0.8 * 0.7, area, 1e-9);
      assertTrue(load(CARD).getPanelBorder().isEmpty());
   }

   @Test
   void borderFollowsItsPanelAndIgnoresThePointer() throws Exception {
      MenuLayout panel = load(CARD + """
         parent: window
         brightness: 4
         entrance-animation: {from: left, duration: 12}
         command: ['[player] help']
         border: {color: '#FFFFFF'}
         """);
      assertSame(panel, panel.panelOwner());
      assertEquals(4, panel.getPanelBorder().size());
      for (MenuLayout part : panel.getPanelBorder()) {
         assertSame(panel, part.panelOwner());
         assertEquals("window", part.interaction().parent());
         assertFalse(part.interaction().pointerEvents());
         assertEquals(4, part.getBrightness());
         assertEquals("left", part.getEntranceAnimationFrom());
         assertEquals(12, part.getEntranceAnimationDuration());
         assertTrue(part.getCommands().isEmpty());
      }
   }

   private static MenuLayout load(String yaml) throws Exception {
      YamlConfiguration config = new YamlConfiguration();
      config.loadFromString(yaml);
      MenuLayout layout = new MenuLayout("card", config.getString("name", "card"), config.getStringList("command"), false,
         0, 0, 3.5, false, false, null, false, List.of(), 0, 0, 0, "", false, "", "");
      layout.setOwnerMenuKey("menu");
      layout.loadConfig(config);
      return layout;
   }
}
