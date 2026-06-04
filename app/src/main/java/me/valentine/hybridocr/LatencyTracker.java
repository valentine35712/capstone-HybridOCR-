package me.valentine.hybridocr;

import java.util.HashMap;
import java.util.Map;

public class LatencyTracker {

    private final Map<String, Long> startTimes = new HashMap<>();
    private final Map<String, Long> latencies = new HashMap<>();

    public void start(String stage) {
        startTimes.put(stage, System.nanoTime());
    }

    public void stop(String stage) {
        Long start = startTimes.get(stage);
        if (start != null) {
            long latency = System.nanoTime() - start;
            latencies.put(stage, latency);
        }
    }

    public long getLatency(String stage) {
        return latencies.getOrDefault(stage, 0L);
    }

    public Map<String, Long> getAllLatencies() {
        return new HashMap<>(latencies);
    }

    public void reset() {
        startTimes.clear();
        latencies.clear();
    }
}
