package io.testsmell.model;

import java.util.Objects;

public record Location(int line, int column, String snippet) {

    public Location {
        if (line < 0) {
            throw new IllegalArgumentException("line must be >= 0");
        }
        if (column < 0) {
            throw new IllegalArgumentException("column must be >= 0");
        }
        snippet = Objects.requireNonNullElse(snippet, "");
    }
}
