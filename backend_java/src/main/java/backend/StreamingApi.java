package backend;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.json.JSONObject;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import shared.VersionInfo;

/**
 * Minimal HTTP API for stream control, health, version, and metrics.
 */
public class StreamingApi {
    private final StreamManager streamManager;
    private HttpServer server;

    public StreamingApi(StreamManager streamManager) {
        this.streamManager = streamManager;
    }

    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", new HealthHandler());
        server.createContext("/version", new VersionHandler());
        server.createContext("/stream/status", new StatusHandler());
        server.createContext("/stream/metrics", new MetricsHandler());
        server.createContext("/stream/start", new StartHandler());
        server.createContext("/stream/stop", new StopHandler());
        server.createContext("/stream/output", new OutputHandler());
        server.createContext("/stream/run-sample", new RunSampleHandler());
        server.setExecutor(null);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void writeJson(HttpExchange exchange, int status, JSONObject body) throws IOException {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    private class HealthHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            JSONObject json = new JSONObject();
            boolean healthy = streamManager != null && streamManager.getProcessor() != null;
            json.put("status", healthy ? "healthy" : "unhealthy");
            json.put("stream", streamManager.isRunning() ? "available" : "stopped");
            json.put("processor", healthy ? "ready" : "unavailable");
            writeJson(exchange, 200, json);
        }
    }

    private class VersionHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            VersionInfo info = new VersionInfo(
                    streamManager.getConfig().getFrontendJava(),
                    streamManager.getConfig().getBackendJava(),
                    streamManager.getConfig().getBranch(),
                    streamManager.isRunning() ? "ready" : "stopped");
            writeJson(exchange, 200, info.toJson());
        }
    }

    private class StatusHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            StreamingMetrics metrics = streamManager.getMetrics();
            JSONObject json = new JSONObject();
            json.put("status", streamManager.isRunning() ? "running" : "stopped");
            json.put("event_count", metrics.getEventsReceived());
            json.put("processed_count", metrics.getEventsProcessed());
            json.put("failed_count", metrics.getEventsFailed());
            json.put("partition_count", streamManager.getPartitionManager().getPartitionCount());
            json.put("last_processed_event", streamManager.getProcessor().getLastProcessedEventId());
            json.put("checkpoint", streamManager.getCheckpointManager().exists());
            writeJson(exchange, 200, json);
        }
    }

    private class MetricsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            writeJson(exchange, 200, streamManager.getMetrics().toJson());
        }
    }

    private class StartHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            streamManager.start();
            JSONObject json = new JSONObject();
            json.put("status", "started");
            writeJson(exchange, 200, json);
        }
    }

    private class StopHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            streamManager.stop();
            JSONObject json = new JSONObject();
            json.put("status", "stopped");
            writeJson(exchange, 200, json);
        }
    }

    private class OutputHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            JSONObject json = new JSONObject();
            json.put("results", streamManager.getStreamOutput().toJsonArray());
            writeJson(exchange, 200, json);
        }
    }

    private class RunSampleHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            File sample = resolveSampleEvents();
            int accepted = streamManager.runSamplePipeline(sample.getPath());
            JSONObject json = new JSONObject();
            json.put("accepted", accepted);
            json.put("metrics", streamManager.getMetrics().toJson());
            json.put("results", streamManager.getStreamOutput().toJsonArray());
            writeJson(exchange, 200, json);
        }
    }

    private static File resolveSampleEvents() {
        File direct = new File("data/sample-events.json");
        if (direct.isFile()) {
            return direct.getAbsoluteFile();
        }
        File dir = new File(System.getProperty("user.dir")).getAbsoluteFile();
        while (dir != null) {
            File candidate = new File(dir, "data/sample-events.json");
            if (candidate.isFile()) {
                return candidate;
            }
            dir = dir.getParentFile();
        }
        return direct.getAbsoluteFile();
    }
}
