package com.fastasyncworldedit.core.util;

public class FoliaUtil {

    private static final boolean FOLIA_DETECTED =
            hasClass("io.papermc.paper.threadedregions.RegionizedServer")
                    || hasClass("io.papermc.paper.threadedregions.ThreadedRegionizer")
                    || hasClass("io.canvasmc.canvas.ThreadedBukkitServer");

    public static boolean isFoliaServer() {
        return FOLIA_DETECTED;
    }

    private static boolean hasClass(String name) {
        try {
            Class.forName(name, false, FoliaUtil.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
