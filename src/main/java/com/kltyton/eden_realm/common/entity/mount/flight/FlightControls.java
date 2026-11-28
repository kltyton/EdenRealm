package com.kltyton.eden_realm.common.entity.mount.flight;

/** Network control bits shared by rideable flying entities. */
public final class FlightControls {
    public static final int ASCEND = 1;
    public static final int DESCEND = 2;
    public static final int ACCELERATE = 4;
    public static final int LEVEL_PITCH = 8;
    public static final int MOVING = 16;
    public static final int FORWARD = 32;
    public static final int ALL = 63;

    private FlightControls() { }
}
