package com.kuzgun;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/** Ayarlar: .minecraft/config/kuzgun.properties (ilk acilista olusur). */
final class Config {

    static double targetRange;
    static float minHealthLeft, faceplaceHealth, faceplaceMinDamage;
    static float crystalMinDamage, crystalMaxSelfDamage;
    static int crystalPlaceDelay, crystalBreakDelay;
    static boolean crystalAutoSwitch;
    static float anchorMinDamage, anchorMaxSelfDamage;
    static int anchorDelay;
    static float totemHealth;
    static String offhandItem;
    static int baseThreshold;
    static final Set<String> FRIENDS = new HashSet<>();

    private static final String DEFAULT_FILE = """
            # Kuzgun ayarlari. Dosyayi kaydet, sonra oyunda herhangi bir ozelligi ac/kapat.
            # Can ve hasar degerleri yarim kalp cinsinden (20 = 10 kalp). Delay = tick (20 tick = 1 sn).

            # Genel
            targetRange=12
            # Virgulle ayir: friends=Ahmet,Mehmet
            friends=
            minHealthLeft=4
            faceplaceHealth=10
            faceplaceMinDamage=2

            # CrystalAura (ping yuksekse delay degerlerini 1 veya 2 yap)
            crystalMinDamage=5
            crystalMaxSelfDamage=8
            crystalPlaceDelay=0
            crystalBreakDelay=0
            crystalAutoSwitch=true

            # AnchorAura
            anchorMinDamage=6
            anchorMaxSelfDamage=8
            anchorDelay=1

            # Offhand: crystal, gapple veya totem. Can totemHealth altina inince totem alir.
            offhandItem=crystal
            totemHealth=16

            # BaseFinder
            baseThreshold=12
            """;

    static void load() {
        Properties p = new Properties();
        try {
            Path path = FabricLoader.getInstance().getConfigDir().resolve("kuzgun.properties");
            if (Files.notExists(path)) Files.writeString(path, DEFAULT_FILE);
            try (Reader reader = Files.newBufferedReader(path)) {
                p.load(reader);
            }
        } catch (IOException e) {
            System.err.println("[Kuzgun] config okunamadi, varsayilanlar kullaniliyor: " + e);
        }
        targetRange = number(p, "targetRange", 12);
        minHealthLeft = (float) number(p, "minHealthLeft", 4);
        faceplaceHealth = (float) number(p, "faceplaceHealth", 10);
        faceplaceMinDamage = (float) number(p, "faceplaceMinDamage", 2);
        crystalMinDamage = (float) number(p, "crystalMinDamage", 5);
        crystalMaxSelfDamage = (float) number(p, "crystalMaxSelfDamage", 8);
        crystalPlaceDelay = (int) number(p, "crystalPlaceDelay", 0);
        crystalBreakDelay = (int) number(p, "crystalBreakDelay", 0);
        crystalAutoSwitch = Boolean.parseBoolean(p.getProperty("crystalAutoSwitch", "true").trim());
        anchorMinDamage = (float) number(p, "anchorMinDamage", 6);
        anchorMaxSelfDamage = (float) number(p, "anchorMaxSelfDamage", 8);
        anchorDelay = (int) number(p, "anchorDelay", 1);
        offhandItem = p.getProperty("offhandItem", "crystal").trim().toLowerCase(Locale.ROOT);
        totemHealth = (float) number(p, "totemHealth", 16);
        baseThreshold = (int) number(p, "baseThreshold", 12);
        FRIENDS.clear();
        for (String name : p.getProperty("friends", "").split(",")) {
            if (!name.isBlank()) FRIENDS.add(name.trim().toLowerCase(Locale.ROOT));
        }
    }

    private static double number(Properties p, String key, double fallback) {
        try {
            return Double.parseDouble(p.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
