package me.valentine.hybridocr;
import java.util.Map;
public class CtcDecoder {
    // BUG 3 FIX: blank is at index 80 (last class). The original had BLANK_INDEX = 0
    // which treated every character as a blank collapse, producing empty output always.
    private static final int BLANK_INDEX = 80;
    public static String greedyDecode(float[][] probabilities, Map<Integer, String> vocab) {
        StringBuilder sb   = new StringBuilder();
        int           prev = -1;
        for (float[] ts : probabilities) {
            int best = 0;
            for (int c = 1; c < ts.length; c++)
                if (ts[c] > ts[best]) best = c;
            if (best != BLANK_INDEX && best != prev) {
                String ch = vocab.get(best);
                if (ch != null) sb.append(ch);
            }
            prev = best;
        }
        return sb.toString();
    }
}