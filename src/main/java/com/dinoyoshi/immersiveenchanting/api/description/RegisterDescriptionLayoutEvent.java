package com.dinoyoshi.immersiveenchanting.api.description;

import java.util.function.Consumer;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Posted on Forge's event bus during post-init, on the client, so addons can add their own {@link
 * DescriptionLayoutExtension}s to the node tooltips. Call {@link #register} from a listener.
 */
public class RegisterDescriptionLayoutEvent extends Event {

  private final Consumer<DescriptionLayoutExtension> registrar;

  public RegisterDescriptionLayoutEvent(Consumer<DescriptionLayoutExtension> registrar) {
    this.registrar = registrar;
  }

  public void register(DescriptionLayoutExtension extension) {
    registrar.accept(extension);
  }
}
