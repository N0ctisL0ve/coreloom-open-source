package net.coreloom;

import net.coreloom.config.CoreloomConfig;
import net.coreloom.memory.Interner;
import net.coreloom.util.Compat;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Coreloom implements ModInitializer {
    public static final String MOD_ID = "coreloom";
    public static final Logger LOG = LoggerFactory.getLogger("Coreloom");

    private static volatile CoreloomConfig config;

    public static CoreloomConfig cfg() {
        CoreloomConfig c = config;
        if (c == null) {
            synchronized (Coreloom.class) {
                c = config;
                if (c == null) {
                    c = CoreloomConfig.load();
                    config = c;
                }
            }
        }
        return c;
    }

    public static void setConfig(CoreloomConfig next) {
        config = next;
        next.save();
        Interner.setEnabled(next.stringIntern && interningAllowed());
    }

    private static boolean interningAllowed() {
        return !Compat.FERRITE_CORE && !Compat.MODERN_FIX;
    }

    @Override
    public void onInitialize() {
        CoreloomConfig c = cfg();
        Interner.setEnabled(c.stringIntern && interningAllowed());
        Compat.log();
        LOG.info("Coreloom ready: entityCulling={} blockEntityCulling={} throttle={}",
                c.entityCulling, c.blockEntityCulling, c.entityThrottle);
    }
}
