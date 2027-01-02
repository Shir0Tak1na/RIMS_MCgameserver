package cn.rims.loot;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * R.I.M.S. 特色武器 / 神器 / 自定义物品注册表：
 * - 内置原数据包 28 件特色神器与战术武器（含诸葛连弩、筑墙砖、SSG 8000、撬棍、影步、一瞬等）
 * - 支持通过 /rloot register <id> 将玩家当前手持任意装备持久化保存到 items.yml
 */
public final class RimsArtifactRegistry {
    private final RimsLootPlugin plugin;
    private final NamespacedKey itemIdKey;
    private final NamespacedKey ammoKey;
    private final NamespacedKey lootBoxPoolKey;
    private final File customFile;

    private final Map<String, Supplier<ItemStack>> builtIns = new LinkedHashMap<>();
    private final Map<String, ItemStack> customItems = new LinkedHashMap<>();

    public RimsArtifactRegistry(RimsLootPlugin plugin) {
        this.plugin = plugin;
        this.itemIdKey = new NamespacedKey(plugin, "loot_id");
        this.ammoKey = new NamespacedKey(plugin, "repeater_ammo");
        this.lootBoxPoolKey = new NamespacedKey(plugin, "loot_box_pool");
        this.customFile = new File(plugin.getDataFolder(), "items.yml");
        registerBuiltIns();
        loadCustomItems();
    }

    public void registerExtraBuiltIn(String id, Supplier<ItemStack> supplier) {
        builtIns.put(id.toLowerCase(Locale.ROOT), supplier);
    }

    public NamespacedKey itemIdKey() { return itemIdKey; }
    public NamespacedKey ammoKey() { return ammoKey; }
    public NamespacedKey lootBoxPoolKey() { return lootBoxPoolKey; }

    public String getLootBoxPoolId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(lootBoxPoolKey, PersistentDataType.STRING);
    }

    /**
     * 创建一个「未生成战利品」的动态物资潜影盒：每次放置到世界中都会按当前战利品池实时随机生成不同内容。
     */
    public ItemStack createDynamicLootBox(String poolId) {
        String key = poolId.toLowerCase(Locale.ROOT);
        Material boxMat;
        String title;
        NamedTextColor color;
        switch (key) {
            case "pubb_rare" -> {
                boxMat = Material.LIGHT_BLUE_SHULKER_BOX;
                title = "PUBB 稀有物资箱 [未生成]";
                color = NamedTextColor.AQUA;
            }
            case "pubb_epic" -> {
                boxMat = Material.PURPLE_SHULKER_BOX;
                title = "PUBB 史诗物资箱 [未生成]";
                color = NamedTextColor.LIGHT_PURPLE;
            }
            case "pubb_legendary" -> {
                boxMat = Material.ORANGE_SHULKER_BOX;
                title = "PUBB 传说物资箱 [未生成]";
                color = NamedTextColor.GOLD;
            }
            case "pubb_carepackage" -> {
                boxMat = Material.RED_SHULKER_BOX;
                title = "PUBB 空投补给箱 [未生成]";
                color = NamedTextColor.RED;
            }
            default -> {
                boxMat = Material.ORANGE_SHULKER_BOX;
                title = "动态战利品箱 · " + key + " [未生成]";
                color = NamedTextColor.YELLOW;
            }
        }
        ItemStack stack = new ItemStack(boxMat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(title, color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                Component.text("绑定战利品池：" + key, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("当前为空箱，放置后实时随机生成战利品", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
                Component.text("每次放下的箱子内容互不相同！", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
            ));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(lootBoxPoolKey, PersistentDataType.STRING, key);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public String getArtifactId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
    }

    public Set<String> allIds() {
        List<String> keys = new ArrayList<>(builtIns.keySet());
        for (String k : customItems.keySet()) {
            if (!builtIns.containsKey(k)) keys.add(k);
        }
        return Set.copyOf(keys);
    }

    public List<String> orderedIds() {
        List<String> keys = new ArrayList<>(builtIns.keySet());
        for (String k : customItems.keySet()) {
            if (!builtIns.containsKey(k)) keys.add(k);
        }
        return Collections.unmodifiableList(keys);
    }

    public boolean isCustom(String id) {
        return id != null && customItems.containsKey(id.toLowerCase(Locale.ROOT));
    }

    public ItemStack create(String id) {
        if (id == null) return null;
        String key = id.toLowerCase(Locale.ROOT);
        ItemStack custom = customItems.get(key);
        if (custom != null) {
            return custom.clone();
        }
        Supplier<ItemStack> sup = builtIns.get(key);
        return sup == null ? null : sup.get();
    }

    public void registerCustom(String id, ItemStack raw) {
        String key = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_\\-]", "_");
        ItemStack copy = raw.clone();
        copy.setAmount(1);
        ItemMeta meta = copy.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, key);
            copy.setItemMeta(meta);
        }
        customItems.put(key, copy);
        saveCustomItems();
    }

    public boolean unregisterCustom(String id) {
        if (id == null) return false;
        ItemStack removed = customItems.remove(id.toLowerCase(Locale.ROOT));
        if (removed != null) {
            saveCustomItems();
            return true;
        }
        return false;
    }

    public void loadCustomItems() {
        customItems.clear();
        if (!customFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(customFile);
        for (String key : yml.getKeys(false)) {
            ItemStack item = yml.getItemStack(key);
            if (item != null && item.getType() != Material.AIR) {
                customItems.put(key.toLowerCase(Locale.ROOT), item);
            }
        }
    }

    public void saveCustomItems() {
        YamlConfiguration yml = new YamlConfiguration();
        for (var e : customItems.entrySet()) {
            yml.set(e.getKey(), e.getValue());
        }
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(customFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("保存 items.yml 失败: " + ex.getMessage());
        }
    }

    // ==================== 28 件原数据包特色武器与神器 ====================

    private void registerBuiltIns() {
        // 1. 诸葛连弩（Duel Crossbow + PUBB 核心武器）
        builtIns.put("repeater_crossbow", () -> {
            int mag = Math.max(1, plugin.getConfig().getInt("repeater-crossbow.magazine-size", 32));
            ItemStack item = base("repeater_crossbow", Material.CROSSBOW, "诸葛连弩 | Repeater Crossbow", "#9fd8ff",
                List.of("连弩齐发，弦声不绝。", "A torrent of bolts, the string never resting.", "弹匣 " + mag + " 发，射速极快，打空后手动上膛自动补满。"));
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof CrossbowMeta cm) {
                cm.setUnbreakable(true);
                cm.setEnchantmentGlintOverride(true);
                cm.setChargedProjectiles(List.of(new ItemStack(Material.ARROW, 1)));
                cm.getPersistentDataContainer().set(ammoKey, PersistentDataType.INTEGER, mag);
                item.setItemMeta(cm);
            }
            return item;
        });

        // 2. 筑墙砖（Duel Crossbow + PUBB 核心战术道具）
        builtIns.put("wall_brick", () -> {
            ItemStack item = base("wall_brick", Material.NETHER_BRICK, "筑墙砖 | Wall Brick", "#d580ff",
                List.of("右键瞬间在面前筑起一面掩体砖墙。", "Right-click to erect an instant defensive wall."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 3. SSG 8000
        builtIns.put("ssg_8000", () -> {
            ItemStack item = base("ssg_8000", Material.BOW, "SSG 8000", "#9fd8ff",
                List.of("高机动狙击用具。", "High-mobility sniper tool.", "高威力精准打击，附带穿透冲击。"));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.POWER, 4, true);
                meta.addEnchant(Enchantment.PUNCH, 1, true);
                addAttr(meta, "ssg_spd", Attribute.MOVEMENT_SPEED, 0.03, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 4. 《一瞬》| Blink
        builtIns.put("blink", () -> {
            ItemStack item = base("blink", Material.DIAMOND_SWORD, "《一瞬》 | Blink", "#ffe14d",
                List.of("你无法在我的时间里移动。", "You cannot move inside my time.", "攻速极快，单次伤害较低。"));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                addAttr(meta, "blink_atkspd", Attribute.ATTACK_SPEED, 10.0, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.MAINHAND);
                addAttr(meta, "blink_dmg", Attribute.ATTACK_DAMAGE, 3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 5. 撬棍 | Crowbar
        builtIns.put("crowbar", () -> {
            ItemStack item = base("crowbar", Material.DIAMOND_PICKAXE, "撬棍 | Crowbar", "#e0c85a",
                List.of("破拆违章建筑。", "For demolishing unauthorized structures.", "可以瞬间破坏绝大多数方块。"));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.EFFICIENCY, 10, true);
                addAttr(meta, "crowbar_mine", Attribute.BLOCK_BREAK_SPEED, 15.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 6. 影步 | Shadowstep
        builtIns.put("shadowstep", () -> {
            ItemStack item = base("shadowstep", Material.CHAINMAIL_BOOTS, "影步 | Shadowstep", "#a08cff",
                List.of("如影随形。", "Ever at your heels, like a shadow.", "无需跳跃即可跨上高台阶。"));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                addAttr(meta, "shadow_step", Attribute.STEP_HEIGHT, 1.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.FEET);
                addAttr(meta, "shadow_spd", Attribute.MOVEMENT_SPEED, 0.02, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.FEET);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 7. 弹簧靴 | Bounce
        builtIns.put("bounce", () -> {
            ItemStack item = base("bounce", Material.GOLDEN_BOOTS, "弹簧靴 | Bounce", "#ffd740",
                List.of("免疫高空摔落并大幅增强跳跃。", "Safe fall +100 blocks & jump boost."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                addAttr(meta, "bounce_fall", Attribute.SAFE_FALL_DISTANCE, 100.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.FEET);
                addAttr(meta, "bounce_jump", Attribute.JUMP_STRENGTH, 0.25, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.FEET);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 8. 铁壁 | Bulwark
        builtIns.put("bulwark", () -> {
            ItemStack item = base("bulwark", Material.IRON_CHESTPLATE, "铁壁 | Bulwark", "#b0bec5",
                List.of("固若金汤的厚重胸甲。", "Heavy bastion armor (+12 Armor)."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                addAttr(meta, "bulwark_armor", Attribute.ARMOR, 12.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.CHEST);
                addAttr(meta, "bulwark_tough", Attribute.ARMOR_TOUGHNESS, 4.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.CHEST);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 9. 防弹衣 | Kevlar
        builtIns.put("kevlar", () -> {
            ItemStack item = base("kevlar", Material.NETHERITE_CHESTPLATE, "防弹衣 | Kevlar", "#546e7a",
                List.of("大幅抵抗击退与弹射物冲击。", "High knockback resistance (+0.6) & Projectile Protection IV."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.PROJECTILE_PROTECTION, 4, true);
                addAttr(meta, "kevlar_kb", Attribute.KNOCKBACK_RESISTANCE, 0.6, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.CHEST);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 10. 巨人 | Titan
        builtIns.put("titan", () -> {
            ItemStack item = base("titan", Material.LEATHER_CHESTPLATE, "巨人 | Titan", "#ff8a65",
                List.of("体型增大并获得额外生命上限。", "Scale +0.4 & Max Health +8."));
            if (item.getItemMeta() instanceof LeatherArmorMeta meta) {
                meta.setColor(Color.fromRGB(0xD84315));
                meta.setUnbreakable(true);
                addAttr(meta, "titan_scale", Attribute.SCALE, 0.4, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.CHEST);
                addAttr(meta, "titan_hp", Attribute.MAX_HEALTH, 8.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.CHEST);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 11. 侏儒 | Gnome
        builtIns.put("gnome", () -> {
            ItemStack item = base("gnome", Material.LEATHER_BOOTS, "侏儒 | Gnome", "#81c784",
                List.of("缩小体型，更易躲避弹道。", "Scale -0.25 for compact hitbox."));
            if (item.getItemMeta() instanceof LeatherArmorMeta meta) {
                meta.setColor(Color.fromRGB(0x43A047));
                meta.setUnbreakable(true);
                addAttr(meta, "gnome_scale", Attribute.SCALE, -0.25, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.FEET);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 12. 触及 | Reach
        builtIns.put("reach", () -> {
            ItemStack item = base("reach", Material.IRON_SWORD, "触及 | Reach", "#4dd0e1",
                List.of("实体攻击距离 +4 格。", "Entity interaction range +4 blocks."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                addAttr(meta, "reach_range", Attribute.ENTITY_INTERACTION_RANGE, 4.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 13. 穿心 | Piercer
        builtIns.put("piercer", () -> {
            ItemStack item = base("piercer", Material.TRIDENT, "穿心 | Piercer", "#26c6da",
                List.of("超远距穿刺三叉戟。", "Extended reach (+3) & Loyalty III."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.LOYALTY, 3, true);
                meta.addEnchant(Enchantment.IMPALING, 3, true);
                addAttr(meta, "piercer_range", Attribute.ENTITY_INTERACTION_RANGE, 3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 14. 《天降正义》| Skyfall
        builtIns.put("skyfall", () -> {
            ItemStack item = base("skyfall", Material.MACE, "《天降正义》 | Skyfall", "#ffab40",
                List.of("从天而降的毁灭重锤。", "Wind Burst & Density Mace."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.DENSITY, 3, true);
                meta.addEnchant(Enchantment.WIND_BURST, 2, true);
                addAttr(meta, "skyfall_safe", Attribute.SAFE_FALL_DISTANCE, 20.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 15. 荆棘之心 | Thorns
        builtIns.put("thorns", () -> {
            ItemStack item = base("thorns", Material.DIAMOND_CHESTPLATE, "荆棘之心 | Thorns", "#66bb6a",
                List.of("高阶反伤钻甲。", "Thorns V Diamond Chestplate."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.THORNS, 5, true);
                meta.addEnchant(Enchantment.PROTECTION, 2, true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 16. 夜枭 | Owl
        builtIns.put("owl", () -> {
            ItemStack item = base("owl", Material.IRON_HELMET, "夜枭 | Owl", "#90caf9",
                List.of("水下呼吸与视野强化头盔。", "Respiration & Aqua Affinity + Oxygen Bonus."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.RESPIRATION, 3, true);
                meta.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
                addAttr(meta, "owl_oxy", Attribute.OXYGEN_BONUS, 200.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HEAD);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 17. 水上漂 | Waterstrider
        builtIns.put("waterstrider", () -> {
            ItemStack item = base("waterstrider", Material.IRON_BOOTS, "水上漂 | Waterstrider", "#4fc3f7",
                List.of("踏水成冰，疾行水面。", "Frost Walker II & Depth Strider III."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.FROST_WALKER, 2, true);
                meta.addEnchant(Enchantment.DEPTH_STRIDER, 3, true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 18. 风之斗篷 | Windcloak
        builtIns.put("windcloak", () -> {
            ItemStack item = base("windcloak", Material.ELYTRA, "风之斗篷 | Windcloak", "#b2ebf2",
                List.of("不可破坏的轻盈鞘翅。", "Unbreakable Windcloak Elytra."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 19. 龟壳 | Shell
        builtIns.put("shell", () -> {
            ItemStack item = base("shell", Material.SHIELD, "龟壳 | Shell", "#80cbc4",
                List.of("不可破坏的坚固龟壳盾。", "Unbreakable Shell Shield."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 20. 时不我待 | Not Today
        builtIns.put("not_today", () -> {
            ItemStack item = base("not_today", Material.TOTEM_OF_UNDYING, "时不我待 | Not Today", "#ffd54f",
                List.of("绝境逢生的神器图腾。", "Defy death once."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 21. 回见！| Got to Go
        builtIns.put("got_to_go", () -> {
            ItemStack item = base("got_to_go", Material.BLAZE_ROD, "回见！ | Got to Go", "#ffca28",
                List.of("超高击退烈焰棒（击退 X + 火焰附加 II）。", "Knockback X + Fire Aspect II."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.addEnchant(Enchantment.KNOCKBACK, 10, true);
                meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 22. 只用一下 | Kill At Once
        builtIns.put("kill_at_once", () -> {
            ItemStack item = base("kill_at_once", Material.GOLDEN_AXE, "只用一下 | Kill At Once", "#ff5252",
                List.of("仅 1 点耐久的毁灭一击！", "Single-use devastating strike!"));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.addEnchant(Enchantment.SHARPNESS, 10, true);
                if (meta instanceof Damageable dmg) {
                    dmg.setDamage(Material.GOLDEN_AXE.getMaxDurability() - 1);
                }
                item.setItemMeta(meta);
            }
            return item;
        });

        // 23. C4 定时炸弹
        builtIns.put("c4", () -> {
            ItemStack item = base("c4", Material.TNT, "C4 定时炸弹 | C4", "#ef5350",
                List.of("右键投掷延时引爆的定向炸药。", "Right-click to throw a timed C4 charge."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 24. 锭剑 | Ingot Sword
        builtIns.put("ingot_sword", () -> {
            ItemStack item = base("ingot_sword", Material.NETHERITE_SWORD, "锭剑 | Ingot Sword", "#ff7043",
                List.of("由纯锭锻造的烈焰重剑。", "Sharpness IV + Fire Aspect II."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                meta.addEnchant(Enchantment.SHARPNESS, 4, true);
                meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 25. 铺路蛋 | Paving Egg
        builtIns.put("paving_egg", () -> {
            ItemStack item = base("paving_egg", Material.EGG, "铺路蛋 | Paving Egg", "#fff176",
                List.of("投掷后沿飞行轨迹自动铺设羊毛路桥。", "Throws a bridge-building egg."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 26. 救援平台 | Rescue Platform
        builtIns.put("rescue_platform", () -> {
            ItemStack item = base("rescue_platform", Material.SLIME_BALL, "救援平台 | Rescue Platform", "#69f0ae",
                List.of("右键瞬间在脚下生成临时粘液块平台（防坠落）。", "Right-click to spawn an emergency platform below you."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 27. 膨大菇 | Grow Mushroom（原版为棕色蘑菇，1.5x）
        builtIns.put("grow_mushroom", () -> {
            ItemStack item = base("grow_mushroom", Material.BROWN_MUSHROOM, "膨大菇 | Grow Mushroom", "#ff5252",
                List.of("右键消耗：体型放大（1.5x）持续 30 秒。", "Right-click to grow larger (1.5x) for 30s."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });

        // 28. 缩小菇 | Shrink Mushroom（原版为红色蘑菇，0.5x）
        builtIns.put("shrink_mushroom", () -> {
            ItemStack item = base("shrink_mushroom", Material.RED_MUSHROOM, "缩小菇 | Shrink Mushroom", "#bcaaa4",
                List.of("右键消耗：体型缩小（0.5x）持续 30 秒。", "Right-click to shrink (0.5x) for 30s."));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
            return item;
        });
    }

    private ItemStack base(String id, Material mat, String name, String hex, List<String> loreLines) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            TextColor color = TextColor.fromHexString(hex);
            meta.displayName(Component.text(name, color != null ? color : NamedTextColor.GOLD, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(Component.text(line, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            }
            lore.add(Component.text("ARTIFACT | 神器", TextColor.fromHexString("#FE5533"), TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
            String n = mat.name();
            if (n.endsWith("_SWORD") || n.endsWith("_AXE") || n.equals("BOW") || n.equals("CROSSBOW") || n.equals("TRIDENT") || n.equals("MACE")) {
                lore.add(Component.text("Weapon | 武器", TextColor.fromHexString("#FF7A7A")).decoration(TextDecoration.ITALIC, false));
            } else if (n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS") || n.equals("SHIELD") || n.equals("ELYTRA")) {
                lore.add(Component.text("Armor | 护甲", TextColor.fromHexString("#7AC7FF")).decoration(TextDecoration.ITALIC, false));
            } else {
                lore.add(Component.text("Tool | 工具", TextColor.fromHexString("#8BE3B0")).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, id);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private void addAttr(ItemMeta meta, String key, Attribute attr, double amount, AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        meta.addAttributeModifier(attr, new AttributeModifier(new NamespacedKey(plugin, key), amount, op, slot));
    }
}
