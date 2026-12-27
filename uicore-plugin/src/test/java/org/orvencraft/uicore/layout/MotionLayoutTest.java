package org.orvencraft.uicore.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MotionLayoutTest {
   private static final String CARD = "type: panel\nwidth: 1\nheight: 1\ncolor: '#112233'\nborder: {color: '#FFFFFF', thickness: 0.02}\n";

   @Test
   void anElementCanGrowAndFadeInWhereItIs() throws Exception {
      MenuLayout card = load(CARD + "entrance-animation: {scale: 0.9, fade: true, duration: 5, delay: 3}\n");
      assertTrue(card.isEntranceAnimationEnabled());
      assertEquals(new AppearanceMotion(0.9F, true, 5), card.getEntranceMotion());
      assertEquals(3, card.getEntranceAnimationDelay());
      assertEquals(0, card.getEntranceAnimationDistance(), "it does not travel unless a distance is given");
      assertFalse(card.getPanelBorder().isEmpty());
      for (MenuLayout piece : card.getPanelBorder()) assertEquals(card.getEntranceMotion(), piece.getEntranceMotion());
   }

   @Test
   void growingAndTravellingCanBeCombined() throws Exception {
      assertEquals(0.5, load("entrance-animation: {scale: 0.9, distance: 0.5}").getEntranceAnimationDistance());
   }

   @Test
   void existingEntrancesOnlyTravel() throws Exception {
      MenuLayout text = load("entrance-animation: {from: left}");
      assertEquals(1, text.getEntranceAnimationDistance());
      assertFalse(text.getEntranceMotion().isVisible());
      assertFalse(load("name: Hi").getEntranceMotion().isVisible());
      assertFalse(load("entrance-animation: {enabled: false, scale: 0.9}").isEntranceAnimationEnabled());
   }

   @Test
   void floatingTextKeepsItsOwnSize() throws Exception {
      assertFalse(load("floating-animation: {enabled: true}\nentrance-animation: {scale: 0.9, fade: true}").getEntranceMotion().isVisible());
   }

   @Test
   void anElementCanLeaveWhenTheMenuCloses() throws Exception {
      MenuLayout card = load(CARD + "exit-animation: {scale: 0.9, fade: true}\n");
      assertEquals(new AppearanceMotion(0.9F, true, 3), card.getExitMotion());
      for (MenuLayout piece : card.getPanelBorder()) assertEquals(card.getExitMotion(), piece.getExitMotion());
      assertEquals(6, load("exit-animation: {fade: true, duration: 6}").getExitMotion().duration());
      assertFalse(load(CARD).getExitMotion().isVisible());
   }

   @Test
   void aClickCanShrinkAnElementWithoutATextStyle() throws Exception {
      MenuLayout card = load(CARD + "pressed-style: {scale: 0.97}\n");
      assertEquals(0.97F, card.getPressedScale());
      assertFalse(card.hasPressedStyle());
      assertEquals(1, load(CARD).getPressedScale());
   }

   @Test
   void aPanelUsesTheSameHoverTransitionAsAText() throws Exception {
      assertEquals(3, load(CARD + "hover-color: '#445566'\nhover-style: {transition: {type: smooth, duration: 3}}\n").getHoverRecolorTicks());
      assertEquals(0, load(CARD + "hover-color: '#445566'\n").getHoverRecolorTicks());
   }

   @ParameterizedTest
   @ValueSource(strings = {
      "entrance-animation: {scale: 0}", "entrance-animation: {scale: small}", "entrance-animation: {scale: .nan}", "entrance-animation: {scale: 6}",
      "entrance-animation: {fade: 3}", "exit-animation: {scale: -1}", "exit-animation: {fade: true, duration: 0}",
      "exit-animation: {fade: true, duration: 21}", "exit-animation: {fade: true, duration: long}", "pressed-style: {scale: 0}"
   })
   void rejectsBadValuesNamingTheField(String yaml) {
      var error = assertThrows(IllegalArgumentException.class, () -> load(yaml));
      assertTrue(error.getMessage().contains("menu:card." + yaml.substring(0, yaml.indexOf(':'))), error.getMessage());
   }

   private static MenuLayout load(String yaml) throws Exception {
      YamlConfiguration config = new YamlConfiguration();
      config.loadFromString(yaml);
      MenuLayout layout = new MenuLayout("card", "", List.of(), false, 0, 0, 0, false, false, null, false, List.of(), 0, 0, 0, "", false, "");
      layout.setOwnerMenuKey("menu");
      layout.loadConfig(config);
      return layout;
   }
}
