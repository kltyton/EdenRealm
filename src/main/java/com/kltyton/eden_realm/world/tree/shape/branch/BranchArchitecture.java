package com.kltyton.eden_realm.world.tree.shape.branch;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.world.tree.TreeSpecies;

/** Normalized trunk forks, scaffold boughs and foliage attachments for each broadleaf species. */
public final class BranchArchitecture {
    public record Joint(int parent, double x, double y, double z, int radius, double width, double length) {
        public boolean hasFoliage() { return width > 0; }
    }

    private BranchArchitecture() { }

    private static Joint branch(int parent, double x, double y, double z, int radius) {
        return new Joint(parent, x, y, z, radius, 0, 0);
    }

    private static Joint crown(int parent, double x, double y, double z, double width, double length) {
        return new Joint(parent, x, y, z, 0, width, length);
    }

    public static Joint[] create(ERWoodSet wood, int variant) {
        if (variant < 0 || variant >= TreeSpecies.variantCount(wood))
            throw new IllegalArgumentException("Unknown tree variant " + wood + ": " + variant);
        if (variant > 0) return alternateArchitecture(wood, variant);
        return switch (wood) {
            case STARSHINE -> new Joint[] {
                branch(0,.05,.24,0,1), branch(1,-.06,.43,.03,1),
                branch(2,-.42,.61,-.08,1), crown(3,-.83,.69,-.16,3.6,3.1),
                branch(2,.40,.56,.11,1), crown(5,.88,.62,.23,3.8,3.0),
                branch(2,.03,.78,-.05,1), crown(7,.08,.94,-.13,3.2,2.7),
                crown(3,-.35,.80,-.48,2.8,2.8), crown(5,.48,.75,.59,3.0,2.8),
                crown(2,-.10,.51,.72,3.5,3.0)
            };
            case ANCIENT_SPIRIT -> new Joint[] {
                branch(0,.02,.22,-.03,3), branch(1,.19,.43,.04,3),
                branch(2,-.34,.61,.06,2), crown(3,-.84,.77,.13,5.0,4.5),
                crown(3,-.52,.91,-.34,4.5,4.0), branch(2,.47,.58,.08,2),
                crown(6,.98,.69,.15,4.8,4.0), crown(6,.62,.82,.49,4.1,3.8),
                branch(3,-.01,.79,-.10,2), crown(9,.10,.97,-.18,4.3,4.2),
                crown(9,-.10,.80,-.76,4.8,4.0), crown(2,-.13,.58,.81,4.6,3.9)
            };
            case BLAZING_FEATHER -> new Joint[] {
                branch(0,-.03,.27,.02,1), branch(1,.08,.52,-.03,1), branch(2,.02,.82,.03,1),
                crown(3,.04,.95,.02,1.8,2.0),
                branch(1,-.31,.48,.03,1), crown(5,-.53,.70,.08,2.1,2.8),
                branch(2,.36,.68,-.07,1), crown(7,.57,.88,-.12,2.0,2.6),
                crown(2,.02,.70,.47,1.9,2.5), crown(2,-.09,.59,-.43,1.8,2.4)
            };
            case DRAGON_SCALE -> new Joint[] {
                branch(0,.02,.28,.04,2), branch(1,-.05,.53,.01,1), branch(2,.04,.81,-.04,1),
                crown(3,.03,.96,-.06,3.2,2.8),
                branch(1,-.47,.47,-.09,1), crown(5,-.91,.54,-.16,4.0,2.7),
                branch(2,.41,.64,.07,1), crown(7,.84,.69,.16,3.7,2.8),
                crown(2,-.10,.65,.71,3.5,2.5), crown(3,.17,.84,-.64,3.1,2.5)
            };
            case GLOOMLIGHT -> new Joint[] {
                branch(0,-.10,.23,.03,2), branch(1,-.28,.46,.08,1), branch(2,-.03,.74,-.02,1),
                crown(3,-.13,.91,.06,2.8,2.5),
                branch(2,.40,.57,.10,1), crown(5,.82,.48,.21,3.1,2.7),
                branch(2,-.55,.59,-.09,1), crown(7,-.97,.45,-.16,3.2,2.5),
                crown(3,-.32,.69,-.62,2.7,2.5), crown(1,.12,.37,.52,2.3,2.2)
            };
            case MIST_VINE -> new Joint[] {
                branch(0,.02,.21,-.02,2), branch(1,-.27,.44,-.04,2), branch(1,.31,.42,.06,2),
                branch(2,-.47,.70,-.11,1), crown(4,-.91,.79,-.16,4.1,3.4),
                branch(3,.53,.65,.13,1), crown(6,.96,.73,.25,4.2,3.3),
                branch(2,-.04,.82,.06,1), crown(8,-.08,.96,.17,3.7,3.2),
                crown(4,-.42,.67,-.72,3.5,3.0), crown(3,.24,.56,.80,3.8,3.2)
            };
            case MORNING_DEW -> new Joint[] {
                branch(0,.02,.30,0,2), branch(1,-.03,.53,.04,2), branch(2,.09,.78,-.02,1),
                crown(3,.16,.96,-.06,2.4,2.6),
                branch(2,-.40,.68,.03,1), crown(5,-.76,.85,.10,2.7,2.9),
                branch(2,.38,.64,.09,1), crown(7,.78,.80,.17,2.6,2.8),
                crown(2,-.08,.74,.72,2.5,2.7), crown(3,.05,.85,-.61,2.3,2.6)
            };
            case AMBER -> new Joint[] {
                branch(0,-.03,.26,.02,3), branch(1,.08,.45,-.03,3),
                branch(2,-.43,.61,-.06,2), crown(3,-.94,.70,-.15,4.0,3.1),
                branch(2,.45,.58,.05,2), crown(5,.96,.67,.15,4.2,3.3),
                branch(2,.04,.80,-.02,1), crown(7,.02,.96,-.10,3.5,3.0),
                crown(3,-.49,.84,-.49,3.1,2.7), crown(5,.57,.78,.61,3.2,2.8),
                crown(2,-.10,.60,.83,3.7,3.0)
            };
            case WIND_CHIME_PINE -> new Joint[] {
                branch(0,.08,.25,.01,2), branch(1,.25,.49,-.03,1), branch(2,.46,.75,-.06,1),
                crown(3,.58,.94,-.07,3.2,2.5),
                branch(1,-.20,.44,.04,1), crown(5,-.59,.52,.10,3.3,2.7),
                branch(2,.63,.61,.09,1), crown(7,1.04,.67,.17,4.1,2.5),
                crown(3,.84,.82,.43,3.3,2.5), crown(2,.47,.58,-.66,3.4,2.4)
            };
            case FIRMAMENT -> new Joint[] {
                branch(0,.01,.31,-.01,2), branch(1,-.03,.57,.02,2), branch(2,.03,.84,-.01,1),
                crown(3,.04,.97,.02,2.3,2.1),
                branch(1,-.31,.50,.03,1), crown(5,-.64,.61,.08,2.9,2.5),
                branch(2,.29,.71,-.04,1), crown(7,.62,.80,-.09,2.6,2.4),
                crown(2,.03,.66,.57,2.8,2.5), crown(3,-.10,.86,-.48,2.4,2.2)
            };
            case CLOUD_CROWN -> new Joint[] {
                branch(0,-.08,.27,.02,1), branch(1,.02,.45,-.02,1),
                branch(2,-.39,.59,-.03,1), crown(3,-.92,.70,-.08,4.6,3.6),
                branch(2,.42,.58,.04,1), crown(5,.96,.71,.14,4.6,3.5),
                branch(2,.02,.73,.02,1), crown(7,-.04,.88,-.08,4.4,3.8),
                crown(3,-.31,.71,-.68,4.0,3.2), crown(5,.34,.72,.75,4.1,3.3)
            };
            case GOLDEN_BEECH -> new Joint[] {
                branch(0,-.02,.32,0,1), branch(1,.03,.57,.03,1), branch(2,-.02,.83,-.02,1),
                crown(3,-.01,.97,-.03,2.6,2.7),
                branch(2,-.35,.72,-.04,1), crown(5,-.72,.89,-.10,3.1,2.9),
                branch(1,.33,.55,.06,1), crown(7,.73,.75,.14,3.4,3.0),
                crown(2,-.12,.76,.65,3.0,3.0), crown(3,.15,.86,-.58,2.7,2.8)
            };
            case MOON_TIDE -> new Joint[] {
                branch(0,-.12,.23,.08,2), branch(1,.04,.43,.03,2),
                branch(2,-.39,.56,.02,1), crown(3,-.95,.66,.09,3.4,3.0),
                branch(2,.43,.55,-.07,1), crown(5,.89,.64,-.18,3.6,3.1),
                branch(2,.13,.75,.04,1), crown(7,.21,.91,.09,3.0,2.9),
                crown(3,-.51,.80,.39,3.0,2.8), crown(5,.50,.76,-.53,3.1,2.7),
                crown(2,.02,.51,.76,3.5,3.0)
            };
            case TWILIGHT_POMEGRANATE -> new Joint[] {
                branch(0,.06,.25,-.04,2), branch(1,-.08,.46,.03,2),
                branch(2,-.43,.62,.06,2), crown(3,-.91,.76,.15,4.3,3.4),
                branch(2,.39,.59,-.05,1), crown(5,.92,.72,-.13,4.1,3.4),
                branch(2,-.04,.81,-.01,1), crown(7,-.11,.96,-.11,3.7,3.3),
                crown(3,-.38,.84,.55,3.6,3.1), crown(5,.53,.84,-.55,3.7,3.2),
                crown(2,.12,.56,.77,4.0,3.2)
            };
            case SACRED_LIGHT -> new Joint[] {
                branch(0,-.06,.29,.01,2), branch(1,.02,.53,-.02,1), branch(2,-.02,.80,.02,1),
                crown(3,-.04,.97,.03,2.6,2.5),
                branch(1,-.34,.49,.04,1), crown(5,-.68,.70,.12,3.0,2.9),
                branch(2,.33,.70,-.03,1), crown(7,.65,.87,-.08,2.9,2.7),
                crown(2,-.09,.72,.60,2.7,2.8), crown(3,.09,.88,-.55,2.5,2.6)
            };
            case RIDGE_PINE -> new Joint[] {
                branch(0,-.13,.22,.02,2), branch(1,-.02,.41,-.04,1), branch(2,.17,.68,-.02,1),
                crown(3,.26,.92,.05,3.4,2.9),
                branch(2,-.40,.53,.06,1), crown(5,-.95,.61,.15,4.4,3.1),
                branch(2,.45,.50,-.08,1), crown(7,.99,.58,-.20,4.3,3.0),
                crown(3,-.30,.80,-.52,3.7,2.8), crown(3,.57,.76,.50,3.8,3.0)
            };
            case HONEY_MAPLE -> new Joint[] {
                branch(0,-.02,.24,0,2), branch(1,.04,.41,.02,1),
                branch(2,-.38,.63,-.05,1), crown(3,-.78,.82,-.12,3.7,3.3),
                branch(2,.42,.59,.05,1), crown(5,.84,.76,.15,3.8,3.4),
                branch(2,.04,.80,-.03,1), crown(7,.06,.96,-.08,3.4,3.1),
                crown(3,-.35,.74,-.62,3.3,3.0), crown(5,.35,.69,.68,3.5,3.2)
            };
            case KING_TREE -> new Joint[] {
                branch(0,.02,.20,-.02,4), branch(1,-.07,.38,.04,4),
                branch(2,-.39,.57,.06,3), branch(3,-.68,.78,-.06,2),
                crown(4,-.96,.88,-.16,5.7,4.7), crown(3,-.62,.66,.49,5.2,4.4),
                branch(2,.42,.54,-.04,3), branch(7,.71,.73,.07,2),
                crown(8,1.02,.84,.14,5.8,4.8), crown(7,.63,.66,-.48,5.3,4.4),
                branch(2,-.02,.76,.01,2), crown(11,.03,.97,-.10,5.1,4.7),
                crown(11,-.26,.86,-.69,5.0,4.3), crown(3,-.18,.67,.86,5.6,4.5),
                crown(8,.27,.81,.72,5.0,4.3)
            };
            case FALLEN_BLOSSOM -> new Joint[] {
                branch(0,.12,.25,.02,2), branch(1,.34,.45,-.01,1),
                branch(2,.57,.62,.03,1), branch(3,.80,.70,.04,1),
                crown(4,1.08,.74,.09,4.0,3.5),
                crown(3,.58,.85,-.35,3.5,3.3), crown(2,.03,.71,-.09,3.7,3.1),
                crown(2,-.42,.53,.18,3.4,3.0), crown(3,.52,.60,.66,3.8,3.3),
                crown(4,.89,.57,-.40,3.5,3.1)
            };

            case ICE_CRYSTAL_PINE, SILVER_FROST_FIR, SKY_CYPRESS, TIDE_SONG, SEA_CROWN ->
                    throw new IllegalArgumentException("Tree has a dedicated needle or palm architecture: " + wood.id());
        };
    }

    private static Joint[] alternateArchitecture(ERWoodSet wood, int variant) {
        return switch (wood) {
            case GLOOMLIGHT -> new Joint[] {
                    branch(0,0,.18,0,3), branch(1,-.12,.35,.02,3),
                    branch(2,-.42,.60,0,2), branch(2,.43,.58,0,2), branch(2,0,.76,0,1),
                    crown(3,-.90,.70,-.10,3.5,3), crown(3,-.52,.82,.35,3.4,3),
                    crown(4,.93,.68,.08,3.5,3), crown(4,.56,.82,-.30,3.4,3),
                    crown(5,0,.96,0,3.4,3), crown(2,0,.54,.75,3.2,2.8)
            };
            case MIST_VINE -> variant == 1 ? new Joint[] {
                    branch(0,0,.20,0,3), branch(1,-.42,.54,-.02,2),
                    branch(1,.42,.53,.03,2), branch(1,0,.78,0,2),
                    crown(2,-.91,.68,-.08,4,3.5), crown(2,-.55,.84,.28,4,3.4),
                    crown(3,.91,.68,.08,4,3.5), crown(3,.55,.83,-.28,4,3.4),
                    crown(4,0,.96,0,4.5,3.8), crown(1,0,.60,.75,4,3.5)
            } : new Joint[] {
                    branch(0,0,.20,0,3), branch(1,-.40,.55,0,2), branch(1,.40,.55,0,2), branch(1,0,.74,0,1),
                    crown(2,-.90,.65,-.08,4.4,3.8), crown(3,.90,.65,.08,4.4,3.8),
                    crown(2,-.52,.81,-.25,4.1,3.5), crown(3,.52,.81,.25,4.1,3.5),
                    crown(1,0,.58,-.82,4,3.5), crown(1,0,.58,.82,4,3.5),
                    crown(2,-.25,.74,.36,3.5,3), crown(3,.25,.74,-.36,3.5,3), crown(4,0,.92,0,4,3.5)
            };
            case MORNING_DEW -> variant == 1 ? new Joint[] {
                    branch(0,0,.24,0,1), branch(1,0,.52,0,1), branch(2,0,.76,0,1),
                    crown(3,0,.93,0,2.7,2.5), crown(2,-1.0,.68,0,2.8,2.5),
                    crown(2,1.0,.67,0,2.8,2.5), crown(2,0,.64,.92,2.5,2.4),
                    crown(3,0,.77,-.92,2.5,2.4)
            } : new Joint[] {
                    branch(0,0,.24,0,1), branch(1,0,.49,0,1), branch(2,0,.72,0,1),
                    crown(3,0,.96,0,2.9,2.6), crown(3,-.55,.81,-.15,2.6,2.4),
                    crown(3,.55,.79,.15,2.8,2.5), crown(2,-1.0,.64,.10,2.8,2.5),
                    crown(2,1.0,.65,-.10,2.8,2.5), crown(2,0,.58,.95,2.6,2.4),
                    crown(3,0,.73,-.95,2.6,2.4)
            };
            case AMBER -> variant == 1 ? new Joint[] {
                    branch(0,-.05,.18,.03,3), branch(1,-.28,.44,.06,3), branch(1,.35,.38,-.04,2),
                    branch(2,-.55,.72,-.05,2), branch(3,.56,.65,.05,1),
                    crown(4,-.55,.94,0,3.7,3), crown(4,-.92,.77,-.25,3.5,3),
                    crown(4,-.34,.75,.43,3.4,3), crown(5,.90,.75,.15,3.5,3),
                    crown(5,.47,.86,-.28,3.5,3), crown(3,.25,.57,.70,3.3,2.8)
            } : new Joint[] {
                    branch(0,0,.20,0,2), branch(1,0,.38,0,1),
                    branch(2,-.42,.62,0,1), branch(2,.42,.62,0,1), branch(2,0,.75,0,1),
                    crown(3,-.90,.70,0,3.6,3), crown(3,-.55,.88,-.25,3.3,2.8),
                    crown(4,.90,.70,0,3.6,3), crown(4,.55,.88,.25,3.3,2.8),
                    crown(5,0,.96,-.10,3.4,3), crown(2,0,.58,.80,3.5,3)
            };
            case FIRMAMENT -> variant == 1 ? new Joint[] {
                    branch(0,0,.30,0,2), branch(1,0,.50,0,2), branch(2,0,.70,0,1),
                    branch(3,0,.90,0,1), crown(4,0,.98,0,1.5,1.5),
                    crown(3,-.32,.79,0,1.9,1.8), crown(3,.32,.80,0,1.9,1.8),
                    crown(2,-.47,.58,0,2.2,1.9), crown(2,.47,.59,0,2.2,1.9),
                    crown(2,0,.56,.43,2.0,1.8), crown(3,0,.73,-.35,1.9,1.8),
                    crown(1,-.48,.40,-.12,2.1,1.8), crown(1,.48,.42,.12,2.1,1.8)
            } : new Joint[] {
                    branch(0,0,.30,0,2), branch(1,0,.50,0,2), branch(2,0,.72,0,1),
                    branch(3,0,.92,0,1), crown(4,0,.98,0,2.8,2.5),
                    crown(1,-.76,.43,0,3.2,2.7), crown(1,.76,.44,0,3.2,2.7),
                    crown(2,-.78,.64,-.10,3.3,2.8), crown(2,.78,.65,.10,3.3,2.8),
                    crown(2,0,.57,.70,3.1,2.6), crown(3,0,.78,-.62,3,2.6),
                    crown(3,-.45,.84,-.20,2.8,2.5)
            };
            default -> throw new IllegalArgumentException("No branched tree variants for " + wood);
        };
    }
}
