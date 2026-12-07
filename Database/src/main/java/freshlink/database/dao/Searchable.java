package freshlink.database.dao;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * A DAO whose rows can be found by a keyword typed in a search box.
 *
 * Database tier (tier 3). A second small generic interface: a class can implement several
 * interfaces at the same time (e.g. ProductDAO implements both DAO&lt;Product&gt; and
 * Searchable&lt;Product&gt;), which is how Java allows "multiple inheritance" of types.
 */
public interface Searchable<T> {

    /**
     * Finds the rows that match a keyword.
     *
     * @param keyword text typed by the user
     * @return the matching objects (empty list if nothing matches)
     * @throws SQLException if the database cannot be read
     */
    ArrayList<T> search(String keyword) throws SQLException;
}
