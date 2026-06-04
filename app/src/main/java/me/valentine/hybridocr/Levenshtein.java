package me.valentine.hybridocr;

public class Levenshtein {

    private Levenshtein() {
    }

    public static int distance(String s1, String s2) {
        int len1 = s1.length();
        int len2 = s2.length();
        int[][] dp = new int[len1 + 1][len2 + 1];
        for (int i = 0; i <= len1; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= len2; j++) {
            dp[0][j] = j;
        }
        for (int i = 1; i <= len1; i++) {
            for (int j = 1; j <= len2; j++) {
                int cost = (s1.charAt(i - 1) == s2.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }
        return dp[len1][len2];
    }

    public static double cer(String predicted, String groundTruth) {
        if (groundTruth.isEmpty()) {
            return 0.0;
        }
        return (double) distance(predicted, groundTruth) / groundTruth.length();
    }

    public static double wer(String predicted, String groundTruth) {
        String[] predWords = predicted.split("\\s+");
        String[] gtWords = groundTruth.split("\\s+");
        int len1 = predWords.length;
        int len2 = gtWords.length;
        int[][] dp = new int[len1 + 1][len2 + 1];
        for (int i = 0; i <= len1; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= len2; j++) {
            dp[0][j] = j;
        }
        for (int i = 1; i <= len1; i++) {
            for (int j = 1; j <= len2; j++) {
                int cost = predWords[i - 1].equals(gtWords[j - 1]) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }
        if (len2 == 0) {
            return 0.0;
        }
        return (double) dp[len1][len2] / len2;
    }
}
