package io.github.shir0tak1na.rims.core;

import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Colour vocabulary of the chat the mod writes: the operator feedback and the public round
 * announcements.
 *
 * <p>The wording stays in the {@code Rims*Format} classes: every renderer here takes the exact string
 * such a format produced, so the text of a chat line is unchanged and the format tests keep pinning
 * it. Only the style is added, one colour per meaning:</p>
 *
 * <ul>
 *   <li>{@link #success} green: the action happened;</li>
 *   <li>{@link #warning} yellow: it happened only partly, or a fallback stood in;</li>
 *   <li>{@link #failure} red: the action was refused, rejected or the input was invalid;</li>
 *   <li>{@link #detail} gray: a secondary diagnostic line of an answer already reported;</li>
 *   <li>{@link #help} gold: the usage line of a command.</li>
 * </ul>
 *
 * <p>A line that is one success plus one failure detail - a draw that landed but skipped a modifier -
 * keeps a green head and renders its trailing {@code [!...]} suffix red through
 * {@link #successWithFailureSuffix(String, String)}.</p>
 *
 * <p>The public round chat - the {@code [PUBB]} announcements - uses the same palette instead of the
 * client's default white: an elimination is red, because the round just lost a participant. The
 * other announcements follow the same rule when they are added (a victory and a join green, a
 * leave during the round yellow); only {@link #eliminationAnnouncement(String)} exists today.</p>
 */
final class RimsFeedback {
    /** One meaning per colour, so the mapping lives in one place instead of at every call site. */
    enum Tone {
        SUCCESS(ChatFormatting.GREEN),
        WARNING(ChatFormatting.YELLOW),
        FAILURE(ChatFormatting.RED),
        DETAIL(ChatFormatting.GRAY),
        HELP(ChatFormatting.GOLD);

        private final ChatFormatting color;

        Tone(ChatFormatting color) {
            this.color = color;
        }

        /** Vanilla colour this tone renders with. */
        ChatFormatting color() {
            return color;
        }
    }

    private RimsFeedback() {
    }

    /** The action happened. */
    static Component success(String text) {
        return of(text, Tone.SUCCESS);
    }

    /** The action happened only partly, or a fallback stood in. */
    static Component warning(String text) {
        return of(text, Tone.WARNING);
    }

    /** The action was refused, rejected or its input was invalid. */
    static Component failure(String text) {
        return of(text, Tone.FAILURE);
    }

    /** A secondary diagnostic line of an answer already reported. */
    static Component detail(String text) {
        return of(text, Tone.DETAIL);
    }

    /** The usage line of a command. */
    static Component help(String text) {
        return of(text, Tone.HELP);
    }

    /**
     * A public round announcement: one elimination, red.
     *
     * <p>{@code [PUBB]} lines are round chat rather than command replies, but they are read in the
     * same chat window, so they carry their own colour: a bare literal renders white on the client,
     * and a white elimination is what the live server showed. The text - including the legacy
     * {@code [PUBB]} prefix and wording - is exactly the string {@link RimsMatchFormat} produced.</p>
     *
     * @param text the complete announcement line
     * @return the same text in the elimination colour
     */
    static Component eliminationAnnouncement(String text) {
        return of(text, Tone.FAILURE);
    }

    /**
     * Renders {@code text} unchanged - character for character - in the colour of {@code tone}.
     *
     * @param text the complete line a {@code Rims*Format} method produced
     * @param tone the meaning of that line
     * @return the same text with only its colour set
     */
    static Component of(String text, Tone tone) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(tone, "tone");
        return Component.literal(text).withStyle(tone.color());
    }

    /**
     * Renders {@code head} as a success and appends {@code suffix} verbatim in the failure colour, so
     * the rendered line still reads {@code head + suffix}. An empty suffix is simply a success.
     *
     * @param head the successful part of the line
     * @param suffix the failure detail that follows it, empty when nothing failed
     * @return a green head with an optional red tail
     */
    static Component successWithFailureSuffix(String head, String suffix) {
        Objects.requireNonNull(head, "head");
        MutableComponent line = Component.literal(head).withStyle(Tone.SUCCESS.color());
        if (suffix == null || suffix.isEmpty()) return line;
        return line.append(Component.literal(suffix).withStyle(Tone.FAILURE.color()));
    }
}
