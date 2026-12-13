package com.fgiannesini;

import java.util.Comparator;
import java.util.List;

public enum Matching {
    MATCHED(SmRepetition.MAX_QUALITY),
    CLOSED(SmRepetition.PASSING_QUALITY),
    // One letter away: the user gets a second attempt before being graded
    ALMOST(0),
    NOT_MATCHED(0);

    private final int quality;

    Matching(int quality) {
        this.quality = quality;
    }

    public int quality() {
        return quality;
    }

    // The best match wins: constants are declared from best to worst
    static Matching from(List<Matching> list) {
        return list.stream().min(Comparator.naturalOrder()).orElse(NOT_MATCHED);
    }
}
