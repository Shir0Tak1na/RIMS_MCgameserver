package io.github.shir0tak1na.rims.spike.items;

/** Typed reasons why a stack that claims RIMS identity cannot be accepted. */
public enum InvalidReason {
    MALFORMED_IDENTITY_ROOT,
    MISSING_FIELD,
    UNEXPECTED_FIELD,
    WRONG_FIELD_TYPE,
    INVALID_ITEM_ID,
    UNSUPPORTED_SCHEMA,
    INVALID_ATTRIBUTES,
    UNKNOWN_ITEM,
    CARRIER_MISMATCH,
    ATTRIBUTE_NOT_ALLOWED,
    COUNT_OUT_OF_RANGE,
    STACK_POLICY_MISMATCH
}
