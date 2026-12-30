package io.github.shir0tak1na.rims.spike.pinning;

/** Deterministic validation failure with a machine-readable code and data path. */
public final class CatalogValidationException extends IllegalArgumentException {
    private final String code;
    private final String path;

    public CatalogValidationException(String code, String path, String detail) {
        super(code + " at " + path + ": " + detail);
        this.code = code;
        this.path = path;
    }

    public String code() {
        return code;
    }

    public String path() {
        return path;
    }
}
