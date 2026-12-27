package org.orvencraft.uicore.layout;

import java.util.List;
import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** A flat rectangle measured in blocks. The offset places a border piece relative to the center of its panel. */
public record PanelStyle(double width, double height, double offsetX, double offsetY, Color color, Color hoverColor) {
   static final Color TRANSPARENT = Color.fromARGB(0, 0, 0, 0);
   private static final double DEFAULT_BORDER_THICKNESS = 0.02;
   private static final double MAX_SIZE = 128;

   static PanelStyle from(ConfigurationSection config, String path) {
      return new PanelStyle(size(config, "width", path), size(config, "height", path), 0, 0, color(config, "color", path), optionalColor(config, "hover-color", path));
   }

   /** Four strips around the panel, so a translucent panel does not show the border behind it. */
   List<PanelStyle> border(ConfigurationSection config, String path) {
      Color hover = optionalColor(config, "hover-border-color", path);
      if (!config.contains("border") && hover == null) return List.of();
      ConfigurationSection border = config.contains("border") ? config.getConfigurationSection("border") : new YamlConfiguration();
      if (border == null) throw new IllegalArgumentException(path + ".border must be a map with color and thickness");
      double thickness = border.contains("thickness") ? size(border, "thickness", path + ".border") : DEFAULT_BORDER_THICKNESS;
      Color line = hover != null && !border.contains("color") ? TRANSPARENT : color(border, "color", path + ".border");
      double x = (this.width + thickness) / 2, y = (this.height + thickness) / 2, outerWidth = this.width + 2 * thickness;
      return List.of(
         new PanelStyle(outerWidth, thickness, 0, y, line, hover),
         new PanelStyle(outerWidth, thickness, 0, -y, line, hover),
         new PanelStyle(thickness, this.height, -x, 0, line, hover),
         new PanelStyle(thickness, this.height, x, 0, line, hover)
      );
   }

   private static Color optionalColor(ConfigurationSection config, String key, String path) {
      return config.contains(key) ? color(config, key, path) : null;
   }

   static Color color(ConfigurationSection config, String key, String path) {
      String value = config.getString(key, "").trim();
      if (!value.matches("#([0-9a-fA-F]{2})?[0-9a-fA-F]{6}"))
         throw new IllegalArgumentException(path + "." + key + " must be a quoted \"#RRGGBB\" or \"#AARRGGBB\" color");
      long argb = Long.parseLong(value.substring(1), 16);
      return Color.fromARGB((int)(value.length() == 7 ? argb | 0xFF000000L : argb));
   }

   private static double size(ConfigurationSection config, String key, String path) {
      if (!(config.get(key) instanceof Number number) || !(number.doubleValue() > 0) || number.doubleValue() > MAX_SIZE)
         throw new IllegalArgumentException(path + "." + key + " must be a number of blocks above 0 and up to " + (int)MAX_SIZE);
      return number.doubleValue();
   }
}
