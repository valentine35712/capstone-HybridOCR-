package me.valentine.hybridocr;
import org.junit.Test;
import static org.junit.Assert.*;
public class LevenshteinTest {
    @Test
    public void testDistance() {
        assertEquals(0, Levenshtein.distance("kitten", "kitten"));
        assertEquals(1, Levenshtein.distance("kitten", "kittens"));
        assertEquals(3, Levenshtein.distance("kitten", "sitting"));
    }
    @Test
    public void testCer() {
        assertEquals(0.0, Levenshtein.cer("hello", "hello"), 0.001);
        assertEquals(0.25, Levenshtein.cer("hello", "hell"), 0.001);
        assertEquals(1.0, Levenshtein.cer("a", "b"), 0.001);
    }
    @Test
    public void testWer() {
        assertEquals(0.0, Levenshtein.wer("hello world", "hello world"), 0.001);
        assertEquals(1.0, Levenshtein.wer("hello world", "hello"), 0.001);
        assertEquals(1.0, Levenshtein.wer("a b", "c d"), 0.001);
    }
}
