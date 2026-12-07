package freshlink.ui;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks the 3-tier rule: the GUI talks only to the Controller tier.
 * No GUI class may use a DAO class or JDBC (java.sql) directly.
 *
 * How it works: the test reads the SOURCE CODE of every file in the UI folder as text and fails
 * if one of them mentions a DAO package, JDBC, or the database connection classes. So if someone
 * later writes SQL in a Swing screen by mistake, "mvn install" fails and shows which file broke the rule.
 *
 * Why importing the model classes (Product, Order, User ...) is allowed: they are plain data
 * objects that every tier passes to the next one (the "Model" of MVC). Only the classes that touch
 * the database (DAOs, DBConnection, DBSetup, JDBC) are forbidden in the GUI.
 */
class TierRuleTest {

    /** Every UI source file is free of DAO, JDBC and database-connection code. */
    @Test
    void guiDoesNotUseTheDatabaseTier() throws Exception {
        // the folder with the GUI source files (the path is relative to the UI/UX module)
        File folder = new File("src/main/java/freshlink/ui");
        File[] files = folder.listFiles();
        for (File f : files) {
            // read the whole .java file as one String
            String code = Files.readString(f.toPath());
            // each check has a message that names the file if it fails
            assertFalse(code.contains("freshlink.database.dao"), f.getName() + " uses a DAO");
            assertFalse(code.contains("java.sql"), f.getName() + " uses JDBC");
            assertFalse(code.contains("freshlink.database.DB"), f.getName() + " opens the database");
        }
    }
}
