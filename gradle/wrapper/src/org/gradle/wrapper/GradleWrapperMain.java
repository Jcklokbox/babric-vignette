package org.gradle.wrapper;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Small source-visible Gradle bootstrap implementing the wrapper features
 * this project uses: pinned distribution URL, SHA-256 verification, cache,
 * extraction and launch.
 */
public final class GradleWrapperMain {
    private static final int BUFFER_SIZE = 8192;

    private GradleWrapperMain() {
    }

    public static void main(String[] args) throws Exception {
        Path wrapperJar = Paths.get(GradleWrapperMain.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).toAbsolutePath();
        Path wrapperDir = wrapperJar.getParent();
        Properties properties = loadProperties(wrapperDir.resolve("gradle-wrapper.properties"));

        String distributionUrl = require(properties, "distributionUrl");
        String expectedSha256 = require(properties, "distributionSha256Sum").toLowerCase(Locale.ROOT);
        int timeout = parseTimeout(properties.getProperty("networkTimeout", "10000"));

        Path gradleHome = gradleUserHome();
        String distributionName = distributionName(distributionUrl);
        String key = shortHash(distributionUrl);
        Path installBase = gradleHome.resolve("wrapper").resolve("dists").resolve(distributionName).resolve(key);
        Path executable = locateGradle(installBase);

        if (executable == null) {
            Files.createDirectories(installBase);
            Path zip = installBase.resolve(distributionName + ".zip");
            Path partial = installBase.resolve(distributionName + ".zip.part");

            if (!Files.isRegularFile(zip) || !sha256(zip).equals(expectedSha256)) {
                Files.deleteIfExists(zip);
                Files.deleteIfExists(partial);
                System.out.println("Downloading " + distributionUrl);
                download(distributionUrl, partial, timeout);
                String actual = sha256(partial);
                if (!actual.equals(expectedSha256)) {
                    Files.deleteIfExists(partial);
                    throw new IOException("Gradle distribution checksum mismatch: expected "
                            + expectedSha256 + ", got " + actual);
                }
                Files.move(partial, zip, StandardCopyOption.REPLACE_EXISTING);
            }

            unzip(zip, installBase);
            executable = locateGradle(installBase);
            if (executable == null) {
                throw new IOException("Gradle executable was not found after extracting " + zip);
            }
        }

        if (!isWindows()) {
            executable.toFile().setExecutable(true);
        }

        List<String> command = new ArrayList<String>();
        command.add(executable.toString());
        for (String arg : args) {
            command.add(arg);
        }

        Process process = new ProcessBuilder(command)
                .directory(new File(System.getProperty("user.dir")))
                .inheritIO()
                .start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static Properties loadProperties(Path path) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = new FileInputStream(path.toFile())) {
            properties.load(input);
        }
        return properties;
    }

    private static String require(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Missing " + key + " in gradle-wrapper.properties");
        }
        return value.trim();
    }

    private static int parseTimeout(String value) {
        try {
            return Math.max(1000, Integer.parseInt(value));
        } catch (NumberFormatException ignored) {
            return 10000;
        }
    }

    private static Path gradleUserHome() {
        String configured = System.getProperty("gradle.user.home");
        if (configured == null || configured.isEmpty()) {
            configured = System.getenv("GRADLE_USER_HOME");
        }
        if (configured == null || configured.isEmpty()) {
            configured = Paths.get(System.getProperty("user.home"), ".gradle").toString();
        }
        return Paths.get(configured).toAbsolutePath();
    }

    private static String distributionName(String url) {
        String fileName = url.substring(url.lastIndexOf('/') + 1);
        if (fileName.endsWith(".zip")) {
            fileName = fileName.substring(0, fileName.length() - 4);
        }
        return fileName;
    }

    private static Path locateGradle(Path installBase) throws IOException {
        if (!Files.isDirectory(installBase)) {
            return null;
        }
        try (java.nio.file.DirectoryStream<Path> stream = Files.newDirectoryStream(installBase)) {
            for (Path child : stream) {
                if (!Files.isDirectory(child)) {
                    continue;
                }
                Path candidate = child.resolve("bin").resolve(isWindows() ? "gradle.bat" : "gradle");
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static void download(String location, Path target, int timeout) throws IOException {
        URL url = URI.create(location).toURL();
        for (int redirects = 0; redirects < 10; redirects++) {
            java.net.URLConnection connection = url.openConnection();
            connection.setConnectTimeout(timeout);
            connection.setReadTimeout(timeout);
            connection.setRequestProperty("User-Agent", "babric-vignette-gradle-bootstrap");

            if (connection instanceof HttpURLConnection) {
                HttpURLConnection http = (HttpURLConnection) connection;
                http.setInstanceFollowRedirects(false);
                int code = http.getResponseCode();
                if (code >= 300 && code < 400) {
                    String next = http.getHeaderField("Location");
                    if (next == null) {
                        throw new IOException("Redirect without Location from " + url);
                    }
                    url = new URL(url, next);
                    http.disconnect();
                    continue;
                }
                if (code < 200 || code >= 300) {
                    throw new IOException("HTTP " + code + " while downloading " + url);
                }
            }

            try (InputStream input = new BufferedInputStream(connection.getInputStream());
                 BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(target.toFile()))) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = input.read(buffer)) >= 0) {
                    output.write(buffer, 0, read);
                }
            }
            return;
        }
        throw new IOException("Too many redirects while downloading " + location);
    }

    private static void unzip(Path zip, Path destination) throws IOException {
        Path normalizedDestination = destination.toAbsolutePath().normalize();
        try (ZipInputStream input = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip.toFile())))) {
            ZipEntry entry;
            byte[] buffer = new byte[BUFFER_SIZE];
            while ((entry = input.getNextEntry()) != null) {
                Path target = normalizedDestination.resolve(entry.getName()).normalize();
                if (!target.startsWith(normalizedDestination)) {
                    throw new IOException("Unsafe ZIP entry: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    try (BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(target.toFile()))) {
                        int read;
                        while ((read = input.read(buffer)) >= 0) {
                            output.write(buffer, 0, read);
                        }
                    }
                }
                input.closeEntry();
            }
        }
    }

    private static String sha256(Path path) throws IOException {
        MessageDigest digest = messageDigest();
        try (InputStream input = new BufferedInputStream(new FileInputStream(path.toFile()))) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) >= 0) {
                digest.update(buffer, 0, read);
            }
        }
        return hex(digest.digest());
    }

    private static String shortHash(String value) {
        MessageDigest digest = messageDigest();
        byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
        return hex(bytes).substring(0, 16);
    }

    private static MessageDigest messageDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        }
        return builder.toString();
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }
}
