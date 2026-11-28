package com.kltyton.eden_realm.client.animation.pose;

import com.kltyton.lumenfx.api.client.render.VfxRenderViews;

/** Display-frame ownership and sampling time, established before camera and entity extraction. */
public final class RenderFrameClock {
    public enum Purpose { DISPLAY, AUXILIARY }

    private static long frame;
    private static float displayPartialTick;
    private static boolean displaying;

    private RenderFrameClock() { }

    public static void beginFrame(float partialTick) {
        frame++;
        displayPartialTick = partialTick;
        displaying = true;
    }

    public static void endFrame() { displaying = false; }

    public static Purpose purposeFor(float partialTick, boolean frozen) {
        float expected = frozen ? 1 : displayPartialTick;
        return displaying && partialTick == expected ? Purpose.DISPLAY : Purpose.AUXILIARY;
    }

    public static boolean publishesDisplaySamples(float partialTick, boolean frozen) {
        return purposeFor(partialTick, frozen) == Purpose.DISPLAY && !VfxRenderViews.isShadowView();
    }

    public static long current() { return frame; }
}
