package io.arona74.surveyorfactions.client;

/**
 * Client-side compatibility handler.
 *
 * Note: Unlike OPAC (which syncs claim data to clients), Factions only stores
 * claim data on the server. Therefore, we don't do client-side landmark updates.
 * Surveyor handles syncing landmarks from server to client automatically.
 */
public class FactionsCompatClient {
    public static void init() {
        // No client-side initialization needed.
        // Landmarks are managed server-side and Surveyor syncs them to clients.
    }
}
