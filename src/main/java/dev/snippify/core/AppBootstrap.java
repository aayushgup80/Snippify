package dev.snippify.core;

import dev.snippify.storage.Database;

import java.sql.SQLException;

/**
 * Coordinates startup tasks that must complete before the UI is shown.
 */
public final class AppBootstrap {
    private AppBootstrap() {
    }

    public static void initialize() throws SQLException {
        Database.initialize();
    }
}
