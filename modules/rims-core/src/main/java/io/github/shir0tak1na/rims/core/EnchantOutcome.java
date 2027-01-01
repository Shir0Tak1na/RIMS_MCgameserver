package io.github.shir0tak1na.rims.core;

/**
 * Why one enchantment modifier did or did not change the stack.
 *
 * <p>A single "skipped" flag is not enough for an operator: an empty group, a group whose members the
 * drawn item can never accept, and a group with a compatible member that the 32 with-replacement rolls
 * never drew are three different authoring problems. Reporting all three as "incompatible" hides the
 * roll budget behind a data error, so every roll reports exactly one of these values and the operator
 * wording follows from it.
 *
 * <p>{@link #label()} is the short chat wording; the server log carries the longer, item-specific
 * sentence. Wording is deliberately stable: operators grep it and tests pin it.
 */
enum EnchantOutcome {
    /** The modifier wrote its enchantment. */
    APPLIED("applied"),
    /** No enchantment registry is bound, so no group could be resolved. */
    NO_REGISTRY("no enchantment registry"),
    /** The referenced group is not registered on this server. */
    GROUP_UNRESOLVED("group not registered"),
    /** The group is registered but declares no member. */
    GROUP_EMPTY("group empty"),
    /** No member of the group can enchant the drawn item, so no roll could ever succeed. */
    NO_COMPATIBLE("no compatible member"),
    /** At least one member is compatible but the retry budget never drew it. */
    EXHAUSTED("not drawn in " + LootModifierApplier.MAX_RETRIES + " rolls"),
    /** {@code set_enchantments} named an enchantment id this server does not register. */
    UNKNOWN_ENCHANTMENT("unknown enchantment"),
    /** {@code enchant_curse} skipped because the entry already carries a curse of the global set. */
    CURSE_PRESENT("already cursed");

    private final String label;

    EnchantOutcome(String label) {
        this.label = label;
    }

    /** Short operator-facing wording of this outcome. */
    String label() {
        return label;
    }

    /** True when the modifier changed nothing. */
    boolean isFailure() {
        return this != APPLIED;
    }
}
