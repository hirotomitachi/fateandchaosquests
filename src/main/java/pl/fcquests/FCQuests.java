package pl.fcquests;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import pl.fcquests.config.JournalConfig;
import pl.fcquests.net.Net;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod(FCQuests.MODID)
public class FCQuests {
    public static final String MODID = "fcquests";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FCQuests() {
        try {
            Files.createDirectories(configDir().resolve("missions"));
        } catch (IOException e) {
            LOGGER.error("Could not create config directory", e);
        }
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, JournalConfig.SPEC, MODID + "/fcquests.toml");
        Net.register();
    }

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get().resolve(MODID);
    }
}
