package io.github.dariusgm.entropy;

import io.github.dariusgm.entropy.config.EntropyConfig;
import java.io.IOException;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Server-side entry point. Blocks around each player slowly dissolve into air.
 * Runs on dedicated servers and in singleplayer (the integrated server).
 */
public class Entropy implements ModInitializer {

	public static final String MOD_ID = "entropy";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static EntropyManager manager;

	@Override
	public void onInitialize() {
		Path configFile = FabricLoader.getInstance().getConfigDir().resolve(EntropyConfig.FILE_NAME);
		EntropyConfig config = loadConfig(configFile);
		manager = new EntropyManager(config, configFile);

		ServerTickEvents.END_SERVER_TICK.register(server -> manager.tick(server));
		ServerPlayerEvents.JOIN.register(manager::onJoin);
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> manager.onRespawn(newPlayer));

		// The integrated server reuses this JVM and this mod instance, so per-world state must be
		// cleared whenever a server starts or stops. Otherwise it would leak into the next world.
		ServerLifecycleEvents.SERVER_STARTING.register(server -> manager.onServerStarting());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> manager.onServerStopped());

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				EntropyCommands.register(dispatcher, manager));

		LOGGER.info("Entropy loaded (config: {})", configFile);
	}

	public static EntropyManager manager() {
		return manager;
	}

	private static EntropyConfig loadConfig(Path configFile) {
		try {
			return EntropyConfig.loadOrCreate(configFile, LOGGER::warn);
		} catch (IOException e) {
			LOGGER.error("Could not read or write {}, using defaults", configFile, e);
			return EntropyConfig.defaults();
		}
	}
}
