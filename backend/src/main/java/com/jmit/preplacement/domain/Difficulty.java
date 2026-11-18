package com.jmit.preplacement.domain;

/**
 * The three practice levels. The weight says how much each level contributes to a topic's score
 * when the topic has levels (weights add up to 100). Advanced counts most because it is what
 * placement tests actually look like.
 */
public enum Difficulty {
    BEGINNER(20), INTERMEDIATE(30), ADVANCED(50);

    private final int weight;

    Difficulty(int weight) { this.weight = weight; }

    public int weight() { return weight; }
}
