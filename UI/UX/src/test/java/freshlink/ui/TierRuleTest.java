package freshlink.ui;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks the 3-tier rule: the GUI talks only to the Controller tier.
 * No GUI class may use a DAO class or JDBC (java.sql) directly.
 */
class TierRuleTest {

    @Test
    void guiDoesNotUseTheDatabaseTier() throws Exception {
        File folder = new File("src/main/java/freshlink/ui");
        File[] files = folder.listFiles();
        for (File f : files) {
            String code = Files.readString(f.toPath());
            assertFalse(code.contains("freshlink.database.dao"), f.getName() + " uses a DAO");
            assertFalse(code.contains("java.sql"), f.getName() + " uses JDBC");
            assertFalse(code.contains("freshlink.database.DB"), f.getName() + " opens the database");
        }
    }
}
