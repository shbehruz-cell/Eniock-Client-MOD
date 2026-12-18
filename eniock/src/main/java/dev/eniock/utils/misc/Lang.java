/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.utils.misc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Display names: module titles, Uzbek module descriptions and Uzbek setting titles. */
public final class Lang {
    private static final Map<String, String> TITLE_PARTS = Map.ofEntries(
        Map.entry("esp", "ESP"), Map.entry("exp", "EXP"), Map.entry("gui", "GUI"), Map.entry("tp", "TP"),
        Map.entry("rpc", "RPC"), Map.entry("hud", "HUD"), Map.entry("afk", "AFK")
    );

    private static final Map<String, String> SETTINGS = new HashMap<>();
    private static final Map<String, String> MODULES = new HashMap<>();

    static {
        String[][] s = {
            {"gui-key", "Menyu tugmasi"}, {"accent", "Asosiy rang"}, {"animations", "Animatsiyalar"},
            {"animation-speed", "Animatsiya tezligi"}, {"opacity", "Shaffoflik"}, {"blur", "Xiralashtirish"},
            {"custom-font", "Inter shrifti"}, {"module-list", "Modullar ro'yxati"}, {"watermark", "Eniock yozuvi"},
            {"toggle-messages", "Chat xabarlari"},
            {"mode", "Rejim"}, {"range", "Masofa"}, {"target-range", "Nishon masofasi"}, {"walls-range", "Devor orqali masofa"},
            {"place-range", "Qo'yish masofasi"}, {"break-range", "Buzish masofasi"}, {"entities", "Nishonlar"},
            {"targets", "Nishonlar"}, {"rotate", "Burilish"}, {"rotation", "Burilish"}, {"delay", "Kechikish"},
            {"place-delay", "Qo'yish kechikishi"}, {"break-delay", "Buzish kechikishi"}, {"switch-delay", "Almashtirish kechikishi"},
            {"hit-delay", "Zarba kechikishi"}, {"cps", "CPS"}, {"swing", "Qo'l silkitish"}, {"swing-mode", "Silkitish rejimi"},
            {"auto-switch", "Avto almashtirish"}, {"swap-back", "Qaytib almashtirish"}, {"render", "Ko'rsatish"},
            {"shape-mode", "Shakl"}, {"side-color", "Yon rang"}, {"line-color", "Chiziq rangi"}, {"color", "Rang"},
            {"min-damage", "Min zarar"}, {"max-damage", "Maks zarar"}, {"max-self-damage", "O'ziga maks zarar"},
            {"anti-suicide", "O'zini o'ldirmaslik"}, {"place", "Qo'yish"}, {"break", "Buzish"}, {"pause-on-use", "Ishlatganda to'xtash"},
            {"pause-on-eat", "Yeyayotganda to'xtash"}, {"pause-on-mine", "Qazayotganda to'xtash"}, {"pause-on-lag", "Lagda to'xtash"},
            {"pause-health", "Jon kam bo'lsa to'xtash"}, {"target-priority", "Nishon tartibi"}, {"priority", "Tartib"},
            {"max-targets", "Maks nishonlar"}, {"only-on-ground", "Faqat yerda"}, {"only-on-click", "Faqat bosilganda"},
            {"only-on-look", "Faqat qaraganda"}, {"ignore-named", "Nomlilarni o'tkazish"}, {"ignore-passive", "Tinch moblarni o'tkazish"},
            {"ignore-tamed", "Qo'lga o'rgatilganlarni o'tkazish"}, {"ignore-nakeds", "Sovutsizlarni o'tkazish"}, {"ignore-friends", "Do'stlarni o'tkazish"},
            {"ignore-walls", "Devorlarni hisobga olmaslik"}, {"smart-delay", "Aqlli kechikish"}, {"custom-delay", "O'z kechikishi"},
            {"weapon", "Qurol"}, {"only-weapon", "Faqat qurol bilan"}, {"auto-weapon", "Avto qurol"},
            {"face-place", "Yuzga qo'yish"}, {"face-place-health", "Yuzga qo'yish joni"}, {"face-place-durability", "Yuzga qo'yish mustahkamligi"},
            {"force-face-place", "Majburiy yuzga qo'yish"}, {"support", "Tayanch"}, {"support-delay", "Tayanch kechikishi"},
            {"predict-movement", "Harakatni oldindan bilish"}, {"ticks-existed", "Yashagan tiklar"}, {"fast-break", "Tez buzish"},
            {"damage-color", "Zarar rangi"}, {"render-time", "Ko'rsatish vaqti"}, {"center", "Markazlash"},
            {"blocks", "Bloklar"}, {"items", "Narsalar"}, {"speed", "Tezlik"}, {"vertical-speed", "Vertikal tezlik"},
            {"horizontal", "Gorizontal"}, {"vertical", "Vertikal"}, {"height", "Balandlik"}, {"health", "Jon"},
            {"distance", "Masofa"}, {"multiplier", "Ko'paytiruvchi"}, {"amount", "Miqdor"}, {"chance", "Ehtimol"},
            {"toggle-on-death", "O'lganda o'chish"}, {"toggle-on-y-change", "Y o'zgarsa o'chish"}, {"toggle-on-complete", "Tugagach o'chish"},
            {"double-height", "Ikki qavat"}, {"protect", "Himoya"}, {"anti-break", "Buzilmaslik"}, {"durability", "Mustahkamlik"},
            {"threshold", "Chegara"}, {"item", "Narsa"}, {"hotbar", "Hotbar"}, {"inventory", "Inventar"},
            {"players", "O'yinchilar"}, {"monsters", "Yirtqichlar"}, {"animals", "Hayvonlar"}, {"friends", "Do'stlar"},
            {"tracers", "Chiziqlar"}, {"fill", "To'ldirish"}, {"outline", "Kontur"}, {"scale", "O'lcham"},
            {"text-color", "Matn rangi"}, {"background", "Fon"}, {"distance-color", "Masofa rangi"},
            {"fov", "Ko'rish burchagi"}, {"smoothness", "Yumshoqlik"}, {"strength", "Kuch"}, {"key", "Tugma"},
            {"message", "Xabar"}, {"messages", "Xabarlar"}, {"random", "Tasodifiy"}, {"time", "Vaqt"},
            {"brightness", "Yorqinlik"}, {"gamma", "Gamma"}, {"step-height", "Qadam balandligi"},
            {"anti-kick", "Kickdan himoya"}, {"pause-modules", "To'xtatuvchi modullar"}, {"modules", "Modullar"},
            {"hunger", "Ochlik"}, {"swap", "Almashtirish"}, {"silent", "Yashirin"}, {"in-water", "Suvda"},
            {"in-lava", "Lavada"}, {"jump", "Sakrash"}, {"sneak", "Egilish"}, {"sprint", "Yugurish"},
            {"elytra", "Elitra"}, {"crystals", "Kristallar"}, {"obsidian", "Obsidian"}, {"totem", "Totem"},
            {"fall-distance", "Yiqilish masofasi"}, {"min-health", "Min jon"}, {"reach", "Yetish masofasi"},
            {"zoom", "Kattalashtirish"}, {"scroll-sensitivity", "G'ildirak sezgirligi"}, {"cinematic", "Kinematik"},
            {"chat-feedback", "Chat xabari"}, {"radius", "Radius"}, {"tick-delay", "Tik kechikishi"},
            {"budding-amethyst", "Budding ametist"}, {"clusters", "Clusterlar"}, {"amethyst-block", "Ametist blok"},
            {"max-count", "Maks soni"}, {"chests", "Sandiqlar"}, {"shulkers", "Shulkerlar"},
            {"ender-chests", "Ender sandiqlar"}, {"other", "Boshqalar"}, {"save-to-file", "Faylga saqlash"},
            {"try-seed-command", "/seed buyrug'ini sinash"}, {"hud-key", "HUD editor tugmasi"}
        };
        for (String[] e : s) SETTINGS.put(e[0], e[1]);
    }

    private Lang() {
    }

    public static void putModule(String name, String description) {
        MODULES.put(name, description);
    }

    public static String moduleTitle(String name) {
        StringBuilder b = new StringBuilder();
        for (String part : name.split("-")) {
            if (part.isEmpty()) continue;
            String special = TITLE_PARTS.get(part);
            if (special != null) b.append(special);
            else b.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return b.toString();
    }

    public static String moduleDescription(String name, String fallback) {
        // UI is English: always use the module's own (English) description.
        return fallback;
    }

    public static String settingTitle(String name) {
        // UI is English: make a readable title from the setting id ("walls-range" -> "Walls Range").
        String special = TITLE_PARTS.get(name);
        if (special != null) return special;
        StringBuilder b = new StringBuilder();
        for (String part : name.split("[-_ ]")) {
            if (part.isEmpty()) continue;
            String sp = TITLE_PARTS.get(part);
            if (b.length() > 0) b.append(' ');
            if (sp != null) b.append(sp);
            else b.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return b.length() == 0 ? name : b.toString();
    }
}
