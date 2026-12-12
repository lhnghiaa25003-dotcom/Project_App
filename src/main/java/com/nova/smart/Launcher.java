package com.nova.smart;

/** Classpath launcher for jpackage distributions. */
public final class Launcher {
    public static void main(String[] args) {
        if (Boolean.getBoolean("nova.packaged") && System.getProperty("nova.home") == null) {
            String os = System.getProperty("os.name").toLowerCase();
            java.nio.file.Path home = java.nio.file.Path.of(System.getProperty("user.home"));
            java.nio.file.Path data;
            if (os.contains("mac")) {
                data = home.resolve("Library/Application Support/NOVA Smart");
            } else if (os.contains("win")) {
                String local = System.getenv("LOCALAPPDATA");
                data =
                        (local == null
                                        ? home.resolve("AppData/Local")
                                        : java.nio.file.Path.of(local))
                                .resolve("NOVA Smart");
            } else {
                data = home.resolve(".local/share/nova-smart");
            }
            System.setProperty("nova.home", data.toString());
            System.setProperty("javafx.cachedir", data.resolve("javafx-cache").toString());
        }
        App.main(args);
    }
}
