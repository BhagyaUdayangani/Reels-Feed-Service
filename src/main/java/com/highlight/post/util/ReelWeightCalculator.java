package com.highlight.post.util;

import com.highlight.post.enums.ProfileType;

public class ReelWeightCalculator {

    private static final double[] LIKE_WEIGHTS = {
            5.0,  // Club
            4.0,  // Player
            2.0,  // Sports Professionals
            0.1   // Fan
    };

    private static final double[] SHARE_WEIGHTS = {
            10.0,  // Club
            8.0,   // Player
            4.0,   // Sports Professionals
            0.2    // Fan
    };

    public static double calculateLikeWeight(int numReactions, ProfileType profileType) {
        return numReactions * LIKE_WEIGHTS[profileType.ordinal()];
    }

    public static double calculateShareWeight(int numShares, ProfileType profileType) {
        return numShares * SHARE_WEIGHTS[profileType.ordinal()];
    }
}
