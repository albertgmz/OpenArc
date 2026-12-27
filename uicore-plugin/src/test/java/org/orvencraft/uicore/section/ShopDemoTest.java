package org.orvencraft.uicore.section;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.layout.ElementHierarchy;
import org.orvencraft.uicore.layout.MenuLayout;
import org.orvencraft.uicore.position.DynamicPositionSpec.Position;

class ShopDemoTest {
   private static final double HALF_FIELD_OF_VIEW = Math.tan(Math.toRadians(35));
   private ConfigurationSection menu;
   private ConfigurationSection source;
   private final Map<String, MenuLayout> elements = new LinkedHashMap<>();

   @BeforeEach
   void loadShippedMenu() throws Exception {
      YamlConfiguration config = new YamlConfiguration();
      try (var stream = getClass().getResourceAsStream("/menu/demo_shop.yml")) {
         assertNotNull(stream);
         config.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
      }
      menu = config.getConfigurationSection("demo_shop");
      source = menu.getConfigurationSection("layout");
      for (String key : source.getKeys(false)) elements.put(key, parse(key, source.getConfigurationSection(key)));
      ElementHierarchy.validate(elements);
   }

   @Test
   void eachOfTheEightCardsShowsASpinningItemItsNameAndItsPrice() {
      List<MenuLayout> cards = cards();
      assertEquals(8, cards.size());
      for (MenuLayout card : cards) {
         assertFalse(card.getPanelBorder().isEmpty(), card.key);
         assertFalse(source.getStringList(card.key + ".command").isEmpty(), card.key);
         assertTrue(source.contains(card.key + ".hover-color") && source.contains(card.key + ".hover-border-color"), card.key);
         List<MenuLayout> children = elements.values().stream().filter(child -> child.interaction().parent().equals(card.key)).toList();
         assertEquals(3, children.size(), card.key);
         assertEquals(1, children.stream().filter(child -> child.isItemLayout() && child.isItemRotate()).count(), card.key);
         for (MenuLayout child : children) {
            assertFalse(child.interaction().pointerEvents(), child.key + " must leave the click to its card");
            assertTrue(position(child).z() < position(card).z(), child.key + " is in front of its card");
         }
      }
   }

   @Test
   void everyItemExists() {
      for (String key : source.getKeys(false)) {
         String material = source.getString(key + ".material");
         if (material != null) assertNotNull(Material.matchMaterial(material), key);
      }
   }

   @Test
   void cardsArriveOneAfterAnotherAndLeaveWithTheMenu() {
      assertEquals(8, cards().stream().map(MenuLayout::getEntranceAnimationDelay).distinct().count());
      for (MenuLayout element : elements.values()) assertTrue(element.getExitMotion().isVisible(), element.key);
      for (MenuLayout card : cards()) {
         assertTrue(card.getEntranceMotion().isVisible(), card.key);
         assertTrue(card.getPressedScale() < 1, card.key);
         assertTrue(card.getHoverRecolorTicks() > 0, card.key);
      }
   }

   @Test
   void eachTabSelectsItselfAndOnlyItself() {
      List<MenuLayout> tabs = elements.values().stream().filter(element -> element.key.startsWith("tab_")).toList();
      assertEquals(4, tabs.size());
      for (MenuLayout tab : tabs) {
         String id = tab.key.substring("tab_".length());
         assertEquals(List.of("[state] tab " + id), source.getStringList(tab.key + ".command"));
         Map<String, String> changes = tab.getClickElementStates();
         for (MenuLayout other : tabs) {
            for (String target : List.of(other.key, other.key.replace("tab_", "label_"))) {
               assertEquals(other == tab ? "on" : "off", changes.get(target), tab.key + " -> " + target);
               assertTrue(elements.get(target).hasElementState("on") && elements.get(target).hasElementState("off"), target);
            }
         }
      }
   }

   @Test
   void everyPanelFitsOnTheScreenWithinReachOfTheCursor() {
      assertEquals("eyes", menu.getString("camera-position.anchor"));
      for (MenuLayout panel : elements.values()) {
         if (!panel.isPanelLayout()) continue;
         Position at = position(panel);
         double halfHeight = at.z() * HALF_FIELD_OF_VIEW;
         assertTrue(Math.abs(at.y()) + panel.getPanelStyle().height() / 2 < halfHeight, panel.key);
         assertTrue(Math.abs(at.x()) + panel.getPanelStyle().width() / 2 < halfHeight * 16 / 9, panel.key);
      }
   }

   @Test
   void closingReturnsThePlayer() {
      assertTrue(source.getBoolean("close.stop-menu.enabled"));
      assertTrue(source.getBoolean("close.stop-menu.teleport.back-original"));
   }

   private List<MenuLayout> cards() {
      return elements.values().stream().filter(element -> element.key.startsWith("card_")).collect(Collectors.toList());
   }

   private Position position(MenuLayout element) {
      return ElementHierarchy.position(element, elements, layout -> new Position(layout.x, layout.y, layout.z));
   }

   private static MenuLayout parse(String key, ConfigurationSection source) {
      MenuLayout layout = new MenuLayout(key, source.getString("name", key), source.getStringList("command"),
         false, source.getDouble("x"), source.getDouble("y"), source.getDouble("z", 3.5),
         false, false, null, false, List.of(), 0.0F, 0.0F, 0.0F, "", false, "", "");
      layout.setOwnerMenuKey("demo_shop");
      layout.loadConfig(source);
      return layout;
   }
}
