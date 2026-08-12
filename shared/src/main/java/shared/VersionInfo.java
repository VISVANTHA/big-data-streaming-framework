package shared;

import org.json.JSONObject;

/**
 * Application and Java FE/BE version information.
 */
public class VersionInfo {
    private String application = "Java Big Data Streaming Framework";
    private String frontendJava;
    private String backendJava;
    private String branch;
    private String streaming;

    public VersionInfo(String frontendJava, String backendJava, String branch, String streaming) {
        this.frontendJava = frontendJava;
        this.backendJava = backendJava;
        this.branch = branch;
        this.streaming = streaming;
    }

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("application", application);
        json.put("frontend_java", frontendJava);
        json.put("backend_java", backendJava);
        json.put("branch", branch);
        json.put("streaming", streaming);
        return json;
    }

    public String getApplication() {
        return application;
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

    public String getStreaming() {
        return streaming;
    }
}
