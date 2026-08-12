package state;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Minimal file-based checkpoint for recovery demonstration.
 */
public class CheckpointManager {
    private final File checkpointFile;

    public CheckpointManager(String checkpointDir) {
        File dir = new File(checkpointDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        this.checkpointFile = new File(dir, "stream.checkpoint");
    }

    public void checkpoint(StreamState state) throws IOException {
        Properties props = new Properties();
        props.setProperty("lastEventId", state.getLastProcessedEventId() == null ? "" : state.getLastProcessedEventId());
        props.setProperty("lastSequence", String.valueOf(state.getLastSequence()));
        props.setProperty("timestamp", String.valueOf(state.getLastTimestamp()));
        props.setProperty("processedCount", String.valueOf(state.getProcessedCount()));
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(checkpointFile);
            props.store(out, "stream checkpoint");
        } finally {
            if (out != null) {
                out.close();
            }
        }
    }

    public boolean restore(StreamState state) throws IOException {
        if (!checkpointFile.exists()) {
            return false;
        }
        Properties props = new Properties();
        FileInputStream in = null;
        try {
            in = new FileInputStream(checkpointFile);
            props.load(in);
        } finally {
            if (in != null) {
                in.close();
            }
        }
        String eventId = props.getProperty("lastEventId", "");
        long sequence = Long.parseLong(props.getProperty("lastSequence", "0"));
        long timestamp = Long.parseLong(props.getProperty("timestamp", "0"));
        long processedCount = Long.parseLong(props.getProperty("processedCount", "0"));
        state.restore(eventId.isEmpty() ? null : eventId, sequence, timestamp, processedCount);
        return true;
    }

    public boolean exists() {
        return checkpointFile.exists();
    }

    public File getCheckpointFile() {
        return checkpointFile;
    }
}
