package com.etendoerp.copilot.process;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Checks that every ETCOP_ message key passed to OBMessageUtils.messageBD in the module sources
 * is defined in the module AD_MESSAGE dataset. A missing key is shown to the user as the raw key
 * (for example "ETCOP_ErrorMissingFileData") and drops the formatted details.
 */
public class AdMessageKeysDefinedTest {

  private static final String MODULE_DIR = "modules/com.etendoerp.copilot";
  private static final Pattern LITERAL_CALL = Pattern.compile(
      "messageBD\\(\\s*\"(ETCOP_[A-Za-z0-9_]+)\"");
  private static final Pattern CONSTANT_CALL = Pattern.compile(
      "messageBD\\(\\s*([A-Z][A-Z0-9_]*)\\s*\\)");
  private static final Pattern CONSTANT_DECLARATION = Pattern.compile(
      "static final String ([A-Z][A-Z0-9_]*)\\s*=\\s*\"(ETCOP_[A-Za-z0-9_]+)\"");
  private static final Pattern DEFINED_KEY = Pattern.compile(
      "<VALUE><!\\[CDATA\\[(ETCOP_[A-Za-z0-9_]+)\\]\\]></VALUE>");

  @Test
  public void everyMessageKeyUsedInSourcesIsDefined() throws IOException {
    Path moduleDir = resolveModuleDir();
    Set<String> defined = readDefinedKeys(
        moduleDir.resolve("src-db/database/sourcedata/AD_MESSAGE.xml"));
    Map<String, String> used = readUsedKeys(moduleDir.resolve("src"));

    Map<String, String> missing = new TreeMap<>(used);
    missing.keySet().removeAll(defined);

    assertTrue(missing.isEmpty(), "Message keys used but not defined in AD_MESSAGE: " + missing);
  }

  private static Path resolveModuleDir() {
    Path cwd = Paths.get("").toAbsolutePath();
    for (Path candidate : new Path[] { cwd, cwd.resolve(MODULE_DIR) }) {
      if (Files.exists(candidate.resolve("src-db/database/sourcedata/AD_MESSAGE.xml"))) {
        return candidate;
      }
    }
    throw new IllegalStateException("Module directory not found from " + cwd);
  }

  private static Set<String> readDefinedKeys(Path adMessage) throws IOException {
    Set<String> keys = new TreeSet<>();
    Matcher m = DEFINED_KEY.matcher(Files.readString(adMessage, StandardCharsets.UTF_8));
    while (m.find()) {
      keys.add(m.group(1));
    }
    return keys;
  }

  private static Map<String, String> readUsedKeys(Path srcDir) throws IOException {
    Map<String, String> used = new HashMap<>();
    try (Stream<Path> files = Files.walk(srcDir)) {
      for (Path file : files.filter(p -> p.toString().endsWith(".java"))
          .collect(Collectors.toList())) {
        String source = Files.readString(file, StandardCharsets.UTF_8);
        String name = file.getFileName().toString();
        Matcher literal = LITERAL_CALL.matcher(source);
        while (literal.find()) {
          used.putIfAbsent(literal.group(1), name);
        }
        Map<String, String> constants = new HashMap<>();
        Matcher declaration = CONSTANT_DECLARATION.matcher(source);
        while (declaration.find()) {
          constants.put(declaration.group(1), declaration.group(2));
        }
        Matcher constant = CONSTANT_CALL.matcher(source);
        while (constant.find()) {
          String key = constants.get(constant.group(1));
          if (key != null) {
            used.putIfAbsent(key, name);
          }
        }
      }
    }
    return used;
  }
}
