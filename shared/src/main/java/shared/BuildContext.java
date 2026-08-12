package shared;

/**
 * Captures build/runtime context for validation and reporting.
 */
public class BuildContext {
    private String branch;
    private String frontendJava;
    private String backendJava;
    private boolean versionValid;

    public BuildContext(String branch, String frontendJava, String backendJava, boolean versionValid) {
        this.branch = branch;
        this.frontendJava = frontendJava;
        this.backendJava = backendJava;
        this.versionValid = versionValid;
    }

    public String getBranch() {
        return branch;
    }

    public String getFrontendJava() {
        return frontendJava;
    }

    public String getBackendJava() {
        return backendJava;
    }

    public boolean isVersionValid() {
        return versionValid;
    }
}
