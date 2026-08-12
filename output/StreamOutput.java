package output;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.json.JSONArray;

import shared.ProcessingResult;

/**
 * Stores and exposes processed stream results.
 */
public class StreamOutput {
    private final CopyOnWriteArrayList<ProcessingResult> results =
            new CopyOnWriteArrayList<ProcessingResult>();

    public void publish(ProcessingResult result) {
        results.add(result);
    }

    public List<ProcessingResult> getResults() {
        return Collections.unmodifiableList(new ArrayList<ProcessingResult>(results));
    }

    public JSONArray toJsonArray() {
        JSONArray array = new JSONArray();
        for (ProcessingResult result : results) {
            array.put(result.toJson());
        }
        return array;
    }

    public void clear() {
        results.clear();
    }

    public int size() {
        return results.size();
    }
}
