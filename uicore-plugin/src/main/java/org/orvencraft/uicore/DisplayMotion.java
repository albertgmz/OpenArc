package org.orvencraft.uicore;

import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.orvencraft.uicore.layout.AppearanceMotion;

/** Short changes of size, color and opacity. The client draws the steps in between, so each change is sent once. */
final class DisplayMotion {
   interface Later {
      void run(Display display, long ticks, Runnable step);
   }

   private static final String STAGED_TAG = "uicore_staged", PRESSED_TAG = "uicore_pressed", LEAVING_TAG = "uicore_leaving";
   /** The client has to draw a new display once before it can interpolate from there. */
   private static final int SPAWN_TICKS = 2, PRESS_TICKS = 1, RELEASE_TICKS = 2;
   /** Opacity is a byte that the client interpolates as a signed number, so a fade must not run across 127 and 128. */
   private static final byte FAINT = 26, BELOW_HALF = 127, ABOVE_HALF = -128, OPAQUE = -1;

   private final Later later;
   private final BiConsumer<UUID, Float> resized;

   DisplayMotion(Later later, BiConsumer<UUID, Float> resized) {
      this.later = later;
      this.resized = resized;
   }

   /** Leaves a display that is still hidden at the first step of its entrance. */
   void stage(Display display, AppearanceMotion motion) {
      this.resize(display, motion.scale());
      if (!motion.fade() || !(display instanceof TextDisplay text)) return;
      if (isPanel(text)) {
         text.setBackgroundColor(text.getBackgroundColor().setAlpha(0));
         text.addScoreboardTag(STAGED_TAG);
      } else {
         text.setTextOpacity(FAINT);
      }
   }

   /** Call it when the staged display is shown. */
   void enter(Display display, AppearanceMotion motion, Supplier<Color> background) {
      if (motion.fade() && display instanceof TextDisplay text && !isPanel(text)) {
         this.fadeInText(text, motion);
         return;
      }
      this.unlessLeaving(display, SPAWN_TICKS, () -> {
         interpolate(display, motion.duration());
         this.resize(display, 1 / motion.scale());
         if (display instanceof TextDisplay panel && panel.removeScoreboardTag(STAGED_TAG)) panel.setBackgroundColor(background.get());
      });
   }

   private void fadeInText(TextDisplay text, AppearanceMotion motion) {
      int firstHalf = Math.max(1, motion.duration() / 2);
      this.unlessLeaving(text, SPAWN_TICKS, () -> {
         interpolate(text, firstHalf);
         this.resize(text, 1 / motion.scale());
         text.setTextOpacity(BELOW_HALF);
      });
      this.unlessLeaving(text, SPAWN_TICKS + firstHalf, () -> {
         interpolate(text, 0);
         text.setTextOpacity(ABOVE_HALF);
      });
      this.unlessLeaving(text, SPAWN_TICKS + firstHalf + 1, () -> {
         interpolate(text, Math.max(1, motion.duration() - firstHalf));
         text.setTextOpacity(OPAQUE);
      });
   }

   private void unlessLeaving(Display display, long ticks, Runnable step) {
      this.later.run(display, ticks, () -> {
         if (!display.getScoreboardTags().contains(LEAVING_TAG)) step.run();
      });
   }

   void press(Display display, float scale, int ticks) {
      if (!display.addScoreboardTag(PRESSED_TAG)) return;
      interpolate(display, PRESS_TICKS);
      this.resize(display, scale);
      this.later.run(display, ticks, () -> {
         interpolate(display, RELEASE_TICKS);
         this.resize(display, 1 / scale);
         display.removeScoreboardTag(PRESSED_TAG);
      });
   }

   void exit(Display display, AppearanceMotion motion, Runnable end) {
      display.addScoreboardTag(LEAVING_TAG);
      interpolate(display, motion.duration());
      this.resize(display, motion.scale());
      if (motion.fade() && display instanceof TextDisplay text) {
         if (isPanel(text)) text.setBackgroundColor(text.getBackgroundColor().setAlpha(0));
         else text.setTextOpacity(text.getTextOpacity() >= 0 ? FAINT : ABOVE_HALF);
      }
      this.later.run(display, motion.duration(), end);
   }

   /** A panel that waits for its entrance stays invisible; it takes its current color when it enters. */
   static void recolor(TextDisplay display, Color color, int ticks) {
      if (display.getScoreboardTags().contains(STAGED_TAG)) return;
      if (ticks > 0) interpolate(display, ticks);
      display.setBackgroundColor(color);
   }

   void resize(Display display, float ratio) {
      display.setTransformation(TextDisplayGeometry.resize(display.getTransformation(), ratio));
      this.resized.accept(display.getUniqueId(), ratio);
   }

   private static boolean isPanel(TextDisplay display) {
      return display.getScoreboardTags().contains(TextDisplayHitBox.PANEL_HITBOX_TAG);
   }

   /** The client starts from what it is drawing now and reaches the values sent in the same tick; 0 applies them at once. */
   private static void interpolate(Display display, int ticks) {
      display.setInterpolationDuration(ticks);
      display.setInterpolationDelay(0);
   }
}
