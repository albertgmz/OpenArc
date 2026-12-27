package org.orvencraft.uicore.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.api.model.UiElementModel;
import org.orvencraft.uicore.layout.MenuLayout;

class ItemElementTest {
   private static final byte[] POTION = {10, -1, 0, 127, -128, 62, 63};

   @Test
   void aWholeItemStackReachesTheElement() {
      MenuElementSpec spec = MenuElementSpec.builder("slot").item(stack(POTION)).build();
      assertTrue(spec.model().get("item-data") instanceof String, "it can be written to YAML");
      MenuLayout layout = load(spec.model());
      assertTrue(layout.isItemLayout());
      assertArrayEquals(POTION, layout.getItemData());
   }

   @Test
   void itWinsOverTheMaterialButNotOverTheOneOfTheCurrentState() {
      UiElementModel model = MenuElementSpec.builder("slot").item(stack(POTION)).set("material", "STONE")
         .set("states.empty.material", "BARRIER").build().model();
      MenuLayout empty = load(model);
      assertArrayEquals(POTION, empty.getItemData());
      assertNull(empty.resolveItemStack(null));
      assertEquals("BARRIER", empty.resolveItemMaterial(null));
   }

   @Test
   void anElementWithoutItKeepsItsMaterial() {
      MenuLayout layout = load(UiElementModel.of(Map.of("type", "item", "material", "STONE")));
      assertNull(layout.getItemData());
      assertNull(layout.resolveItemStack(null));
   }

   @Test
   void rejectsWhatIsNotAnItem() {
      assertThrows(IllegalArgumentException.class, () -> MenuElementSpec.builder("slot").item(null));
      assertThrows(IllegalArgumentException.class, () -> MenuElementSpec.builder("slot").item(stack(null)));
      var error = assertThrows(IllegalArgumentException.class, () -> load(UiElementModel.of(Map.of("type", "item", "item-data", "not base64!"))));
      assertTrue(error.getMessage().contains("backpack:slot.item-data"), error.getMessage());
   }

   private static MenuLayout load(UiElementModel model) {
      MenuLayout layout = new MenuLayout("slot", "", List.of(), false, 0, 0, 0, false, false, null, false, List.of(), 0, 0, 0, "", false, "");
      layout.setOwnerMenuKey("backpack");
      layout.loadConfig(ConfigurationCopy.configuration(model.properties()));
      return layout;
   }

   /** Stands for a real stack, which only a running server can serialize. */
   private static ItemStack stack(byte[] content) {
      return new ItemStack() {
         @Override public boolean isEmpty() { return content == null; }
         @Override public byte[] serializeAsBytes() { return content; }
      };
   }
}
