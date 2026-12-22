/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NeptuneUpdateCheckerTest {
    private static final String OWN = "1.3.0+fabric-1.21-1.21.1";

    private static String entry(String number, String type) {
        return "{\"version_number\":\"" + number + "\",\"version_type\":\"" + type + "\"}";
    }

    private static String release(String tag, String jar) {
        return "{\"tag_name\":\"" + tag + "\",\"assets\":[{\"name\":\"SHA256SUMS.txt\"},{\"name\":\"" + jar + "\"}]}";
    }

    @Test
    void ordersVersions() {
        String[] rising = {"nonsense", "0.9.9", "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0", "1.0.10", "1.2.0", "v2.0.0"};
        for (int i = 0; i < rising.length; i++) {
            for (int k = 0; k < rising.length; k++) {
                assertEquals(Integer.signum(i - k), Integer.signum(NeptuneUpdateChecker.compare(rising[i], rising[k])),
                        rising[i] + " and " + rising[k]);
            }
        }
    }

    @Test
    void takesTheNewestReleaseForTheOwnTarget() {
        String json = "[" + String.join(",", entry("1.9.0+fabric-1.21.11", "release"), entry("1.8.0+forge-1.21-1.21.1", "release"),
                entry("1.5.0-beta.1+fabric-1.21-1.21.1", "beta"), entry("1.3.1+fabric-1.21-1.21.1", "release"),
                entry("1.4.0+fabric-1.21-1.21.1", "release"), entry("strange+fabric-1.21", "release")) + "]";
        assertEquals("1.4.0", NeptuneUpdateChecker.modrinth(json, "fabric-1.21"));
        assertNull(NeptuneUpdateChecker.modrinth("[]", "fabric-1.21"));
    }

    @Test
    void asksModrinthFirst() {
        List<String> asked = new ArrayList<>();
        List<NeptuneUpdateChecker.Update> found = NeptuneUpdateChecker.look(address -> {
            asked.add(address);
            return address.contains("/neptuneaudio/") ? "[" + entry("1.4.0+fabric-1.21-1.21.1", "release") + "]"
                    : "[" + entry("1.2.0", "release") + "]";
        }, OWN, "1.2.0");
        assertEquals(2, asked.size());
        assertTrue(asked.get(0).endsWith("&loaders=%5B%22fabric%22%5D&game_versions=%5B%221.21%22%5D"), asked.get(0));
        assertTrue(asked.get(1).startsWith("https://api.modrinth.com/v2/project/neptune-shader/version"), asked.get(1));
        assertEquals(1, found.size());
        assertEquals("1.4.0", found.get(0).version);
        assertEquals("https://modrinth.com/mod/neptuneaudio", found.get(0).link);
    }

    @Test
    void fallsBackToGithub() {
        NeptuneUpdateChecker.Web web = address -> {
            if (address.contains("modrinth")) {
                throw new IOException("Answer 404");
            }
            return address.contains("neptune-audio") ? release("v1.4.0", "NeptuneAudio-1.4.0+fabric-1.21-1.21.1.jar")
                    : release("v1.3.0", "Neptune_Shader-v1.3.0.zip");
        };
        List<NeptuneUpdateChecker.Update> found = NeptuneUpdateChecker.look(web, OWN, "1.2.0");
        assertEquals(2, found.size());
        assertEquals("https://github.com/xAftermann/neptune-audio/releases/latest", found.get(0).link);
        assertEquals("Neptune Shader", found.get(1).name);
        assertEquals("1.3.0", found.get(1).version);
    }

    @Test
    void needsAJarForTheOwnTarget() {
        assertNull(NeptuneUpdateChecker.github(release("v1.4.0", "NeptuneAudio-1.4.0+fabric-1.21.11.jar"), "fabric-1.21"));
        assertEquals("1.4.0", NeptuneUpdateChecker.github(release("v1.4.0", "NeptuneAudio-1.4.0+forge-1.18.2.jar"), "forge-1.18.2"));
    }

    @Test
    void staysSilentWhenNothingAnswers() {
        assertTrue(NeptuneUpdateChecker.look(address -> {
            throw new IOException("offline");
        }, OWN, "1.2.0").isEmpty());
        for (String broken : new String[] {"", "<html>", "{}", "[1]", "[{}]", "null"}) {
            assertTrue(NeptuneUpdateChecker.look(address -> broken, OWN, "1.2.0").isEmpty(), broken);
        }
    }

    @Test
    void asksNothingWithoutAVersion() {
        assertTrue(NeptuneUpdateChecker.look(address -> {
            throw new AssertionError(address);
        }, null, null).isEmpty());
    }

    @Test
    void readsTheShaderPackInUse(@TempDir Path game) throws IOException {
        assertNull(NeptuneUpdateChecker.shaderVersion(game));
        Files.createDirectories(game.resolve("config"));
        Files.createDirectories(game.resolve("shaderpacks"));
        write(game.resolve("config/iris.properties"), "enableShaders=true\nshaderPack=My Pack.zip\n");
        assertNull(NeptuneUpdateChecker.shaderVersion(game));
        zip(game.resolve("shaderpacks/My Pack.zip"), "shaders/other.properties");
        assertNull(NeptuneUpdateChecker.shaderVersion(game));
        zip(game.resolve("shaderpacks/My Pack.zip"), "shaders/neptune.properties");
        assertEquals("1.2.1", NeptuneUpdateChecker.shaderVersion(game));
        write(game.resolve("config/iris.properties"), "enableShaders=false\nshaderPack=My Pack.zip\n");
        assertNull(NeptuneUpdateChecker.shaderVersion(game));
    }

    private static void write(Path path, String text) throws IOException {
        Files.write(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private static void zip(Path path, String entry) throws IOException {
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(path))) {
            out.putNextEntry(new ZipEntry(entry));
            out.write("version=1.2.1\n".getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
    }
}
