package com.fgiannesini.web;

import com.fgiannesini.Progress;

public record WordDto(long id, String value, boolean portuguese, Progress progress, String example) {
}
