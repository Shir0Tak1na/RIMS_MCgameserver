package io.github.shir0tak1na.rims.api.runtime;

import java.util.Objects;

/**
 * Deterministic rejection of a runtime-data draft.
 *
 * <p>The snapshot compilers are total with respect to malformed data: they either
 * return a completely validated immutable value or throw this exception before
 * exposing any partially compiled object. Programmer errors such as a null
 * top-level argument or a null member passed to a strict value constructor are
 * reported with {@link NullPointerException}; invalid hashes and publication
 * labels use {@link IllegalArgumentException}.
 */
public final class DataValidationException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    private final DataValidationError error;
    private final String path;

    /**
     * Creates a validation failure for another validator implementation.
     *
     * @param error stable code, never null
     * @param path logical field path, never null
     * @param detail human-readable diagnostic, never null
     */
    public DataValidationException(DataValidationError error, String path, String detail) {
        super(Objects.requireNonNull(error, "error").name()
                + " at " + Objects.requireNonNull(path, "path")
                + ": " + Objects.requireNonNull(detail, "detail"));
        this.error = error;
        this.path = path;
    }

    /** Typed stable error code. */
    public DataValidationError error() {
        return error;
    }

    /** Stable wire/log spelling of {@link #error()}. */
    public String code() {
        return error.name();
    }

    /**
     * Logical location of the rejected input, for example {@code config.ticks} or
     * {@code rims:a.entries[0].weight}. The path grammar is versioned with this contract.
     */
    public String path() {
        return path;
    }
}
