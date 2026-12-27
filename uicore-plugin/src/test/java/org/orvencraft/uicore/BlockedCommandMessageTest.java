package org.orvencraft.uicore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.bukkit.configuration.file.YamlConfiguration;

class BlockedCommandMessageTest {
   @Test
   void anEmptyMessageWritesNothingNotEvenThePrefix() throws Exception {
      assertTrue(MenuListener.blockedMessage(config("  prefix: '&f[Menu] '\n  command_blocked: ''\n")).isEmpty());
      assertTrue(MenuListener.blockedMessage(config("  prefix: '&f[Menu] '\n  command_blocked: ' '\n")).isEmpty());
   }

   @Test
   void otherMessagesKeepTheirPrefixAndColors() throws Exception {
      assertEquals("\u00a7f[Menu] \u00a7cNot now", MenuListener.blockedMessage(config("  prefix: '&f[Menu] '\n  command_blocked: '&cNot now'\n")));
   }

   private static YamlConfiguration config(String messages) throws Exception {
      YamlConfiguration config = new YamlConfiguration();
      config.loadFromString("messages:\n" + messages);
      return config;
   }
}
