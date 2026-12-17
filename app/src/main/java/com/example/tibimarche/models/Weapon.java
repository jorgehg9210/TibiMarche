package com.example.tibimarche.models;

import java.util.List;
public class Weapon {

    private final String name;
    private final String description;
    private final List<String> vocations;   // "knight", "paladin", "sorcerer", "druid", "monk"
    private final int level;
    private final String image;

    public Weapon(String name, String description, List<String> vocations, int level, String image) {
        this.name = name;
        this.description = description;
        this.vocations = vocations;
        this.level = level;
        this.image = image;
    }

    public String getName()            { return name; }
    public String getDescription()     { return description; }
    public List<String> getVocations() { return vocations; }
    public int getLevel()              { return level; }
    public String getImage()           { return image; }

    /** True if a character of this vocation can wield the weapon. */
    public boolean isForVocation(String vocation) {
        return vocations.contains(vocation.toLowerCase());
    }

    /** ArrayAdapter shows toString(), so dropdowns display the name. */
    @Override
    public String toString() {
        return name;
    }
}