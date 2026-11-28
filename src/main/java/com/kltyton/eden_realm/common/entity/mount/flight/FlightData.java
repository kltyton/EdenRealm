package com.kltyton.eden_realm.common.entity.mount.flight;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;

/** Each entity class owns its synchronized keys; the flight lifecycle owns their values. */
public record FlightData(EntityDataAccessor<Boolean> flying, EntityDataAccessor<Integer> controls,
                         EntityDataAccessor<Boolean> takingOff, EntityDataAccessor<Float> boost,
                         EntityDataAccessor<Float> dive, EntityDataAccessor<Boolean> autonomous) {
    public void define(SynchedEntityData.Builder builder) {
        builder.define(flying, false);
        builder.define(controls, 0);
        builder.define(takingOff, false);
        builder.define(boost, 0F);
        builder.define(dive, 0F);
        builder.define(autonomous, false);
    }
}
