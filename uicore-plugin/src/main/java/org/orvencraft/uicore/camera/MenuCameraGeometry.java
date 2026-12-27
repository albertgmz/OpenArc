package org.orvencraft.uicore.camera;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.orvencraft.uicore.position.DynamicPositionSpec.Position;

public final class MenuCameraGeometry {
   private static final double PIG_PASSENGER_HEIGHT = 0.86875;

   private MenuCameraGeometry() {}

   /** Keep the viewer's bounding box behind the camera, including at vertical camera pitches. */
   public static Location seatLocation(Location cameraBase) {
      double yaw = Math.toRadians(cameraBase.getYaw());
      return cameraBase.clone().add(new Vector(Math.sin(yaw), 0.0, -Math.cos(yaw)));
   }

   /** Where the pig used as a seat goes so that its rider keeps standing at the given feet location. */
   public static Location seatUnder(Location feet, double playerWidth) {
      // A player sits 0.6 blocks above their feet and is 0.6 wide, both multiplied by their scale.
      return feet.clone().subtract(0, PIG_PASSENGER_HEIGHT - playerWidth, 0);
   }

   /** Match the client view: the camera entity's eyes plus its client-only edge pan. */
   public static Location viewOrigin(LivingEntity camera, CameraEdgePan.Offset pan) {
      Location eye = camera.getEyeLocation();
      double yaw = Math.toRadians(eye.getYaw());
      Vector right = new Vector(-Math.cos(yaw), 0.0, -Math.sin(yaw));
      Vector up = eye.getDirection().getCrossProduct(right).multiply(-1.0).normalize();
      return eye.add(right.multiply(pan.right())).add(up.multiply(pan.up()));
   }

   /** The eyes of a camera entity in menu coordinates, which start at its feet and tilt with the view. */
   public static Position eye(double eyeHeight, float pitch) {
      double tilt = Math.toRadians(pitch);
      return new Position(0, eyeHeight * Math.cos(tilt), -eyeHeight * Math.sin(tilt));
   }

   /** Slides a point along its line of sight, so it is still seen at the same place. */
   public static Position fromEye(Position position, Position eye, double factor) {
      return factor == 1 ? position : new Position(eye.x() + (position.x() - eye.x()) * factor,
         eye.y() + (position.y() - eye.y()) * factor, eye.z() + (position.z() - eye.z()) * factor);
   }

}
