package me.valentine.hybridocr;

import android.graphics.Rect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class LayoutBuilder {

    private LayoutBuilder() {
    }

    public static List<List<Rect>> groupIntoLines(List<Rect> boxes) {
        List<Rect> sorted = new ArrayList<>(boxes);
        sorted.sort(Comparator.comparingInt((Rect r) -> r.top).thenComparingInt(r -> r.left));

        List<List<Rect>> lines = new ArrayList<>();
        List<Rect> currentLine = new ArrayList<>();

        for (Rect r : sorted) {
            if (currentLine.isEmpty()) {
                currentLine.add(r);
                continue;
            }

            Rect last = currentLine.get(currentLine.size() - 1);
            int threshold = Math.max(1, last.height() / 2);
            if (Math.abs(r.top - last.top) < threshold) {
                currentLine.add(r);
            } else {
                lines.add(currentLine);
                currentLine = new ArrayList<>();
                currentLine.add(r);
            }
        }

        if (!currentLine.isEmpty()) {
            lines.add(currentLine);
        }
        return lines;
    }

    public static List<Rect> sortByLeft(List<Rect> line) {
        List<Rect> sorted = new ArrayList<>(line);
        sorted.sort(Comparator.comparingInt(r -> r.left));
        return sorted;
    }
}
