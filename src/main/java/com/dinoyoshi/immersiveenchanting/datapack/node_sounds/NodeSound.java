package com.dinoyoshi.immersiveenchanting.datapack.node_sounds;

/** The sound a node plays when hovered: a sound event name, its volume and its base pitch. */
public final class NodeSound {

  private static final float MAX_PITCH = 2.0F;
  private static final float PITCH_PER_POSITION = 0.5F;

  private final String sound;
  private final float volume;
  private final float pitch;

  public NodeSound(String sound, float volume, float pitch) {
    this.sound = sound;
    this.volume = volume;
    this.pitch = pitch;
  }

  public String sound() {
    return sound;
  }

  public float volume() {
    return volume;
  }

  public float pitch() {
    return pitch;
  }

  /** The pitch for a node at a position in its branch, capped at two. */
  public float hoverPitch(int position) {
    return Math.min(pitch + position * PITCH_PER_POSITION, MAX_PITCH);
  }
}
