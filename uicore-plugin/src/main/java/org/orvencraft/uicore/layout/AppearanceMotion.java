package org.orvencraft.uicore.layout;

import org.bukkit.configuration.ConfigurationSection;

/** How an element grows and fades while it appears or goes away. */
public record AppearanceMotion(float scale, boolean fade, int duration) {
   public static final AppearanceMotion NONE = new AppearanceMotion(1, false, 0);
   private static final double MIN_SCALE = 0.05, MAX_SCALE = 5;

   static AppearanceMotion from(ConfigurationSection config, String path, int duration) {
      if (!config.getBoolean("enabled", true)) return NONE;
      if (config.contains("fade") && !config.isBoolean("fade")) throw new IllegalArgumentException(path + ".fade must be true or false");
      return new AppearanceMotion(scale(config, path), config.getBoolean("fade"), duration);
   }

   /** Size relative to the normal one; 1 when it is not given. */
   static float scale(ConfigurationSection config, String path) {
      if (!config.contains("scale")) return 1;
      double scale = config.get("scale") instanceof Number number ? number.doubleValue() : Double.NaN;
      if (!(scale >= MIN_SCALE && scale <= MAX_SCALE)) throw new IllegalArgumentException(path + ".scale must be a number from " + MIN_SCALE + " to " + MAX_SCALE);
      return (float)scale;
   }

   public boolean isVisible() {
      return this.scale != 1 || this.fade;
   }
}
