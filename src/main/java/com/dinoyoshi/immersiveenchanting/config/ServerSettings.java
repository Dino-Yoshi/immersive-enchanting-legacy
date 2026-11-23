package com.dinoyoshi.immersiveenchanting.config;

import io.netty.buffer.ByteBuf;

/**
 * The server settings the client follows, sent at login. The client's own config file does not
 * decide them on a dedicated server.
 */
public final class ServerSettings {

  public static final ServerSettings DEFAULT = new ServerSettings(true, false, true);

  private static volatile ServerSettings client = DEFAULT;

  private final boolean obfuscateLockedEnchantments;
  private final boolean disableAncientBookRequirement;
  private final boolean allowEnchantmentRemoval;

  ServerSettings(
      boolean obfuscateLockedEnchantments,
      boolean disableAncientBookRequirement,
      boolean allowEnchantmentRemoval) {
    this.obfuscateLockedEnchantments = obfuscateLockedEnchantments;
    this.disableAncientBookRequirement = disableAncientBookRequirement;
    this.allowEnchantmentRemoval = allowEnchantmentRemoval;
  }

  /** The settings of this server, read from its config. */
  public static ServerSettings current() {
    return new ServerSettings(
        ServerConfig.enchantingtable.obfuscateLockedEnchantments,
        ServerConfig.enchantingtable.disableAncientBookRequirement,
        ServerConfig.enchantingtable.allowEnchantmentRemoval);
  }

  /** The copy the client reads. Defaults until the server sends its own. */
  public static ServerSettings client() {
    return client;
  }

  public static void setClient(ServerSettings settings) {
    client = settings;
  }

  public boolean areAncientBooksRequired() {
    return !disableAncientBookRequirement;
  }

  public boolean obfuscateLockedEnchantments() {
    return obfuscateLockedEnchantments;
  }

  public boolean allowEnchantmentRemoval() {
    return allowEnchantmentRemoval;
  }

  public void write(ByteBuf buf) {
    buf.writeBoolean(obfuscateLockedEnchantments);
    buf.writeBoolean(disableAncientBookRequirement);
    buf.writeBoolean(allowEnchantmentRemoval);
  }

  public static ServerSettings read(ByteBuf buf) {
    boolean obfuscate = buf.readBoolean();
    boolean disableAncientBook = buf.readBoolean();
    return new ServerSettings(obfuscate, disableAncientBook, buf.readBoolean());
  }
}
