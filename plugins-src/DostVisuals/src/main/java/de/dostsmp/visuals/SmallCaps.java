package de.dostsmp.visuals;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;

public final class SmallCaps {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Map<Character, Character> CHARS = Map.ofEntries(
            Map.entry('a', 'ᴀ'), Map.entry('b', 'ʙ'), Map.entry('c', 'ᴄ'),
            Map.entry('d', 'ᴅ'), Map.entry('e', 'ᴇ'), Map.entry('f', 'ғ'),
            Map.entry('g', 'ɢ'), Map.entry('h', 'ʜ'), Map.entry('i', 'ɪ'),
            Map.entry('j', 'ᴊ'), Map.entry('k', 'ᴋ'), Map.entry('l', 'ʟ'),
            Map.entry('m', 'ᴍ'), Map.entry('n', 'ɴ'), Map.entry('o', 'ᴏ'),
            Map.entry('p', 'ᴘ'), Map.entry('q', 'ǫ'), Map.entry('r', 'ʀ'),
            Map.entry('s', 's'), Map.entry('t', 'ᴛ'), Map.entry('u', 'ᴜ'),
            Map.entry('v', 'ᴠ'), Map.entry('w', 'ᴡ'), Map.entry('x', 'x'),
            Map.entry('y', 'ʏ'), Map.entry('z', 'ᴢ')
    );

    private SmallCaps() {
    }

    public static String convert(String input) {
        StringBuilder out = new StringBuilder(input.length());
        for (char c : input.toLowerCase().toCharArray()) {
            out.append(CHARS.getOrDefault(c, c));
        }
        return out.toString();
    }

    public static Component gradient(String text, String c1, String c2) {
        return MM.deserialize("<bold><gradient:" + c1 + ":" + c2 + ">" + convert(text) + "</gradient></bold>");
    }

    public static Component solid(String text, String hex) {
        return MM.deserialize("<bold><color:" + hex + ">" + convert(text) + "</color></bold>");
    }
}
