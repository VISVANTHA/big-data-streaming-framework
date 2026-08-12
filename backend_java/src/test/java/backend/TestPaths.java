package backend;

import java.io.File;

/**
 * Resolves repository-relative paths for tests regardless of surefire/PIT cwd.
 */
public final class TestPaths {
    private TestPaths() {
    }

    public static File root() {
        File dir = new File(System.getProperty("user.dir")).getAbsoluteFile();
        while (dir != null) {
            File marker = new File(dir, "config/streaming.properties");
            File pom = new File(dir, "pom.xml");
            if (marker.isFile() && pom.isFile()) {
                return dir;
            }
            dir = dir.getParentFile();
        }
        return new File(System.getProperty("user.dir")).getAbsoluteFile();
    }

    public static String path(String relative) {
        return new File(root(), relative).getPath();
    }
}
