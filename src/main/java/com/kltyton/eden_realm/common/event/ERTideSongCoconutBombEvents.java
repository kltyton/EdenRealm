package com.kltyton.eden_realm.common.event;

import com.kltyton.eden_realm.common.entity.projectile.ERTideSongCoconutBombEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public final class ERTideSongCoconutBombEvents {
    private ERTideSongCoconutBombEvents() {
    }

    public static void doubleLivingExplosionDamage(LivingDamageEvent.Pre event) {
        if (event.getSource().getDirectEntity() instanceof ERTideSongCoconutBombEntity) {
            event.setNewDamage(event.getNewDamage() * 2.0F);
        }
    }
}
