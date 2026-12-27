package org.orvencraft.uicore;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;

/** Where the displays that are still sliding in will stop, so that a layer that changes meanwhile is not undone. */
final class EntranceTargets {
   private final Map<UUID, Location> targets = new ConcurrentHashMap<>();

   /** The returned place follows later changes until the entrance ends. */
   Location begin(UUID display, Location target) {
      Location end = target.clone();
      this.targets.put(display, end);
      return end;
   }

   void end(UUID display) {
      this.targets.remove(display);
   }

   /** The place for a display now that it belongs at another one: a sliding display keeps its distance to the end. */
   Location redirect(UUID display, Location current, Location target) {
      Location end = this.targets.get(display);
      if (end == null) return target;
      Location moved = current.clone().add(target.toVector().subtract(end.toVector()));
      end.set(target.getX(), target.getY(), target.getZ());
      return moved;
   }
}
