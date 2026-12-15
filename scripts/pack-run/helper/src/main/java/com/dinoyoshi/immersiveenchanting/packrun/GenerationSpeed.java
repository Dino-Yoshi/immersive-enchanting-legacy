package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Times the generation entry points of the installed Immersive Enchanting handler. */
final class GenerationSpeed {

  private static final String HANDLER =
      "com.dinoyoshi.immersiveenchanting.event.GeneratedChestHandler";
  private static final AtomicLong POPULATE_NS = new AtomicLong();
  private static final AtomicLong DISK_NS = new AtomicLong();
  private static final AtomicLong TICK_NS = new AtomicLong();
  private static final AtomicLong CLOSER_NS = new AtomicLong();
  private static final AtomicLong LOAD_NS = new AtomicLong();
  private static final AtomicLong POPULATE_CALLS = new AtomicLong();
  private static final AtomicLong DISK_CALLS = new AtomicLong();
  private static final AtomicLong TICK_CALLS = new AtomicLong();
  private static final AtomicLong CLOSER_CALLS = new AtomicLong();
  private static final AtomicLong LOAD_CALLS = new AtomicLong();

  private GenerationSpeed() {}

  static void install() {
    Class<?> handler = Reflect.type(HANDLER);
    MinecraftForge.EVENT_BUS.unregister(handler);
    FMLCommonHandler.instance().bus().unregister(handler);
    TimedEvents events = new TimedEvents(handler);
    MinecraftForge.EVENT_BUS.register(events);
    FMLCommonHandler.instance().bus().register(events);
    replaceCloser();
  }

  static String[] rows(long total, long targets) {
    return new String[] {
      "total_ns\t" + total,
      "scope_ns\t" + scopeNanos(),
      "load_ns\t" + LOAD_NS.get(),
      "populate_calls\t" + POPULATE_CALLS.get(),
      "disk_calls\t" + DISK_CALLS.get(),
      "closer_calls\t" + CLOSER_CALLS.get(),
      "tick_calls\t" + TICK_CALLS.get(),
      "load_calls\t" + LOAD_CALLS.get(),
      "targets_done\t" + targets
    };
  }

  private static long scopeNanos() {
    return POPULATE_NS.get() + DISK_NS.get() + TICK_NS.get() + CLOSER_NS.get();
  }

  private static void replaceCloser() {
    Class<?> closerType = Reflect.type(HANDLER + "$Closer");
    try {
      Field generatorsField = fieldContaining(Set.class, closerType);
      @SuppressWarnings("unchecked")
      Set<IWorldGenerator> generators = (Set<IWorldGenerator>) generatorsField.get(null);
      IWorldGenerator original = null;
      for (IWorldGenerator generator : generators) {
        if (closerType.isInstance(generator)) {
          original = generator;
          break;
        }
      }
      if (original == null) {
        throw new IllegalStateException("the registered generation closer was not found");
      }
      IWorldGenerator delegate = original;
      IWorldGenerator wrapper =
          (random, x, z, world, chunkGenerator, chunkProvider) -> {
            long start = System.nanoTime();
            CLOSER_CALLS.incrementAndGet();
            try {
              delegate.generate(random, x, z, world, chunkGenerator, chunkProvider);
            } finally {
              CLOSER_NS.addAndGet(System.nanoTime() - start);
            }
          };
      Field indexField = fieldContaining(Map.class, closerType);
      @SuppressWarnings("unchecked")
      Map<IWorldGenerator, Integer> index = (Map<IWorldGenerator, Integer>) indexField.get(null);
      Integer weight = index.remove(original);
      generators.remove(original);
      generators.add(wrapper);
      index.put(wrapper, weight);
      for (Field field : GameRegistry.class.getDeclaredFields()) {
        if (List.class.isAssignableFrom(field.getType())) {
          field.setAccessible(true);
          Object value = field.get(null);
          if (value instanceof List
              && ((List<?>) value).stream().anyMatch(IWorldGenerator.class::isInstance)) {
            field.set(null, null);
          }
        }
      }
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("could not wrap the generation closer", e);
    }
  }

  private static Field fieldContaining(Class<?> fieldType, Class<?> valueType)
      throws IllegalAccessException {
    for (Field field : GameRegistry.class.getDeclaredFields()) {
      if (!fieldType.isAssignableFrom(field.getType())) {
        continue;
      }
      field.setAccessible(true);
      Object value = field.get(null);
      if (value instanceof Map
          && ((Map<?, ?>) value).keySet().stream().anyMatch(valueType::isInstance)) {
        return field;
      }
      if (value instanceof Set && ((Set<?>) value).stream().anyMatch(valueType::isInstance)) {
        return field;
      }
    }
    throw new IllegalStateException("could not find the registered generator collection");
  }

  /** Public so that Forge's generated listener classes can call it. */
  public static final class TimedEvents {
    private final Method openScope;
    private final Method noteChunkFromDisk;
    private final Method dropScopes;
    private final Method convertFreshChunk;
    private final Method sweepFreshChunks;

    TimedEvents(Class<?> handler) {
      openScope = Reflect.method(handler, PopulateChunkEvent.Pre.class, "openScope");
      noteChunkFromDisk = Reflect.method(handler, ChunkDataEvent.Load.class, "noteChunkFromDisk");
      dropScopes = Reflect.method(handler, TickEvent.ServerTickEvent.class, "dropScopes");
      convertFreshChunk = Reflect.method(handler, ChunkEvent.Load.class, "convertFreshChunk");
      sweepFreshChunks =
          Reflect.method(handler, TickEvent.ServerTickEvent.class, "sweepFreshChunks");
    }

    @SubscribeEvent
    public void freshChunk(ChunkEvent.Load event) {
      long start = System.nanoTime();
      LOAD_CALLS.incrementAndGet();
      try {
        Reflect.invoke(convertFreshChunk, null, event);
      } finally {
        LOAD_NS.addAndGet(System.nanoTime() - start);
      }
    }

    @SubscribeEvent
    public void sweep(TickEvent.ServerTickEvent event) {
      long start = System.nanoTime();
      LOAD_CALLS.incrementAndGet();
      try {
        Reflect.invoke(sweepFreshChunks, null, event);
      } finally {
        LOAD_NS.addAndGet(System.nanoTime() - start);
      }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void populate(PopulateChunkEvent.Pre event) {
      long start = System.nanoTime();
      POPULATE_CALLS.incrementAndGet();
      try {
        Reflect.invoke(openScope, null, event);
      } finally {
        POPULATE_NS.addAndGet(System.nanoTime() - start);
      }
    }

    @SubscribeEvent
    public void disk(ChunkDataEvent.Load event) {
      long start = System.nanoTime();
      DISK_CALLS.incrementAndGet();
      try {
        Reflect.invoke(noteChunkFromDisk, null, event);
      } finally {
        DISK_NS.addAndGet(System.nanoTime() - start);
      }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
      long start = System.nanoTime();
      TICK_CALLS.incrementAndGet();
      try {
        Reflect.invoke(dropScopes, null, event);
      } finally {
        TICK_NS.addAndGet(System.nanoTime() - start);
      }
    }
  }
}
