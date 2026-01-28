package io.arona74.surveyorfactions;

import folk.sisby.surveyor.WorldSummary;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SurveyorFactions implements ModInitializer {
	public static final String ID = "surveyorfactions";
	public static final Logger LOGGER = LoggerFactory.getLogger(ID);

	@Override
	public void onInitialize() {
		LOGGER.info("[SurveyorFactions] Initializing...");
		WorldSummary.enableLandmarks();

		if (FabricLoader.getInstance().isModLoaded("factions")) {
			FactionsCompat.init();
			LOGGER.info("[SurveyorFactions] Factions integration enabled!");
		} else {
			LOGGER.warn("[SurveyorFactions] Factions mod not found!");
		}
	}
}
