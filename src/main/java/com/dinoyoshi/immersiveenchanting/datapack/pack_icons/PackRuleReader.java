package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.AbstractResourcePack;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/**
 * Reads the CIT rule files of the client's resource packs, lowest priority first, with the server's
 * pack last.
 *
 * <p>This is one of the mod's two reflective steps, with {@link
 * com.dinoyoshi.immersiveenchanting.villager.EnchantedBookTradeGate}. A pack's zip or folder is
 * only reachable through the protected field AbstractResourcePack.resourcePackFile, so the field is
 * read by its SRG name field_110597_b. A Minecraft update that renames it makes the reload fail,
 * which the caller logs.
 */
final class PackRuleReader {

  private static final String PACK_FILE_FIELD = "field_110597_b";
  private static final String MCPATCHER = "assets/minecraft/mcpatcher/cit/";
  private static final String OPTIFINE = "assets/minecraft/optifine/cit/";

  private PackRuleReader() {}

  /** The rule files of every zip and folder pack, each pack as a map from its path to its text. */
  static List<Map<String, String>> read() throws ReflectiveOperationException, IOException {
    ResourcePackRepository repository = Minecraft.getMinecraft().getResourcePackRepository();
    List<IResourcePack> packs = new ArrayList<>();
    for (ResourcePackRepository.Entry entry : repository.getRepositoryEntries()) {
      packs.add(entry.getResourcePack());
    }
    if (repository.getServerResourcePack() != null) {
      packs.add(repository.getServerResourcePack());
    }
    List<Map<String, String>> result = new ArrayList<>();
    for (IResourcePack pack : packs) {
      if (pack instanceof AbstractResourcePack) {
        result.add(read((AbstractResourcePack) pack));
      }
    }
    return result;
  }

  private static Map<String, String> read(AbstractResourcePack pack)
      throws ReflectiveOperationException, IOException {
    File file = packFile(pack);
    if (file.isDirectory()) {
      return readFolder(file.toPath());
    }
    if (file.isFile()) {
      return readZip(file);
    }
    return new HashMap<>();
  }

  private static File packFile(AbstractResourcePack pack) throws ReflectiveOperationException {
    Field field =
        ObfuscationReflectionHelper.findField(AbstractResourcePack.class, PACK_FILE_FIELD);
    field.setAccessible(true);
    return (File) field.get(pack);
  }

  private static Map<String, String> readFolder(Path root) throws IOException {
    Map<String, String> files = new HashMap<>();
    for (String folder : new String[] {MCPATCHER, OPTIFINE}) {
      Path cit = root.resolve(folder);
      if (!Files.isDirectory(cit)) {
        continue;
      }
      List<Path> paths;
      try (Stream<Path> walk = Files.walk(cit)) {
        paths = walk.filter(Files::isRegularFile).collect(Collectors.toList());
      }
      for (Path path : paths) {
        String name = root.relativize(path).toString().replace(File.separatorChar, '/');
        if (isCitFile(name)) {
          files.put(name, new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
        }
      }
    }
    return files;
  }

  private static Map<String, String> readZip(File file) throws IOException {
    Map<String, String> files = new HashMap<>();
    try (ZipFile zip = new ZipFile(file)) {
      Enumeration<? extends ZipEntry> entries = zip.entries();
      while (entries.hasMoreElements()) {
        ZipEntry entry = entries.nextElement();
        if (!entry.isDirectory() && isCitFile(entry.getName())) {
          try (InputStream in = zip.getInputStream(entry)) {
            files.put(entry.getName(), text(in));
          }
        }
      }
    }
    return files;
  }

  private static boolean isCitFile(String name) {
    return (name.startsWith(MCPATCHER) || name.startsWith(OPTIFINE))
        && name.endsWith(".properties");
  }

  private static String text(InputStream in) throws IOException {
    StringBuilder text = new StringBuilder();
    try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
      char[] buffer = new char[4096];
      int count;
      while ((count = reader.read(buffer)) != -1) {
        text.append(buffer, 0, count);
      }
    }
    return text.toString();
  }
}
