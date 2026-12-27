package org.orvencraft.uicore.camera;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.injector.ChannelInjector;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.NettyManager;
import com.github.retrooper.packetevents.protocol.attribute.Attributes;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.type.EntityType;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.orvencraft.uicore.cutscene.model.CameraPose;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class MenuCameraEntityTest {
   private static final double EYE_HEIGHT = 0.13 * 0.0625;
   private static final CameraPose POSE = new CameraPose("world", 30.5, 80.25, -40.5, 90, 25);
   private static final Vector3i BLOCK = new Vector3i(30, 80, -41);
   private static final UUID VIEWER = UUID.randomUUID();
   private static PacketEventsAPI<?> previousApi;
   private static ServerVersion version;

   private final List<List<PacketWrapper<?>>> sent = new ArrayList<>();
   private final List<Vector3i> restored = new ArrayList<>();

   @BeforeAll static void protocolVersion() {
      previousApi = PacketEvents.getAPI();
      PacketEvents.setAPI(new PacketEventsAPI<Object>() {
         public boolean isLoaded() { return true; }
         public void init() { }
         public boolean isInitialized() { return true; }
         public boolean isTerminated() { return false; }
         public Object getPlugin() { return null; }
         public ServerManager getServerManager() { return () -> version; }
         public ProtocolManager getProtocolManager() { return null; }
         public PlayerManager getPlayerManager() { return null; }
         public NettyManager getNettyManager() { return null; }
         public ChannelInjector getInjector() { return null; }
      });
   }
   @AfterAll static void restoreProtocol() { PacketEvents.setAPI(previousApi); }
   @BeforeEach void currentVersion() { version = ServerVersion.V_26_1_2; }

   @Test void theCameraIsASilentGlidingMobThatNobodySees() {
      view().open(POSE);
      assertEquals(EntityTypes.SILVERFISH, cameraSpawn(sent.get(0)).getEntityType());
      Map<Integer, Object> data = packets(sent.get(0), WrapperPlayServerEntityMetadata.class).stream()
         .filter(packet -> packet.getEntityId() == cameraId()).findFirst().orElseThrow()
         .getEntityMetadata().stream().collect(Collectors.toMap(EntityData::getIndex, EntityData::getValue));
      assertEquals(Map.of(0, (byte)(0x20 | 0x80), 4, true, 5, true, 15, (byte)1), data,
         "Invisible and gliding, silent, no gravity, no AI");
   }

   @Test void theCameraIsTooSmallToEnterTheViewAndKeepsNoThirdPersonDistance() {
      view().open(POSE);
      assertEquals(Map.of(Attributes.SCALE, 0.0625, Attributes.CAMERA_DISTANCE, 0.0), cameraAttributes());
   }

   @Test void versionsWithoutCameraDistanceOnlyReceiveTheScale() {
      version = ServerVersion.V_1_21_1;
      view().open(POSE);
      assertEquals(Map.of(Attributes.SCALE, 0.0625), cameraAttributes());
   }

   @Test void theEyesOfTheCameraStayOnTheRequestedPose() {
      var view = view();
      view.open(POSE);
      assertEquals(POSE.y(), cameraSpawn(sent.get(0)).getPosition().getY() + EYE_HEIGHT, 1e-6);
      view.render(at(31.5, 82, -39.5), Map.of());
      var move = cameraMove(sent.get(1));
      assertEquals(31.5, move.getPosition().getX());
      assertEquals(82, move.getPosition().getY() + EYE_HEIGHT, 1e-6);
      assertEquals(-39.5, move.getPosition().getZ());
   }

   @Test void theHeadFollowsTheYawBecauseLivingCamerasLookWithTheirHead() {
      var view = view();
      view.open(POSE);
      assertEquals(90, headYaw(sent.get(0)));
      view.render(new CameraPose("world", 30.5, 80.25, -40.5, 135, -10), Map.of());
      assertEquals(135, headYaw(sent.get(1)));
      assertEquals(-10, cameraMove(sent.get(1)).getPitch());
   }

   @Test void cutscenesMoveADisplayAndGiveTheMobBackWhenTheySettle() {
      var view = view();
      view.open(POSE);
      view.beginFrames(List.of());
      var moved = at(33.5, 81, -40.5);
      view.render(moved, Map.of());
      var start = sent.get(1);
      assertEquals(EntityTypes.ITEM_DISPLAY, cameraSpawn(start).getEntityType());
      assertEquals(POSE.x(), cameraSpawn(start).getPosition().getX(), "The display takes over where the mob was");
      assertEquals(cameraId(), packets(start, WrapperPlayServerCamera.class).get(0).getCameraId());
      assertEquals(81, cameraMove(start).getPosition().getY(), "Displays look from their own position");
      assertTrue(packets(start, WrapperPlayServerEntityHeadLook.class).isEmpty());

      view.render(at(34.5, 81, -40.5), Map.of());
      assertTrue(packets(sent.get(2), WrapperPlayServerSpawnEntity.class).isEmpty(), "Only the first frame swaps the entity");

      view.settle();
      var end = sent.get(sent.size() - 1);
      assertEquals(EntityTypes.SILVERFISH, cameraSpawn(end).getEntityType());
      assertEquals(34.5, cameraSpawn(end).getPosition().getX());
      assertEquals(cameraId(), packets(end, WrapperPlayServerCamera.class).get(0).getCameraId());
      int count = sent.size();
      view.settle();
      assertEquals(count, sent.size(), "A settled camera is not sent again");
   }

   @Test void leavingTheFramesOfACutsceneAlsoGivesTheMobBack() {
      var view = view();
      view.open(POSE);
      view.beginFrames(List.of());
      view.render(POSE, Map.of());
      view.endFrames();
      assertEquals(EntityTypes.SILVERFISH, cameraSpawn(sent.get(sent.size() - 1)).getEntityType());
   }

   @Test void aBarrierHoldsTheCameraAndFollowsItAcrossBlocks() {
      var view = view();
      view.open(POSE);
      assertEquals(List.of(BLOCK), barriers(sent.get(0)));
      view.render(at(30.6, 80.3, -40.4), Map.of());
      assertEquals(List.of(), barriers(sent.get(1)), "The same block is not sent again");
      assertEquals(List.of(), restored);
      view.render(at(31.5, 80.25, -40.5), Map.of());
      assertEquals(List.of(new Vector3i(31, 80, -41)), barriers(sent.get(2)));
      assertEquals(List.of(BLOCK), restored);
      assertTrue(view.holdsBlock(31, 80, -41));
      assertFalse(view.holdsBlock(30, 80, -41));
   }

   @Test void closingRestoresTheRealBlockOnce() {
      var view = view();
      view.open(POSE);
      view.close(42, 2);
      view.close(42, 2);
      assertEquals(List.of(BLOCK), restored);
      assertFalse(view.holdsBlock(30, 80, -41));
   }

   @Test void aReplacementRestoresOnlyTheBlockItDoesNotHold() {
      var first = view();
      first.open(POSE);
      var second = view();
      second.open(POSE, first);
      assertEquals(List.of(), restored, "Both cameras are in the same block");
      view().open(at(50.5, 80, 50.5), second);
      assertEquals(List.of(BLOCK), restored);
   }

   @Test void theBarrierCanBeSentAgainAfterItsChunkArrives() {
      var view = view();
      view.open(POSE);
      view.refreshBlock();
      assertEquals(List.of(BLOCK), barriers(sent.get(1)));
      view.close(42, 2);
      int count = sent.size();
      view.refreshBlock();
      assertEquals(count, sent.size());
   }

   @Test void serverBlockChangesDoNotRemoveTheBarrier() {
      var stone = WrappedBlockState.getDefaultState(StateTypes.STONE);
      var held = new WrapperPlayServerBlockChange(BLOCK, stone);
      assertTrue(MenuClientView.keepBarrier(held, BLOCK));
      assertEquals(StateTypes.BARRIER, held.getBlockState().getType());
      var neighbour = new WrapperPlayServerBlockChange(new Vector3i(31, 80, -41), stone);
      assertFalse(MenuClientView.keepBarrier(neighbour, BLOCK));
      assertEquals(StateTypes.STONE, neighbour.getBlockState().getType());
   }

   @Test void sectionUpdatesOnlyKeepTheBlockOfTheCamera() {
      var stone = WrappedBlockState.getDefaultState(StateTypes.STONE);
      var packet = new WrapperPlayServerMultiBlockChange(new Vector3i(1, 5, -3), true,
         new WrapperPlayServerMultiBlockChange.EncodedBlock[] {
            new WrapperPlayServerMultiBlockChange.EncodedBlock(stone, 30, 80, -41),
            new WrapperPlayServerMultiBlockChange.EncodedBlock(stone, 31, 80, -41)});
      assertTrue(MenuClientView.keepBarrier(packet, BLOCK));
      assertEquals(StateTypes.BARRIER, packet.getBlocks()[0].getBlockState(ClientVersion.V_26_1).getType());
      assertEquals(StateTypes.STONE, packet.getBlocks()[1].getBlockState(ClientVersion.V_26_1).getType());
      assertFalse(MenuClientView.keepBarrier(packet, new Vector3i(29, 80, -41)));
   }

   @Test void theClientBelievesItsPlayerIsASpectatorOnlyWhileTheViewIsOpen() {
      var view = view();
      view.open(POSE);
      assertEquals(GameMode.SPECTATOR, viewerMode(sent.get(0)));
      view.close(42, 2);
      assertEquals(GameMode.ADVENTURE, viewerMode(sent.get(1)));
   }

   @Test void serverPlayerInfoKeepsTheViewerAsSpectatorAndOthersAsTheyAre() {
      var view = view();
      view.open(POSE);
      var other = UUID.randomUUID();
      var packet = new WrapperPlayServerPlayerInfoUpdate(
         WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_GAME_MODE, List.of(info(VIEWER), info(other)));
      assertTrue(view.keepSpectator(packet));
      assertEquals(List.of(GameMode.SPECTATOR, GameMode.SURVIVAL),
         packet.getEntries().stream().map(WrapperPlayServerPlayerInfoUpdate.PlayerInfo::getGameMode).toList());
      assertFalse(view.keepSpectator(new WrapperPlayServerPlayerInfoUpdate(
         WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LATENCY, List.of(info(VIEWER)))));
   }

   private MenuClientView view() { return new MenuClientView(sent::add, null, VIEWER, restored::add); }
   private static CameraPose at(double x, double y, double z) { return new CameraPose("world", x, y, z, 90, 25); }

   private static <T> List<T> packets(List<PacketWrapper<?>> frame, Class<T> type) {
      return frame.stream().filter(type::isInstance).map(type::cast).toList();
   }
   private int cameraId() { return packets(sent.get(0), WrapperPlayServerCamera.class).get(0).getCameraId(); }
   private WrapperPlayServerSpawnEntity cameraSpawn(List<PacketWrapper<?>> frame) {
      return packets(frame, WrapperPlayServerSpawnEntity.class).stream()
         .filter(packet -> packet.getEntityId() == cameraId()).findFirst().orElseThrow();
   }
   private WrapperPlayServerEntityTeleport cameraMove(List<PacketWrapper<?>> frame) {
      return packets(frame, WrapperPlayServerEntityTeleport.class).stream()
         .filter(packet -> packet.getEntityId() == cameraId()).findFirst().orElseThrow();
   }
   private Map<Object, Double> cameraAttributes() {
      var packet = packets(sent.get(0), WrapperPlayServerUpdateAttributes.class).get(0);
      assertEquals(cameraId(), packet.getEntityId());
      return packet.getProperties().stream().collect(Collectors.toMap(
         WrapperPlayServerUpdateAttributes.Property::getAttribute, WrapperPlayServerUpdateAttributes.Property::getValue));
   }
   private float headYaw(List<PacketWrapper<?>> frame) {
      var look = packets(frame, WrapperPlayServerEntityHeadLook.class).get(0);
      assertEquals(cameraId(), look.getEntityId());
      return look.getHeadYaw();
   }
   private static List<Vector3i> barriers(List<PacketWrapper<?>> frame) {
      return packets(frame, WrapperPlayServerBlockChange.class).stream()
         .filter(packet -> packet.getBlockState().getType() == StateTypes.BARRIER)
         .map(WrapperPlayServerBlockChange::getBlockPosition).toList();
   }
   private static GameMode viewerMode(List<PacketWrapper<?>> frame) {
      var entry = packets(frame, WrapperPlayServerPlayerInfoUpdate.class).get(0).getEntries().get(0);
      assertEquals(VIEWER, entry.getProfileId());
      return entry.getGameMode();
   }
   private static WrapperPlayServerPlayerInfoUpdate.PlayerInfo info(UUID id) {
      var entry = new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(id);
      entry.setGameMode(GameMode.SURVIVAL);
      return entry;
   }
}
