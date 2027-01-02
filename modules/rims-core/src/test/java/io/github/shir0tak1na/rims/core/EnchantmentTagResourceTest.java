package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Locks the bundled corrected enchantment groups, read back from the classpath exactly as the
 * dedicated server reads them out of the Mod JAR's {@code data/} directory.
 *
 * <p>The old hand-written datapack lost {@code silk_touch} and {@code fortune} completely, so the
 * membership of {@code pickaxe} and {@code weapon} is pinned here, not only the fact that a file
 * exists. Tools deliberately carry the melee-compatible trio {@code sharpness}/{@code fire_aspect}/
 * {@code knockback} (the compatibility filter keeps them off anything that cannot take them), and
 * {@code weapon} deliberately has no {@code looting} because PUBB only plays PvP. {@code curse} ships
 * as its own group so {@code enchant_curse} has a stable default target.
 */
class EnchantmentTagResourceTest {
    private static final String ROOT = "/data/rims/tags/enchantment/";
    private static final List<String> TOOLS = List.of("efficiency", "silk_touch", "fortune", "sharpness",
            "fire_aspect", "knockback", "unbreaking", "mending");
    private static final List<String> ARMOR = List.of("protection", "fire_protection", "blast_protection",
            "projectile_protection", "thorns", "unbreaking", "mending");
    private static final Map<String, List<String>> EXPECTED = expectedGroups();

    private static Map<String, List<String>> expectedGroups() {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        groups.put("weapon", List.of("sharpness", "fire_aspect", "knockback", "sweeping_edge",
                "unbreaking", "mending"));
        groups.put("pickaxe", TOOLS);
        groups.put("shovel", TOOLS);
        groups.put("hoe", TOOLS);
        groups.put("axe", List.of("efficiency", "sharpness", "fire_aspect", "knockback", "silk_touch",
                "fortune", "unbreaking", "mending"));
        groups.put("bow", List.of("power", "punch", "flame", "infinity", "unbreaking", "mending"));
        groups.put("crossbow", List.of("quick_charge", "multishot", "piercing", "unbreaking", "mending"));
        groups.put("trident", List.of("loyalty", "impaling", "riptide", "channeling", "unbreaking", "mending"));
        groups.put("mace", List.of("density", "breach", "wind_burst", "unbreaking", "mending"));
        groups.put("armor", ARMOR);
        groups.put("helmet", append(ARMOR, "respiration", "aqua_affinity"));
        groups.put("boots", append(ARMOR, "feather_falling", "depth_strider", "soul_speed"));
        // The legacy loot tables enchanted fishing rods through #rims:fishing_rod; the frozen
        // enchantment set has no such group, so the conversion dropped the modifier (the 18th unmapped
        // item). Shipping the group is the "add the tag" decision: the modifier now survives and the
        // rod can take its own enchantments.
        groups.put("fishing_rod", List.of("lure", "luck_of_the_sea", "unbreaking", "mending"));
        groups.put("curse", List.of("binding_curse", "vanishing_curse"));
        return groups;
    }

    private static List<String> append(List<String> base, String... extra) {
        List<String> values = new ArrayList<>(base);
        values.addAll(List.of(extra));
        return List.copyOf(values);
    }

    private static String read(String group) throws IOException {
        try (InputStream in = EnchantmentTagResourceTest.class.getResourceAsStream(ROOT + group + ".json")) {
            assertTrue(in != null, () -> "missing bundled enchantment tag " + ROOT + group + ".json");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String normalized(String json) {
        return json.replaceAll("\\s+", "");
    }

    /** Minimal strict reader for the one shape these files use: replace false plus a string array. */
    private static List<String> values(String json) {
        String compact = normalized(json);
        assertTrue(compact.startsWith("{\"replace\":false,\"values\":["), () -> compact);
        assertTrue(compact.endsWith("]}"), () -> compact);
        String body = compact.substring("{\"replace\":false,\"values\":[".length(), compact.length() - 2);
        List<String> values = new ArrayList<>();
        if (body.isEmpty()) return List.of();
        for (String part : body.split(",")) {
            assertTrue(part.startsWith("\"") && part.endsWith("\""), () -> "not a quoted id: " + part);
            values.add(part.substring(1, part.length() - 1));
        }
        return List.copyOf(values);
    }

    @Test void everyDocumentedGroupShipsAsANonReplacingEnchantmentTag() throws IOException {
        assertEquals(List.of("weapon", "pickaxe", "shovel", "hoe", "axe", "bow", "crossbow", "trident",
                "mace", "armor", "helmet", "boots", "fishing_rod", "curse"),
                List.copyOf(EXPECTED.keySet()));
        for (Map.Entry<String, List<String>> group : EXPECTED.entrySet()) {
            String json = read(group.getKey());
            assertTrue(normalized(json).startsWith("{\"replace\":false,\"values\":["),
                    () -> "enchantment tags must merge, not replace: " + group.getKey());
            assertEquals(group.getValue().stream().map(value -> "minecraft:" + value).toList(),
                    values(json));
        }
    }

    @Test void pickaxeShovelAndHoeCarryToolsAndTheMeleeCompatibleTrio() throws IOException {
        List<String> pickaxe = values(read("pickaxe"));
        for (String required : List.of("minecraft:efficiency", "minecraft:silk_touch", "minecraft:fortune",
                "minecraft:sharpness", "minecraft:fire_aspect", "minecraft:knockback",
                "minecraft:unbreaking", "minecraft:mending")) {
            assertTrue(pickaxe.contains(required), () -> required + " missing from " + pickaxe);
        }
        assertEquals(pickaxe, values(read("shovel")));
        assertEquals(pickaxe, values(read("hoe")));
        for (String tool : List.of("shovel", "hoe")) {
            List<String> members = values(read(tool));
            assertTrue(members.contains("minecraft:silk_touch"), tool);
            assertTrue(members.contains("minecraft:fortune"), tool);
            assertTrue(members.contains("minecraft:sharpness"), tool);
            assertTrue(members.contains("minecraft:fire_aspect"), tool);
            assertTrue(members.contains("minecraft:knockback"), tool);
        }
    }

    @Test void axeKeepsBothEfficiencyAndSharpness() throws IOException {
        List<String> axe = values(read("axe"));
        for (String required : List.of("minecraft:efficiency", "minecraft:sharpness", "minecraft:silk_touch",
                "minecraft:fortune", "minecraft:unbreaking", "minecraft:mending")) {
            assertTrue(axe.contains(required), () -> required + " missing from " + axe);
        }
    }

    @Test void weaponGroupContainsSharpnessFireAspectAndKnockback() throws IOException {
        List<String> weapon = values(read("weapon"));
        for (String required : List.of("minecraft:sharpness", "minecraft:fire_aspect", "minecraft:knockback",
                "minecraft:sweeping_edge", "minecraft:unbreaking", "minecraft:mending")) {
            assertTrue(weapon.contains(required), () -> required + " missing from " + weapon);
        }
        assertFalse(weapon.contains("minecraft:looting"), () -> weapon.toString());
    }

    @Test void curseGroupIsExactlyTheTwoVanillaCurses() throws IOException {
        assertEquals(List.of("minecraft:binding_curse", "minecraft:vanishing_curse"), values(read("curse")));
        for (String group : List.of("weapon", "pickaxe", "shovel", "hoe", "axe", "bow", "crossbow", "trident",
                "mace", "armor", "helmet", "boots")) {
            for (String value : values(read(group))) {
                assertFalse(value.endsWith("_curse"), () -> value + " must stay in the curse group only: " + group);
            }
        }
    }

    @Test void armorGroupDropsCursesAndHelmetBootsExtendIt() throws IOException {
        List<String> armor = values(read("armor"));
        assertFalse(armor.contains("minecraft:binding_curse"), () -> armor.toString());
        assertFalse(armor.contains("minecraft:vanishing_curse"), () -> armor.toString());
        assertFalse(armor.contains("minecraft:sharpness"), () -> armor.toString());
        for (String required : List.of("minecraft:protection", "minecraft:fire_protection",
                "minecraft:blast_protection", "minecraft:projectile_protection", "minecraft:thorns",
                "minecraft:unbreaking", "minecraft:mending")) {
            assertTrue(armor.contains(required), () -> required + " missing from " + armor);
        }
        List<String> helmet = values(read("helmet"));
        List<String> boots = values(read("boots"));
        assertTrue(helmet.containsAll(armor));
        assertTrue(boots.containsAll(armor));
        assertTrue(helmet.contains("minecraft:respiration") && helmet.contains("minecraft:aqua_affinity"));
        assertTrue(boots.contains("minecraft:feather_falling") && boots.contains("minecraft:depth_strider")
                && boots.contains("minecraft:soul_speed"));
        assertFalse(helmet.contains("minecraft:feather_falling"));
        assertFalse(boots.contains("minecraft:respiration"));
    }

    @Test void everyValueIsANamespacedEnchantmentId() throws IOException {
        Map<String, Boolean> seen = new LinkedHashMap<>();
        for (String group : EXPECTED.keySet()) {
            for (String value : values(read(group))) {
                assertTrue(value.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"), () -> value + " in " + group);
                assertTrue(value.startsWith("minecraft:"), () -> value + " in " + group);
                seen.put(value, true);
            }
        }
        assertTrue(seen.size() >= 18, () -> seen.toString());
    }
}
