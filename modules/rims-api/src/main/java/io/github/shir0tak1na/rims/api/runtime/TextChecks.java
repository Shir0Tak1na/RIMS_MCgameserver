package io.github.shir0tak1na.rims.api.runtime;

/** Internal text rules shared by canonical snapshots and publication labels. */
final class TextChecks {
    private TextChecks() {
    }

    /** Returns true when every surrogate in the string is part of a valid pair. */
    static boolean isWellFormed(String value) {
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (Character.isHighSurrogate(current)) {
                if (i + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(i + 1))) {
                    return false;
                }
                i++;
            } else if (Character.isLowSurrogate(current)) {
                return false;
            }
        }
        return true;
    }
}
