package backend;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;

import shared.StreamConfiguration;

public class StreamingApiTest {
    @Test
    public void healthVersionAndRunSampleEndpoints() throws Exception {
        StreamConfiguration config = StreamConfiguration.load(TestPaths.path("config/streaming.properties"));
        config.setBranch("Java_FE8_BE11");
        int port = 18080 + (int) (System.nanoTime() % 1000);
        StreamManager manager = new StreamManager(config);
        manager.start();
        StreamingApi api = new StreamingApi(manager);
        api.start(port);
        try {
            JSONObject health = get("http://127.0.0.1:" + port + "/health");
            Assert.assertEquals("healthy", health.getString("status"));

            JSONObject version = get("http://127.0.0.1:" + port + "/version");
            Assert.assertEquals(config.getFrontendJava(), version.getString("frontend_java"));
            Assert.assertEquals(config.getBackendJava(), version.getString("backend_java"));
            Assert.assertEquals("Java_FE8_BE11", version.getString("branch"));

            // Use fixture path via API sample file under repo root; change cwd for sample load
            System.setProperty("user.dir", TestPaths.root().getPath());
            JSONObject run = post("http://127.0.0.1:" + port + "/stream/run-sample");
            Assert.assertTrue(run.getInt("accepted") >= 1);

            JSONObject metrics = get("http://127.0.0.1:" + port + "/stream/metrics");
            Assert.assertTrue(metrics.getLong("events_processed") >= 1);
        } finally {
            api.stop();
            manager.stop();
        }
    }

    private static JSONObject get(String url) throws Exception {
        return request(url, "GET");
    }

    private static JSONObject post(String url) throws Exception {
        return request(url, "POST");
    }

    private static JSONObject request(String url, String method) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod(method);
        BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        connection.disconnect();
        return new JSONObject(sb.toString());
    }
}
