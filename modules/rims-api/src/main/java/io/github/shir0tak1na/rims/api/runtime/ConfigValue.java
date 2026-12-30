package io.github.shir0tak1na.rims.api.runtime;

import java.util.Objects;

/**
 * Closed set of scalar configuration values in runtime data contracts v1.
 *
 * <p>Values are immutable and carry their type. In particular an integer, a
 * boolean and a string with the same textual rendering are distinct values and
 * produce distinct canonical encodings under {@link ConfigSnapshot}.
 */
public sealed interface ConfigValue
        permits ConfigValue.IntValue, ConfigValue.BoolValue, ConfigValue.StringValue {

    /** Signed 64-bit integer configuration value. */
    record IntValue(long value) implements ConfigValue {
    }

    /** Boolean configuration value. */
    record BoolValue(boolean value) implements ConfigValue {
    }

    /**
     * Unicode string configuration value.
     *
     * <p>Null is rejected eagerly. Length and Unicode well-formedness are checked
     * by {@link ConfigSnapshot#compile(java.util.Map)} so malformed external text
     * is reported as a typed {@link DataValidationException}.
     */
    record StringValue(String value) implements ConfigValue {
        public StringValue {
            Objects.requireNonNull(value, "value");
        }
    }
}
