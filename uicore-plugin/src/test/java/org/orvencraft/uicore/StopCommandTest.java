package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StopCommandTest {
   private final List<String> replies = new ArrayList<>();

   @ParameterizedTest
   @ValueSource(strings = {"stop", "close"})
   void theConsoleIsAskedForAPlayer(String command) {
      new Commands().onCommand(console(), null, "uicore", new String[]{command});
      assertEquals(List.of("Usage from console: /uicore stop <player>"), replies);
   }

   @Test
   void runStillAsksForItsOwnArguments() {
      new Commands().onCommand(console(), null, "uicore", new String[]{"run"});
      assertEquals(List.of("Usage: /uicore run <menu> [player]"), replies);
   }

   private CommandSender console() {
      return (CommandSender)Proxy.newProxyInstance(CommandSender.class.getClassLoader(), new Class<?>[]{CommandSender.class}, (self, method, arguments) -> switch (method.getName()) {
         case "hasPermission", "isOp" -> true;
         case "sendMessage" -> { replies.add(String.valueOf(arguments[0])); yield null; }
         default -> throw new UnsupportedOperationException(method.getName());
      });
   }
}
