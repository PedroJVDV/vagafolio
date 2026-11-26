package com.vagafolio.matcher.ai;

public record MatchEvaluation(int score, String reason) {

    public static int clampScore(int value) {
        return Math.max(0, Math.min(5, value));
    }
}
