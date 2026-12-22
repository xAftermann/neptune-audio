/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Asks Modrinth, and GitHub when Modrinth does not answer, for newer versions of the mod and of the shader pack in use.
 * It only reads version numbers. Links are fixed, nothing from an answer ends up in one, and nothing is downloaded.
 * This class knows nothing of the game, so its test runs without it.
 */
public final class NeptuneUpdateChecker {
    static final int TIMEOUT_MS = 3000;
    private static final int MOST_BYTES = 2 << 20;
    private static final Pattern VERSION = Pattern.compile("v?(\\d{1,6})\\.(\\d{1,6})\\.(\\d{1,6})(?:-([0-9A-Za-z.]{1,32}))?");
    private static final Pattern TARGET = Pattern.compile("(fabric|forge|neoforge)-([0-9.]+)(?:-[0-9.]+)?");
    private static final String MODRINTH = "https://api.modrinth.com/v2/project/";
    private static final String GITHUB = "https://api.github.com/repos/xAftermann/";

    /** A newer version and the page that has it. */
    public static final class Update {
        public final String name;
        public final String version;
        public final String link;

        Update(String name, String version, String link) {
            this.name = name;
            this.version = version;
            this.link = link;
        }
    }

    /** Reads the text behind an address, the test puts its own answers here. */
    interface Web {
        String get(String address) throws IOException;
    }

    private static volatile List<Update> found = Collections.emptyList();
    private static volatile boolean ready;

    private NeptuneUpdateChecker() {
    }

    /** Looks for updates on a thread of its own, the game never waits for it. */
    static void start(Path game) {
        Thread thread = new Thread(() -> {
            try {
                found = look(NeptuneUpdateChecker::read, ownVersion(), shaderVersion(game));
            } catch (RuntimeException e) {
                // No news then, an update check is never worth an error
                found = Collections.emptyList();
            }
            ready = true;
        }, "Neptune update check");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    static boolean ready() {
        return ready;
    }

    static List<Update> found() {
        return found;
    }

    /** Newer versions, own is like 1.3.0+fabric-1.21-1.21.1 and shader like 1.2.0, null for what is not known. */
    static List<Update> look(Web web, String own, String shader) {
        List<Update> out = new ArrayList<>();
        int plus = own == null ? -1 : own.indexOf('+');
        Matcher target = TARGET.matcher(plus < 0 ? "" : own.substring(plus + 1));
        if (target.matches()) {
            String query = "?include_changelog=false&loaders=" + list(target.group(1)) + "&game_versions=" + list(target.group(2));
            add(out, web, "NeptuneAudio", own.substring(0, plus), "mod/neptuneaudio", "neptune-audio", query,
                    target.group(1) + "-" + target.group(2));
        }
        if (shader != null) {
            add(out, web, "Neptune Shader", shader, "shader/neptune-shader", "neptune-shader", "?include_changelog=false", null);
        }
        return out;
    }

    private static void add(List<Update> out, Web web, String name, String current, String page, String repository,
            String query, String target) {
        String link = "https://modrinth.com/" + page;
        String newest;
        try {
            newest = modrinth(web.get(MODRINTH + page.substring(page.indexOf('/') + 1) + "/version" + query), target);
        } catch (IOException | RuntimeException e) {
            link = "https://github.com/xAftermann/" + repository + "/releases/latest";
            try {
                newest = github(web.get(GITHUB + repository + "/releases/latest"), target);
            } catch (IOException | RuntimeException again) {
                return;
            }
        }
        if (newest != null && compare(newest, current) > 0) {
            out.add(new Update(name, newest, link));
        }
    }

    /** The newest full release in an answer of Modrinth, null when there is none. */
    static String modrinth(String json, String target) {
        String best = null;
        for (JsonElement entry : new Gson().fromJson(json, JsonArray.class)) {
            JsonObject version = entry.getAsJsonObject();
            if (!"release".equals(version.get("version_type").getAsString())) {
                continue;
            }
            String number = version.get("version_number").getAsString();
            int plus = number.indexOf('+');
            if (target != null && !(plus >= 0 && fits(number.substring(plus + 1), target))) {
                continue;
            }
            String plain = plus < 0 ? number : number.substring(0, plus);
            if (VERSION.matcher(plain).matches() && (best == null || compare(plain, best) > 0)) {
                best = plain;
            }
        }
        return best;
    }

    /** The version of the latest release on GitHub, null when it has no jar for this loader and game version. */
    static String github(String json, String target) {
        JsonObject release = new Gson().fromJson(json, JsonObject.class);
        Matcher version = VERSION.matcher(release.get("tag_name").getAsString());
        if (!version.matches()) {
            return null;
        }
        boolean there = target == null;
        if (!there) {
            for (JsonElement asset : release.getAsJsonArray("assets")) {
                String name = asset.getAsJsonObject().get("name").getAsString();
                int plus = name.indexOf('+');
                there |= plus >= 0 && name.endsWith(".jar") && fits(name.substring(plus + 1, name.length() - 4), target);
            }
        }
        return there ? plain(version) : null;
    }

    // fabric-1.21-1.21.1 fits fabric-1.21, fabric-1.21.11 does not
    private static boolean fits(String text, String target) {
        return text.equals(target) || text.startsWith(target + "-");
    }

    private static String plain(Matcher version) {
        String text = version.group();
        return text.startsWith("v") ? text.substring(1) : text;
    }

    /** Below zero when a is older than b, by the rules of semantic versioning. A text that is no version is the oldest. */
    static int compare(String a, String b) {
        Matcher x = VERSION.matcher(a);
        Matcher y = VERSION.matcher(b);
        boolean first = x.matches();
        boolean second = y.matches();
        if (!first || !second) {
            return Boolean.compare(first, second);
        }
        for (int i = 1; i <= 3; i++) {
            int order = Integer.compare(Integer.parseInt(x.group(i)), Integer.parseInt(y.group(i)));
            if (order != 0) {
                return order;
            }
        }
        if (x.group(4) == null || y.group(4) == null) {
            return Boolean.compare(x.group(4) == null, y.group(4) == null);
        }
        String[] left = x.group(4).split("\\.");
        String[] right = y.group(4).split("\\.");
        for (int i = 0; i < Math.min(left.length, right.length); i++) {
            boolean number = left[i].matches("\\d{1,9}");
            boolean other = right[i].matches("\\d{1,9}");
            int order = number && other ? Integer.compare(Integer.parseInt(left[i]), Integer.parseInt(right[i]))
                    : number != other ? Boolean.compare(other, number) : left[i].compareTo(right[i]);
            if (order != 0) {
                return order;
            }
        }
        return Integer.compare(left.length, right.length);
    }

    private static String list(String entry) {
        try {
            return URLEncoder.encode("[\"" + entry + "\"]", "UTF-8");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The version tools/buildmod.py wrote into this jar, null when there is none. */
    static String ownVersion() {
        try (InputStream in = NeptuneUpdateChecker.class.getResourceAsStream("/neptuneaudio.properties")) {
            return in == null ? null : version(in);
        } catch (IOException e) {
            return null;
        }
    }

    /** The version of the shader pack that Iris, Oculus or OptiFine has switched on, null when it is not Neptune Shader. */
    static String shaderVersion(Path game) {
        String pack = null;
        for (String file : new String[] {"config/iris.properties", "config/oculus.properties", "optionsshaders.txt"}) {
            Path path = game.resolve(file);
            if (pack != null || !Files.isRegularFile(path)) {
                continue;
            }
            Properties settings = new Properties();
            try (InputStream in = Files.newInputStream(path)) {
                settings.load(in);
            } catch (IOException | IllegalArgumentException e) {
                continue;
            }
            if (!"false".equals(settings.getProperty("enableShaders"))) {
                pack = settings.getProperty("shaderPack");
            }
        }
        if (pack == null || pack.trim().isEmpty()) {
            return null;
        }
        try {
            Path path = game.resolve("shaderpacks").resolve(pack.trim());
            if (Files.isDirectory(path)) {
                Path mark = path.resolve("shaders/neptune.properties");
                if (!Files.isRegularFile(mark)) {
                    return null;
                }
                try (InputStream in = Files.newInputStream(mark)) {
                    return version(in);
                }
            }
            if (!Files.isRegularFile(path)) {
                return null;
            }
            try (ZipFile zip = new ZipFile(path.toFile())) {
                ZipEntry mark = zip.getEntry("shaders/neptune.properties");
                if (mark == null) {
                    return null;
                }
                try (InputStream in = zip.getInputStream(mark)) {
                    return version(in);
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    private static String version(InputStream in) throws IOException {
        Properties text = new Properties();
        text.load(in);
        return text.getProperty("version");
    }

    /** One request that is over after three seconds, whatever the other side does. */
    private static String read(String address) throws IOException {
        long end = System.nanoTime() + TIMEOUT_MS * 1000000L;
        HttpURLConnection line = (HttpURLConnection) new URL(address).openConnection();
        try {
            line.setConnectTimeout(TIMEOUT_MS);
            line.setReadTimeout(TIMEOUT_MS);
            line.setUseCaches(false);
            line.setRequestProperty("User-Agent", "neptune-audio update check");
            line.setRequestProperty("Accept", "application/json");
            if (line.getResponseCode() != 200) {
                throw new IOException("Answer " + line.getResponseCode());
            }
            ByteArrayOutputStream text = new ByteArrayOutputStream();
            try (InputStream in = line.getInputStream()) {
                byte[] part = new byte[8192];
                for (int n = in.read(part); n >= 0; n = in.read(part)) {
                    text.write(part, 0, n);
                    int left = (int) ((end - System.nanoTime()) / 1000000L);
                    if (left <= 0 || text.size() > MOST_BYTES) {
                        throw new IOException("Too slow or too long");
                    }
                    line.setReadTimeout(left);
                }
            }
            return new String(text.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            line.disconnect();
        }
    }
}
