package frontend;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Builds a modern HTML streaming dashboard from live backend data.
 */
public class StreamingDashboard {
    private final StreamingClient client;
    private final String frontendJava;
    private final String backendJava;
    private final String branch;

    public StreamingDashboard(StreamingClient client, String frontendJava, String backendJava, String branch) {
        this.client = client;
        this.frontendJava = frontendJava;
        this.backendJava = backendJava;
        this.branch = branch;
    }

    public String renderHtml() throws Exception {
        JSONObject health = client.getHealth();
        JSONObject version = client.getVersion();
        JSONObject status = client.getStatus();
        JSONObject metrics = client.getMetrics();
        JSONObject output = client.getOutput();
        JSONArray results = output.optJSONArray("results");
        if (results == null) {
            results = new JSONArray();
        }

        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < results.length(); i++) {
            JSONObject row = results.getJSONObject(i);
            rows.append("<tr>")
                    .append("<td>").append(escape(row.optString("window"))).append("</td>")
                    .append("<td>").append(escape(row.optString("group_key"))).append("</td>")
                    .append("<td>").append(row.optLong("event_count")).append("</td>")
                    .append("<td>").append(row.optDouble("total_value")).append("</td>")
                    .append("</tr>");
        }
        if (results.length() == 0) {
            rows.append("<tr><td colspan=\"4\">No window results yet. Click Run Sample Stream.</td></tr>");
        }

        return "<!DOCTYPE html>\n"
                + "<html lang=\"en\">\n"
                + "<head>\n"
                + "<meta charset=\"utf-8\"/>\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"/>\n"
                + "<title>Streaming Dashboard</title>\n"
                + "<style>\n"
                + ":root{--bg:#0f172a;--panel:#111827;--line:#1f2937;--text:#e5e7eb;--muted:#94a3b8;"
                + "--accent:#38bdf8;--ok:#34d399;--warn:#fbbf24;--bad:#f87171;}\n"
                + "*{box-sizing:border-box}body{margin:0;font-family:Segoe UI,Arial,sans-serif;"
                + "background:radial-gradient(circle at top,#1e293b,#0f172a 55%);color:var(--text);}\n"
                + "header{padding:28px 32px 12px}h1{margin:0;font-size:1.8rem;letter-spacing:.02em}\n"
                + ".sub{color:var(--muted);margin-top:6px}.grid{display:grid;"
                + "grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:14px;padding:16px 32px}\n"
                + ".card{background:linear-gradient(180deg,#111827,#0b1220);border:1px solid var(--line);"
                + "border-radius:14px;padding:16px;box-shadow:0 10px 30px rgba(0,0,0,.25)}\n"
                + ".label{color:var(--muted);font-size:.8rem;text-transform:uppercase;letter-spacing:.08em}\n"
                + ".value{font-size:1.4rem;margin-top:8px;font-weight:600}.ok{color:var(--ok)}.bad{color:var(--bad)}\n"
                + ".actions{padding:8px 32px 24px;display:flex;gap:10px;flex-wrap:wrap}\n"
                + "button{background:var(--accent);color:#04111c;border:0;border-radius:10px;padding:10px 16px;"
                + "font-weight:700;cursor:pointer}button.secondary{background:#334155;color:var(--text)}\n"
                + "table{width:calc(100% - 64px);margin:0 32px 32px;border-collapse:collapse;background:#0b1220;"
                + "border:1px solid var(--line);border-radius:12px;overflow:hidden}\n"
                + "th,td{padding:12px 14px;border-bottom:1px solid var(--line);text-align:left}\n"
                + "th{color:var(--muted);font-size:.8rem;text-transform:uppercase}\n"
                + ".meta{padding:0 32px 24px;color:var(--muted);font-size:.95rem}\n"
                + "</style>\n"
                + "</head>\n"
                + "<body>\n"
                + "<header><h1>Streaming Dashboard</h1>"
                + "<div class=\"sub\">Java Big Data Streaming Framework</div></header>\n"
                + "<div class=\"grid\">\n"
                + card("Stream Status", status.optString("status", "unknown"),
                "running".equalsIgnoreCase(status.optString("status")) ? "ok" : "bad")
                + card("Health", health.optString("status", "unknown"),
                "healthy".equalsIgnoreCase(health.optString("status")) ? "ok" : "bad")
                + card("Events Received", String.valueOf(metrics.optLong("events_received")), "")
                + card("Events Processed", String.valueOf(metrics.optLong("events_processed")), "")
                + card("Events Failed", String.valueOf(metrics.optLong("events_failed")), "")
                + card("Filtered", String.valueOf(metrics.optLong("filtered_events")), "")
                + card("Windows", String.valueOf(metrics.optLong("window_count")), "")
                + card("Dead Letters", String.valueOf(metrics.optLong("dead_letter_count")), "")
                + card("Retries", String.valueOf(metrics.optLong("retry_count")), "")
                + card("Partitions", String.valueOf(status.optLong("partition_count")), "")
                + card("Processing Rate", String.format("%.2f/s", metrics.optDouble("processing_rate")), "")
                + card("Checkpoint", String.valueOf(status.optBoolean("checkpoint")), "")
                + "</div>\n"
                + "<div class=\"actions\">"
                + "<form method=\"POST\" action=\"/action/run\"><button type=\"submit\">Run Sample Stream</button></form>"
                + "<form method=\"POST\" action=\"/action/start\"><button class=\"secondary\" type=\"submit\">Start</button></form>"
                + "<form method=\"POST\" action=\"/action/stop\"><button class=\"secondary\" type=\"submit\">Stop</button></form>"
                + "<form method=\"GET\" action=\"/\"><button class=\"secondary\" type=\"submit\">Refresh</button></form>"
                + "</div>\n"
                + "<div class=\"meta\">Frontend Java: <strong>" + escape(frontendJava)
                + "</strong> | Backend Java: <strong>" + escape(backendJava)
                + "</strong> | Branch: <strong>" + escape(branch)
                + "</strong> | Backend URL: <strong>" + escape(client.getBaseUrl())
                + "</strong> | App: <strong>" + escape(version.optString("application"))
                + "</strong></div>\n"
                + "<table><thead><tr><th>Window</th><th>Key</th><th>Count</th><th>Total Value</th></tr></thead>"
                + "<tbody>" + rows + "</tbody></table>\n"
                + "</body></html>";
    }

    public String renderText() throws Exception {
        JSONObject status = client.getStatus();
        JSONObject metrics = client.getMetrics();
        return "status=" + status.optString("status")
                + " received=" + metrics.optLong("events_received")
                + " processed=" + metrics.optLong("events_processed")
                + " failed=" + metrics.optLong("events_failed")
                + " fe=" + frontendJava
                + " be=" + backendJava
                + " branch=" + branch;
    }

    private static String card(String label, String value, String css) {
        return "<div class=\"card\"><div class=\"label\">" + escape(label)
                + "</div><div class=\"value " + css + "\">" + escape(value) + "</div></div>\n";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
