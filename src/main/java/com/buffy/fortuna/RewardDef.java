package com.buffy.fortuna;

public class RewardDef {
    public String itemId;
    public int count;
    public int weight;

    public RewardDef(String itemId, int count, int weight) {
        this.itemId = itemId;
        this.count = Math.max(1, count);
        this.weight = Math.max(1, weight);
    }
}
