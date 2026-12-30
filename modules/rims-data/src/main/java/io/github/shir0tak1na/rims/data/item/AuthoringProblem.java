package io.github.shir0tak1na.rims.data.item;

import java.util.Objects;

/** One authoring diagnostic. Paths are JSONPath-like with a one-based source position where available. */
public record AuthoringProblem(String file, String path, int line, int column, String code, String message) {
    public AuthoringProblem {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        if (line < 1 || column < 1) throw new IllegalArgumentException("source positions are one-based");
    }

    public String format() {
        return file + ":" + line + ":" + column + " " + path + " [" + code + "] " + message;
    }
}
