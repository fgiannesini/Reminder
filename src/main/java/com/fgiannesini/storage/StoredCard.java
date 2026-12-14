package com.fgiannesini.storage;

import com.fgiannesini.Example;

public record StoredCard(long id, WordKey key, Example example) {
}
