package me.valentine.hybridocr;
import org.junit.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;
public class CtcDecoderTest {
    @Test
    public void testGreedyDecode() {
        Map<Integer, String> vocab = new HashMap<>();
        vocab.put(0, ""); // blank
        vocab.put(1, "a");
        vocab.put(2, "b");
        vocab.put(3, "c");
        // Probabilities: time steps with max index
        float[][] probs = {
                {0.1f, 0.9f, 0.0f, 0.0f}, // a
                {0.1f, 0.8f, 0.1f, 0.0f}, // a
                {0.2f, 0.0f, 0.8f, 0.0f}, // b
                {0.1f, 0.0f, 0.0f, 0.9f}, // c
                {0.1f, 0.0f, 0.0f, 0.9f}  // c
        };
        String result = CtcDecoder.greedyDecode(probs, vocab);
        assertEquals("abc", result);
    }
    @Test
    public void testGreedyDecodeWithBlanks() {
        Map<Integer, String> vocab = new HashMap<>();
        vocab.put(0, "");
        vocab.put(1, "h");
        vocab.put(2, "e");
        vocab.put(3, "l");
        vocab.put(4, "o");
        float[][] probs = {
                {0.1f, 0.9f, 0.0f, 0.0f, 0.0f}, // h
                {0.1f, 0.0f, 0.9f, 0.0f, 0.0f}, // e
                {0.1f, 0.0f, 0.0f, 0.9f, 0.0f}, // l
                {0.1f, 0.0f, 0.0f, 0.9f, 0.0f}, // l
                {0.1f, 0.0f, 0.0f, 0.0f, 0.9f}  // o
        };
        String result = CtcDecoder.greedyDecode(probs, vocab);
        assertEquals("helo", result);
    }
}
