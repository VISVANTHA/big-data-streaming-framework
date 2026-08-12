package partitioning;

/**
 * Routes event keys to stable partitions.
 */
public class PartitionRouter {
    private final int partitionCount;

    public PartitionRouter(int partitionCount) {
        if (partitionCount <= 0) {
            throw new IllegalArgumentException("partitionCount must be > 0");
        }
        this.partitionCount = partitionCount;
    }

    public int route(String key) {
        if (key == null) {
            return 0;
        }
        int hash = key.hashCode();
        if (hash == Integer.MIN_VALUE) {
            hash = 0;
        }
        return Math.abs(hash) % partitionCount;
    }

    public int getPartitionCount() {
        return partitionCount;
    }
}
