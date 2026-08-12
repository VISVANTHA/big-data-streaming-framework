package frontend;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import shared.StreamConfiguration;

/**
 * Frontend dashboard server that communicates with the backend API.
 */
public class FrontendApplication {
    public static void main(String[] args) throws Exception {
        String configPath = args.length > 0 ? args[0] : "config/streaming.properties";
        if (!new File(configPath).exists()) {
            throw new IllegalStateException("Missing config: " + configPath);
        }
        StreamConfiguration config = StreamConfiguration.load(configPath);
        String backendUrl = "http://127.0.0.1:" + config.getBackendPort();
        StreamingClient client = new StreamingClient(backendUrl);
        StreamingDashboard dashboard = new StreamingDashboard(
                client,
                config.getFrontendJava(),
                config.getBackendJava(),
                config.getBranch());

        HttpServer server = HttpServer.create(new InetSocketAddress(config.getFrontendPort()), 0);
        server.createContext("/", new DashboardHandler(dashboard));
        server.createContext("/action/run", new ActionHandler(client, true, false, false));
        server.createContext("/action/start", new ActionHandler(client, false, true, false));
        server.createContext("/action/stop", new ActionHandler(client, false, false, true));
        server.createContext("/health", new LocalHealthHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("Frontend listening on http://127.0.0.1:" + config.getFrontendPort());
        System.out.println("Backend API expected at " + backendUrl);
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static void write(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    private static class DashboardHandler implements HttpHandler {
        private final StreamingDashboard dashboard;

        DashboardHandler(StreamingDashboard dashboard) {
            this.dashboard = dashboard;
        }

        public void handle(HttpExchange exchange) throws IOException {
            try {
                write(exchange, 200, "text/html; charset=utf-8", dashboard.renderHtml());
            } catch (Exception ex) {
                write(exchange, 503, "text/html; charset=utf-8",
                        "<html><body><h1>Dashboard unavailable</h1><p>"
                                + ex.getMessage()
                                + "</p><p>Ensure backend is running.</p></body></html>");
            }
        }
    }

    private static class ActionHandler implements HttpHandler {
        private final StreamingClient client;
        private final boolean run;
        private final boolean start;
        private final boolean stop;

        ActionHandler(StreamingClient client, boolean run, boolean start, boolean stop) {
            this.client = client;
            this.run = run;
            this.start = start;
            this.stop = stop;
        }

        public void handle(HttpExchange exchange) throws IOException {
            try {
                if (run) {
                    client.runSample();
                } else if (start) {
                    client.startStream();
                } else if (stop) {
                    client.stopStream();
                }
            } catch (Exception ex) {
                write(exchange, 500, "text/plain; charset=utf-8", ex.getMessage());
                return;
            }
            redirect(exchange, "/");
        }
    }

    private static class LocalHealthHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            write(exchange, 200, "application/json; charset=utf-8",
                    "{\"status\":\"healthy\",\"component\":\"frontend\"}");
        }
    }
}
