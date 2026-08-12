package shared;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Shared stream configuration loaded from streaming.properties.
 */
public class StreamConfiguration {
    private int partitionCount = 3;
    private String filterType = "purchase";
    private long windowSizeMs = 60000L;
    private int maxRetries = 2;
    private int backendPort = 8080;
    private int frontendPort = 8081;
    private String frontendJava = "8";
    private String backendJava = "11";
    private String branch = "Java_FE8_BE11";
    private String checkpointDir = "data/checkpoints";

    public static StreamConfiguration load(String path) throws IOException {
        StreamConfiguration config = new StreamConfiguration();
        Properties props = new Properties();
        File configFile = new File(path).getAbsoluteFile();
        InputStream in = null;
        try {
            in = new FileInputStream(configFile);
            props.load(in);
        } finally {
            if (in != null) {
                in.close();
            }
        }
        config.partitionCount = Integer.parseInt(props.getProperty("partition.count", "3"));
        config.filterType = props.getProperty("filter.type", "purchase");
        config.windowSizeMs = Long.parseLong(props.getProperty("window.size.ms", "60000"));
        config.maxRetries = Integer.parseInt(props.getProperty("max.retries", "2"));
        config.backendPort = Integer.parseInt(props.getProperty("backend.port", "8080"));
        config.frontendPort = Integer.parseInt(props.getProperty("frontend.port", "8081"));
        config.frontendJava = props.getProperty("frontend.java", "8");
        config.backendJava = props.getProperty("backend.java", "11");
        config.branch = props.getProperty("branch", "Java_FE8_BE11");
        String checkpoint = props.getProperty("checkpoint.dir", "data/checkpoints");
        File checkpointFile = new File(checkpoint);
        if (!checkpointFile.isAbsolute()) {
            File root = configFile.getParentFile() != null ? configFile.getParentFile().getParentFile() : new File(".");
            checkpointFile = new File(root, checkpoint);
        }
        config.checkpointDir = checkpointFile.getPath();
        return config;
    }

    public int getPartitionCount() {
        return partitionCount;
    }

    public String getFilterType() {
        return filterType;
    }

    public long getWindowSizeMs() {
        return windowSizeMs;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public int getBackendPort() {
        return backendPort;
    }

    public int getFrontendPort() {
        return frontendPort;
    }

    public String getFrontendJava() {
        return frontendJava;
    }

    public String getBackendJava() {
        return backendJava;
    }

    public String getBranch() {
        return branch;
    }

    public String getCheckpointDir() {
        return checkpointDir;
    }

    public void setFrontendJava(String frontendJava) {
        this.frontendJava = frontendJava;
    }

    public void setBackendJava(String backendJava) {
        this.backendJava = backendJava;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }
}
