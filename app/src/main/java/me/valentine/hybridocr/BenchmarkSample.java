package me.valentine.hybridocr;
public class BenchmarkSample {
    private final String groundTruth;
    private final String predicted;
    private final long timeMs;
    public BenchmarkSample(String groundTruth, String predicted, long timeMs) {
        this.groundTruth = groundTruth;
        this.predicted = predicted;
        this.timeMs = timeMs;
    }
    public String getGroundTruth() {
        return groundTruth;
    }
    public String getPredicted() {
        return predicted;
    }
    public long getTimeMs() {
        return timeMs;
    }
}
