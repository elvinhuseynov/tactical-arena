package com.tacticalarena.api.i18n;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

/** Presentation only. Locale never enters the deterministic engine or its seeded inputs. */
public final class ApiMessages {
    private static final List<Locale> SUPPORTED = List.of(Locale.ENGLISH, Locale.forLanguageTag("az"),
            Locale.forLanguageTag("tr"), Locale.forLanguageTag("ru"));
    private static final ResourceBundle ENGLISH = bundle(Locale.ENGLISH);
    private ApiMessages() { }

    public record Message(String key, List<String> values) { }
    public static Locale locale(String header) {
        if (header == null || header.isBlank()) return Locale.ENGLISH;
        try {
            Locale found = Locale.lookup(Locale.LanguageRange.parse(header), SUPPORTED);
            return found == null ? Locale.ENGLISH : found;
        } catch (IllegalArgumentException ignored) { return Locale.ENGLISH; }
    }
    private static ResourceBundle bundle(Locale locale) {
        return ResourceBundle.getBundle("i18n.messages", locale, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }
    public static String text(String id, Locale locale) { return bundle(locale).getString(id); }
    public static Message message(String english) {
        if (english == null) return new Message(ENGLISH.getString("error.request"), List.of());
        // Match only known public explanations and validation templates; no exception internals are exposed.
        for (String id : ENGLISH.keySet().stream().sorted().toList()) {
            if (!id.startsWith("reason.") && !id.startsWith("error.")) continue;
            String template = ENGLISH.getString(id);
            List<String> values = capture(template, english);
            if (values != null) return new Message(template, values);
        }
        return new Message(ENGLISH.getString("error.request"), List.of());
    }
    private static List<String> capture(String template, String value) {
        var placeholders = Pattern.compile("\\{\\d+}").matcher(template);
        StringBuilder pattern = new StringBuilder("^");
        int end = 0;
        while (placeholders.find()) {
            pattern.append(Pattern.quote(template.substring(end, placeholders.start()))).append("(.*?)");
            end = placeholders.end();
        }
        pattern.append(Pattern.quote(template.substring(end))).append('$');
        var match = Pattern.compile(pattern.toString()).matcher(value);
        if (!match.matches()) return null;
        List<String> args = new ArrayList<>();
        for (int i = 1; i <= match.groupCount(); i++) args.add(match.group(i));
        return List.copyOf(args);
    }
    public static String render(Message message, Locale locale) {
        String result = message.key();
        for (String id : ENGLISH.keySet()) {
            if (ENGLISH.getString(id).equals(message.key())) { result = text(id, locale); break; }
        }
        for (int i = 0; i < message.values().size(); i++) {
            String value = message.values().get(i);
            for (String id : List.of("team.blue", "team.red", "verb.intercepted", "verb.won")) {
                if (ENGLISH.getString(id).equals(value)) { value = text(id, locale); break; }
            }
            result = result.replace("{" + i + "}", value);
        }
        return result;
    }
}
