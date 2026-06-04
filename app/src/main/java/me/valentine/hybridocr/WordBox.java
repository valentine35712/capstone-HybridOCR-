package me.valentine.hybridocr;

public class WordBox {

    private final String text;
    private final float left;
    private final float top;
    private final float right;
    private final float bottom;

    public WordBox(String text, float left, float top, float right, float bottom) {
        this.text = text;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    public String getText() {
        return text;
    }

    public float getLeft() {
        return left;
    }

    public float getTop() {
        return top;
    }

    public float getRight() {
        return right;
    }

    public float getBottom() {
        return bottom;
    }
}
