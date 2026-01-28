package io.arona74.surveyorfactions.client;

import folk.sisby.surveyor.WorldSummary;
import io.arona74.surveyorfactions.SurveyorFactions;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class SurveyorFactionsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SurveyorFactions.LOGGER.info("[SurveyorFactions Client] Initializing...");
        WorldSummary.enableLandmarks();

        if (FabricLoader.getInstance().isModLoaded("factions")) {
            FactionsCompatClient.init();
            SurveyorFactions.LOGGER.info("[SurveyorFactions Client] Factions client integration enabled!");
        }
    }
}
