package io.github.shir0tak1na.rims.spike.pinning;

/** Minimal typed configuration value for the version-pinning spike. */
public sealed interface ConfigValue permits ConfigValue.IntValue, ConfigValue.BoolValue, ConfigValue.StringValue {
    record IntValue(long value) implements ConfigValue {
    }

    record BoolValue(boolean value) implements ConfigValue {
    }

    record StringValue(String value) implements ConfigValue {
        public StringValue {
            if (value == null) {
                throw new IllegalArgumentException("String config value must not be null");
            }
        }
    }
}
