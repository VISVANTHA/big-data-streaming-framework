package frontend;

import org.junit.Assert;
import org.junit.Test;

public class StreamingClientTest {
    @Test
    public void baseUrlNormalization() {
        StreamingClient client = new StreamingClient("http://127.0.0.1:8080/");
        Assert.assertEquals("http://127.0.0.1:8080", client.getBaseUrl());
    }
}
