package com.fgiannesini;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

class MatchingTest {

    @Test
    void should_get_Matched_over_Not_Matched() {
        Assertions.assertEquals(Matching.MATCHED, Matching.from(List.of(Matching.MATCHED, Matching.NOT_MATCHED)));
    }

    @Test
    void should_get_Closed_over_Not_Matched() {
        Assertions.assertEquals(Matching.CLOSED, Matching.from(List.of(Matching.CLOSED, Matching.NOT_MATCHED)));
    }

    @Test
    void should_get_Closed_over_Almost() {
        Assertions.assertEquals(Matching.CLOSED, Matching.from(List.of(Matching.ALMOST, Matching.CLOSED)));
    }

    @Test
    void should_get_Almost_over_Not_Matched() {
        Assertions.assertEquals(Matching.ALMOST, Matching.from(List.of(Matching.NOT_MATCHED, Matching.ALMOST)));
    }

    @Test
    void should_get_Matched_over_Closed() {
        Assertions.assertEquals(Matching.MATCHED, Matching.from(List.of(Matching.CLOSED, Matching.MATCHED)));
    }
}