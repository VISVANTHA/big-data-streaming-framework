package frontend;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import org.json.JSONObject;

/**
 * HTTP client used by the streaming dashboard to call the backend API.
 */
public class StreamingClient {
    private final String baseUrl;

    public StreamingClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public JSONObject getHealth() throws Exception {
        return get("/health");
    }

    public JSONObject getVersion() throws Exception {
        return get("/version");
    }

    public JSONObject getStatus() throws Exception {
        return get("/stream/status");
    }

    public JSONObject getMetrics() throws Exception {
        return get("/stream/metrics");
    }

    public JSONObject getOutput() throws Exception {
        return get("/stream/output");
    }

    public JSONObject startStream() throws Exception {
        return post("/stream/start");
    }

    public JSONObject stopStream() throws Exception {
        return post("/stream/stop");
    }

    public JSONObject runSample() throws Exception {
        return post("/stream/run-sample");
    }

    public JSONObject get(String path) throws Exception {
        return request("GET", path);
    }

    public JSONObject post(String path) throws Exception {
        return request("POST", path);
    }

    private JSONObject request(String method, String path) throws Exception {
        URL url = new URL(baseUrl + path);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(10000);
        int code = connection.getResponseCode();
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                code >= 400 ? connection.getErrorStream() : connection.getInputStream(),
                StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        connection.disconnect();
        if (code >= 400) {
            throw new IllegalStateException("HTTP " + code + ": " + sb.toString());
        }
        return new JSONObject(sb.toString());
    }

    public String getBaseUrl() {
        return baseUrl;
    }
}
