package fr.galacticscience.gscore.client.screen;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;

/** Numbers and short texts for the machine screens: grouped digits, compact energy, text cut to a width. */
final class MenuText {
    private MenuText() {
    }

    private static boolean french() {
        return Minecraft.getInstance().options.languageCode.toLowerCase(Locale.ROOT).startsWith("fr");
    }

    /** 1234567 gives "1 234 567" in French and "1,234,567" otherwise. A plain space: the game font has no thin one. */
    static String num(long value) {
        String digits = Long.toString(Math.abs(value));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                out.append(french() ? ' ' : ',');
            }
            out.append(digits.charAt(i));
        }
        return (value < 0 ? "-" : "") + out;
    }

    /** A decimal number with {@code places} digits after the separator of the language. */
    static String dec(double value, int places) {
        String text = String.format(Locale.ROOT, "%." + places + "f", value);
        return french() ? text.replace('.', ',') : text;
    }

    /** 1500000 gives "1,5 M": energy rows that would not fit as whole numbers. */
    static String compact(long value) {
        if (value >= 1_000_000_000L) {
            return trim(value / 1e9) + " G";
        }
        if (value >= 1_000_000L) {
            return trim(value / 1e6) + " M";
        }
        if (value >= 10_000L) {
            return trim(value / 1e3) + " k";
        }
        return num(value);
    }

    private static String trim(double value) {
        return Math.abs(value - Math.round(value)) < 0.05 ? Long.toString(Math.round(value)) : dec(value, 1);
    }

    /** The text, cut with an ellipsis when it is wider than {@code width} pixels. */
    static FormattedCharSequence fit(Font font, Component text, int width) {
        if (font.width(text) <= width) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, width - font.width("..."));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("...")));
    }
}
