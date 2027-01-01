package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

/**
 * Locks the colour layer of the operator feedback: every renderer sets exactly one colour and never
 * changes a character of the string a {@code Rims*Format} produced, so the wording tests keep their
 * value and an operator still greps the same text.
 */
class RimsFeedbackTest {
    /** The draw failure line is a refusal: red, and not one character different. */
    @Test void drawFailureLineIsRedAndKeepsItsWording() {
        String line = RimsLootFormat.drawFailedLine(2, "pool rims:pubb/draw is empty");
        Component rendered = RimsFeedback.failure(line);
        assertEquals(line, rendered.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.RED), rendered.getStyle().getColor());
    }

    /** A degraded mapgen pass is a partial success: yellow, with the counters untouched. */
    @Test void degradedMapgenLineIsYellowAndKeepsItsCounters() {
        BuildReport degraded = new BuildReport(42L, List.of(
                SlotOutcome.placed("rims:blue", new TemplateSize(5, 3, 5)),
                SlotOutcome.failed("rims:green", SlotOutcome.Stage.LOAD, "template not found",
                        TemplateSize.ZERO)));
        String line = RimsMapgenFormat.builtLine(degraded);
        assertTrue(line.contains("state=degraded"), () -> line);
        Component rendered = RimsFeedback.warning(line);
        assertEquals(line, rendered.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.YELLOW), rendered.getStyle().getColor());
    }

    /** A complete mapgen pass is a success: green, same counters. */
    @Test void completeMapgenLineIsGreen() {
        BuildReport built = new BuildReport(43L, List.of(
                SlotOutcome.placed("rims:blue", new TemplateSize(5, 3, 5)),
                SlotOutcome.skipped("rims:green", new TemplateSize(4, 3, 4))));
        String line = RimsMapgenFormat.builtLine(built);
        assertTrue(line.contains("state=built"), () -> line);
        Component rendered = RimsFeedback.success(line);
        assertEquals(line, rendered.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), rendered.getStyle().getColor());
    }

    /** The second and third {@code /pubbgame status} lines are detail: gray, wording untouched. */
    @Test void statusDetailLinesAreGray() {
        for (String line : List.of(RimsMatchFormat.arenaStatusLine(true, 3),
                RimsMatchFormat.arenaResetLine(null), RimsMapgenFormat.statusLine(null))) {
            Component rendered = RimsFeedback.detail(line);
            assertEquals(line, rendered.getString());
            assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), rendered.getStyle().getColor());
        }
    }

    /**
     * The public {@code [PUBB]} elimination line is player-visible chat, so it carries its own
     * colour: red, with the wording - including the legacy prefix - untouched.
     */
    @Test void eliminationAnnouncementIsRedAndKeepsItsWording() {
        String line = RimsMatchFormat.eliminationBroadcast("RyuTak1");
        assertEquals("[PUBB] RyuTak1 被淘汰", line);
        Component rendered = RimsFeedback.eliminationAnnouncement(line);
        assertEquals(line, rendered.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.RED), rendered.getStyle().getColor());
    }

    /** A usage line is help: gold, wording untouched. */
    @Test void helpLineIsGold() {
        String line = RimsTickFormat.helpLine();
        Component rendered = RimsFeedback.help(line);
        assertEquals(line, rendered.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), rendered.getStyle().getColor());
    }

    /**
     * A draw that landed but skipped a modifier keeps a green head and turns only the {@code [!...]}
     * tail red; the line still reads exactly the plain five-argument draw line.
     */
    @Test void skippedModifierSuffixIsRedWhileTheDrawLineStaysGreen() {
        List<LootModifierApplier.Skip> skips = List.of(new LootModifierApplier.Skip(
                "enchant_randomly #rims:weapon l1..1", EnchantOutcome.NO_COMPATIBLE));
        List<String> modifiers = List.of("minecraft:sharpness=3");
        String head = RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, modifiers);
        String suffix = RimsLootFormat.skipSuffix(skips);
        Component rendered = RimsFeedback.successWithFailureSuffix(head, suffix);
        assertEquals(RimsLootFormat.drawLine(1, "minecraft:diamond_sword", 1, modifiers, skips),
                rendered.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), rendered.getStyle().getColor());
        assertEquals(1, rendered.getSiblings().size(), () -> rendered.getSiblings().toString());
        Component tail = rendered.getSiblings().getFirst();
        assertEquals(suffix, tail.getString());
        assertEquals(" [!enchant_randomly #rims:weapon l1..1 -> no compatible member]", tail.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.RED), tail.getStyle().getColor());
    }

    /** A draw without a skipped modifier stays one green line with no tail. */
    @Test void drawWithoutSkipsHasNoRedTail() {
        String head = RimsLootFormat.drawLine(3, "minecraft:stick", 2, List.of());
        Component rendered = RimsFeedback.successWithFailureSuffix(head, RimsLootFormat.skipSuffix(List.of()));
        assertEquals(head, rendered.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), rendered.getStyle().getColor());
        assertTrue(rendered.getSiblings().isEmpty(), () -> rendered.getSiblings().toString());
    }
}
