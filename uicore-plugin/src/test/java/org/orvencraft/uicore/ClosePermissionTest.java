package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Set;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

/** Every player has uicore.close. */
class ClosePermissionTest {
   @Test
   void everyoneMayCloseTheirOwnMenu() {
      assertTrue(Commands.mayClose(sender("uicore.close"), new String[]{"stop"}));
      assertTrue(Commands.mayClose(sender("uicore.close"), new String[]{"stop", "ana"}));
   }

   @Test
   void closingTheMenuOfSomeoneElseNeedsTheStopPermission() {
      assertFalse(Commands.mayClose(sender("uicore.close"), new String[]{"stop", "Bob"}));
      assertTrue(Commands.mayClose(sender("uicore.stop"), new String[]{"stop", "Bob"}));
   }

   @Test
   void withoutAnyPermissionNothingCloses() {
      assertFalse(Commands.mayClose(sender(), new String[]{"stop"}));
   }

   private static CommandSender sender(String... permissions) {
      return (CommandSender)Proxy.newProxyInstance(CommandSender.class.getClassLoader(), new Class<?>[]{CommandSender.class}, (self, method, arguments) -> switch (method.getName()) {
         case "hasPermission" -> Set.of(permissions).contains(arguments[0]);
         case "getName" -> "Ana";
         default -> throw new UnsupportedOperationException(method.getName());
      });
   }
}
