package net.uku3lig.antiers.model;

import it.unimi.dsi.fastutil.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import java.util.Optional;

public record GameMode(String id, String title) {
    public static final GameMode NONE = new GameMode("annoying_long_id_that_no_one_will_ever_use_just_to_make_sure", "§cNone§r");

    public boolean isNone() {
        return this.id.equals(NONE.id);
    }

    private Pair<Character, TextColor> iconAndColor() {
        return switch (this.id) {
            case "spear" -> Pair.of('\uEB09', TextColor.fromRgb(0x68d7d2));
            case "axe" -> Pair.of('\uEB01', TextColor.fromLegacyFormat(ChatFormatting.GREEN));
            case "mace" -> Pair.of('\uEB02', TextColor.fromLegacyFormat(ChatFormatting.GRAY));
            case "nethpot", "nethop", "neth_pot" -> Pair.of('\uEB03', TextColor.fromRgb(0x7d4a40));
            case "pot" -> Pair.of('\uEB04', TextColor.fromRgb(0xff0000));
            case "smp" -> Pair.of('\uEB05', TextColor.fromRgb(0xeccb45));
            case "sword" -> Pair.of('\uEB06', TextColor.fromRgb(0xa4fdf0));
            case "uhc" -> Pair.of('\uEB07', TextColor.fromLegacyFormat(ChatFormatting.RED));
            case "vanilla" -> Pair.of('\uEB08', TextColor.fromLegacyFormat(ChatFormatting.LIGHT_PURPLE));
            case "bed" -> Pair.of('\uEC01', TextColor.fromRgb(0xff0000));
            case "bow" -> Pair.of('\uEC02', TextColor.fromRgb(0x663d10));
            case "creeper" -> Pair.of('\uEC03', TextColor.fromLegacyFormat(ChatFormatting.GREEN));
            case "debuff" -> Pair.of('\uEC04', TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY));
            case "dia_crystal" -> Pair.of('\uEC05', TextColor.fromLegacyFormat(ChatFormatting.AQUA));
            case "dia_smp" -> Pair.of('\uEC06', TextColor.fromRgb(0x8c668b));
            case "elytra" -> Pair.of('\uEC07', TextColor.fromRgb(0x8d8db1));
            case "manhunt" -> Pair.of('\uEC08', TextColor.fromLegacyFormat(ChatFormatting.RED));
            case "minecart" -> Pair.of('\uEC09', TextColor.fromLegacyFormat(ChatFormatting.GRAY));
            case "og_vanilla" -> Pair.of('\uEC10', TextColor.fromLegacyFormat(ChatFormatting.GOLD));
            case "speed" -> Pair.of('\uEC11', TextColor.fromRgb(0x43a9d1));
            case "trident" -> Pair.of('\uEC12', TextColor.fromRgb(0x579b8c));
            default -> Pair.of('•', TextColor.fromLegacyFormat(ChatFormatting.WHITE));
        };
    }

    public Optional<Character> icon() {
        Pair<Character, TextColor> pair = this.iconAndColor();

        return pair.right().getValue() == 0xFFFFFF ? Optional.empty() : Optional.of(pair.left());
    }

    public Component asStyled(boolean withDefaultDot) {
        Pair<Character, TextColor> pair = this.iconAndColor();

        if (pair.right().getValue() == 0xFFFFFF && !withDefaultDot) {
            return Component.literal(this.title);
        } else {
            Component name = Component.literal(this.title).withStyle(s -> s.withColor(pair.right()));
            return Component.literal(pair.left() + " ").append(name);
        }
    }
}
