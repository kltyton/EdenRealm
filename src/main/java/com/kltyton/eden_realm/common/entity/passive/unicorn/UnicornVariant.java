package com.kltyton.eden_realm.common.entity.passive.unicorn;

import com.kltyton.eden_realm.ERConstants;
import net.minecraft.resources.Identifier;

public enum UnicornVariant {
    BLUE_FEATHER("blue_feather", "Blue Feather Unicorn", "蓝羽独角兽", false, true),
    ICE_CRYSTAL("ice_crystal", "Ice Crystal Unicorn", "冰晶独角兽", true, false),
    RAINBOW("rainbow", "Rainbow Unicorn", "彩虹独角兽", false, true),
    DAWN("dawn", "Dawn Unicorn", "晨曦独角兽", false, true),
    ROSY_CLOUD("rosy_cloud", "Rosy Cloud Unicorn", "粉霞独角兽", false, true),
    FOREST_FEATHER("forest_feather", "Forest Feather Unicorn", "森羽独角兽", false, true),
    STARRY_SKY("starry_sky", "Starry Sky Unicorn", "星空独角兽", false, true);

    public static final Identifier DEFAULT_SADDLE_MODEL =
            ERConstants.id("entity/passive/unicorn/saddle/unicorn_saddle");
    public static final Identifier DEFAULT_SADDLE_TEXTURE =
            ERConstants.id("textures/entity/passive/unicorn/unicorn_saddle.png");

    private final String id;
    private final String englishName;
    private final String chineseName;
    private final boolean frostWalker;
    private final boolean authoredSaddleModel;

    UnicornVariant(String id, String englishName, String chineseName, boolean frostWalker, boolean authoredSaddleModel) {
        this.id = id;
        this.englishName = englishName;
        this.chineseName = chineseName;
        this.frostWalker = frostWalker;
        this.authoredSaddleModel = authoredSaddleModel;
    }

    public String id() { return id; }
    public String entityId() { return id + "_unicorn"; }
    public String spawnEggId() { return id + "_unicorn_spawn_egg"; }
    public String saddleId() { return id + "_unicorn_saddle"; }
    public String englishName() { return englishName; }
    public String chineseName() { return chineseName; }
    public String englishSaddleName() { return englishName + " Saddle"; }
    public String chineseSaddleName() { return chineseName + "鞍"; }
    public String englishSpawnEggName() { return englishName + " Spawn Egg"; }
    public String chineseSpawnEggName() { return chineseName + "刷怪蛋"; }
    public boolean hasFrostWalker() { return frostWalker; }
    public boolean hasAuthoredSaddleModel() { return authoredSaddleModel; }

    public Identifier adultModel() { return ERConstants.id("entity/passive/unicorn/" + id + "_unicorn"); }
    public Identifier babyModel() { return ERConstants.id("entity/passive/unicorn/" + id + "_unicorn_baby"); }
    public Identifier adultTexture() { return ERConstants.id("textures/entity/passive/unicorn/" + id + "_unicorn.png"); }
    public Identifier babyTexture() { return ERConstants.id("textures/entity/passive/unicorn/" + id + "_unicorn_baby.png"); }
    public Identifier saddleModel() {
        return authoredSaddleModel
                ? ERConstants.id("entity/passive/unicorn/saddle/" + saddleId())
                : DEFAULT_SADDLE_MODEL;
    }
    public Identifier saddleTexture() {
        return authoredSaddleModel
                ? ERConstants.id("textures/entity/passive/unicorn/" + saddleId() + ".png")
                : DEFAULT_SADDLE_TEXTURE;
    }
    public Identifier hoofEffectId() { return ERConstants.id("unicorn/" + id + "_hoof"); }
}
