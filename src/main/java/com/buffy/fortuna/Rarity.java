package com.buffy.fortuna;

public enum Rarity {
    COMMON("&7", "Обычный"),
    UNCOMMON("&a", "Необычный"),
    RARE("&b", "Редкий"),
    EPIC("&d", "Эпический"),
    MYTHIC("&c", "Мифический"),
    LEGENDARY("&6", "Легендарный");

    private final String color;
    private final String title;

    Rarity(String color, String title) {
        this.color = color;
        this.title = title;
    }

    public String getColor() {
        return color;
    }

    public String getTitle() {
        return title;
    }

    public String colored() {
        return color + title;
    }
}
