package cn.rims.colorparty;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;

public enum ColorTile {
    WHITE_CONCRETE(Material.WHITE_CONCRETE, "白色混凝土", NamedTextColor.WHITE),
    LIGHT_GRAY_CONCRETE(Material.LIGHT_GRAY_CONCRETE, "淡灰色混凝土", NamedTextColor.GRAY),
    GRAY_CONCRETE(Material.GRAY_CONCRETE, "灰色混凝土", NamedTextColor.DARK_GRAY),
    BLACK_CONCRETE(Material.BLACK_CONCRETE, "黑色混凝土", NamedTextColor.DARK_GRAY),
    BROWN_CONCRETE(Material.BROWN_CONCRETE, "棕色混凝土", TextColor.color(0x8B5A2B)),
    RED_CONCRETE(Material.RED_CONCRETE, "红色混凝土", NamedTextColor.RED),
    ORANGE_CONCRETE(Material.ORANGE_CONCRETE, "橙色混凝土", NamedTextColor.GOLD),
    YELLOW_CONCRETE(Material.YELLOW_CONCRETE, "黄色混凝土", NamedTextColor.YELLOW),
    LIME_CONCRETE(Material.LIME_CONCRETE, "黄绿色混凝土", NamedTextColor.GREEN),
    GREEN_CONCRETE(Material.GREEN_CONCRETE, "绿色混凝土", NamedTextColor.DARK_GREEN),
    CYAN_CONCRETE(Material.CYAN_CONCRETE, "青色混凝土", NamedTextColor.DARK_AQUA),
    LIGHT_BLUE_CONCRETE(Material.LIGHT_BLUE_CONCRETE, "淡蓝色混凝土", NamedTextColor.AQUA),
    BLUE_CONCRETE(Material.BLUE_CONCRETE, "蓝色混凝土", NamedTextColor.BLUE),
    PURPLE_CONCRETE(Material.PURPLE_CONCRETE, "紫色混凝土", NamedTextColor.DARK_PURPLE),
    MAGENTA_CONCRETE(Material.MAGENTA_CONCRETE, "品红色混凝土", NamedTextColor.LIGHT_PURPLE),
    PINK_CONCRETE(Material.PINK_CONCRETE, "粉红色混凝土", TextColor.color(0xFF85B3)),

    WHITE_TERRACOTTA(Material.WHITE_TERRACOTTA, "白色陶瓦", NamedTextColor.WHITE),
    LIGHT_GRAY_TERRACOTTA(Material.LIGHT_GRAY_TERRACOTTA, "淡灰色陶瓦", NamedTextColor.GRAY),
    GRAY_TERRACOTTA(Material.GRAY_TERRACOTTA, "灰色陶瓦", NamedTextColor.DARK_GRAY),
    BLACK_TERRACOTTA(Material.BLACK_TERRACOTTA, "黑色陶瓦", NamedTextColor.DARK_GRAY),
    BROWN_TERRACOTTA(Material.BROWN_TERRACOTTA, "棕色陶瓦", TextColor.color(0x7A4928)),
    RED_TERRACOTTA(Material.RED_TERRACOTTA, "红色陶瓦", NamedTextColor.DARK_RED),
    ORANGE_TERRACOTTA(Material.ORANGE_TERRACOTTA, "橙色陶瓦", NamedTextColor.GOLD),
    YELLOW_TERRACOTTA(Material.YELLOW_TERRACOTTA, "黄色陶瓦", NamedTextColor.YELLOW),
    LIME_TERRACOTTA(Material.LIME_TERRACOTTA, "黄绿色陶瓦", NamedTextColor.GREEN),
    GREEN_TERRACOTTA(Material.GREEN_TERRACOTTA, "绿色陶瓦", NamedTextColor.DARK_GREEN),
    CYAN_TERRACOTTA(Material.CYAN_TERRACOTTA, "青色陶瓦", NamedTextColor.DARK_AQUA),
    LIGHT_BLUE_TERRACOTTA(Material.LIGHT_BLUE_TERRACOTTA, "淡蓝色陶瓦", NamedTextColor.AQUA),
    BLUE_TERRACOTTA(Material.BLUE_TERRACOTTA, "蓝色陶瓦", NamedTextColor.DARK_BLUE),
    PURPLE_TERRACOTTA(Material.PURPLE_TERRACOTTA, "紫色陶瓦", NamedTextColor.DARK_PURPLE),
    MAGENTA_TERRACOTTA(Material.MAGENTA_TERRACOTTA, "品红色陶瓦", NamedTextColor.LIGHT_PURPLE),
    PINK_TERRACOTTA(Material.PINK_TERRACOTTA, "粉红色陶瓦", TextColor.color(0xD96B8C));

    private final Material material;
    private final String displayName;
    private final TextColor color;

    ColorTile(Material material, String displayName, TextColor color) {
        this.material = material;
        this.displayName = displayName;
        this.color = color;
    }

    public Material material() {
        return material;
    }

    public String displayName() {
        return displayName;
    }

    public TextColor color() {
        return color;
    }
}
