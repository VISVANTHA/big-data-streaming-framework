package backend;

import java.io.File;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import partitioning.PartitionRouter;
import shared.Event;
import shared.ProcessingResult;
import shared.StreamConfiguration;
import streaming.EventProducer;

public class StreamManagerTest {
    @Test
    public void pipelineFiltersTransformsAggregatesAndCheckpoints() throws Exception {
        StreamConfiguration config = StreamConfiguration.load(TestPaths.path("config/streaming.properties"));
        config.setBranch("Java_FE8_BE11");
        File checkpoint = new File(config.getCheckpointDir(), "stream.checkpoint");
        if (checkpoint.exists()) {
            checkpoint.delete();
        }

        StreamManager manager = new StreamManager(config);
        manager.start();
        int accepted = manager.runSamplePipeline(TestPaths.path("fixtures/sample/input-events.json"));
        Assert.assertEquals(5, accepted);
        Assert.assertEquals(3L, manager.getMetrics().getEventsProcessed());
        Assert.assertEquals(2L, manager.getMetrics().getFilteredEvents());
        Assert.assertTrue(manager.getCheckpointManager().exists());
        Assert.assertTrue(manager.getStreamOutput().size() > 0);

        double total = 0.0;
        for (ProcessingResult result : manager.getStreamOutput().getResults()) {
            total += result.getTotalValue();
        }
        Assert.assertEquals(225.5, total, 0.001);
    }

    @Test
    public void partitionRoutingIsStable() {
        PartitionRouter router = new PartitionRouter(3);
        int first = router.route("customer-001");
        int second = router.route("customer-001");
        Assert.assertEquals(first, second);
        Assert.assertTrue(first >= 0 && first < 3);
    }

    @Test
    public void retryThenDeadLetterOnPermanentFailure() throws Exception {
        StreamConfiguration config = StreamConfiguration.load(TestPaths.path("config/streaming.properties"));
        StreamManager manager = new StreamManager(config);
        manager.start();
        manager.getProcessor().enableForcePermanentFail();
        List<Event> events = new EventProducer().generateSample().subList(0, 1);
        manager.getEventManager().ingestAll(events);
        manager.getProcessor().process(manager.getConsumer().consumeAll());
        Assert.assertTrue(manager.getMetrics().getDeadLetterCount() >= 1);
        Assert.assertTrue(manager.getMetrics().getRetryCount() >= 1);
    }

    @Test
    public void checkpointRestoreContinuesState() throws Exception {
        StreamConfiguration config = StreamConfiguration.load(TestPaths.path("config/streaming.properties"));
        StreamManager first = new StreamManager(config);
        first.start();
        first.runSamplePipeline(TestPaths.path("fixtures/sample/input-events.json"));
        String lastId = first.getStreamState().getLastProcessedEventId();
        long seq = first.getStreamState().getLastSequence();

        StreamManager second = new StreamManager(config);
        second.start();
        Assert.assertEquals(lastId, second.getStreamState().getLastProcessedEventId());
        Assert.assertEquals(seq, second.getStreamState().getLastSequence());
    }
}
