package com.buffy.fortuna;

import java.util.ArrayList;
import java.util.List;

public class CaseDef {
    public String id;
    public String displayName;
    public String iconId;
    public double cost;
    public List<RewardDef> rewards = new ArrayList<RewardDef>();

    public CaseDef(String id, String displayName, String iconId, double cost) {
        this.id = id;
        this.displayName = displayName;
        this.iconId = iconId;
        this.cost = cost;
    }

    public int totalWeight() {
        int sum = 0;
        for (RewardDef r : rewards) {
            sum += r.weight;
        }
        return Math.max(1, sum);
    }

    public double chance(RewardDef reward) {
        return reward.weight * 100.0 / totalWeight();
    }
}
