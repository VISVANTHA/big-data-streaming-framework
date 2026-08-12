package backend;

import java.io.File;

import shared.StreamConfiguration;

/**
 * Backend entry point for the streaming platform API.
 */
public class BackendApplication {
    public static void main(String[] args) throws Exception {
        String configPath = args.length > 0 ? args[0] : "config/streaming.properties";
        if (!new File(configPath).exists()) {
            throw new IllegalStateException("Missing config: " + configPath);
        }
        StreamConfiguration config = StreamConfiguration.load(configPath);
        StreamManager manager = new StreamManager(config);
        manager.start();
        StreamingApi api = new StreamingApi(manager);
        api.start(config.getBackendPort());
        System.out.println("Backend listening on http://127.0.0.1:" + config.getBackendPort());
        System.out.println("Health: http://127.0.0.1:" + config.getBackendPort() + "/health");
    }
}
