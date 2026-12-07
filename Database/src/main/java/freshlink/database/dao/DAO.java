package freshlink.database.dao;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * Generic interface (Lectures 5 and 7) for the DAO classes that read one kind of row.
 * T is the model class, e.g. DAO&lt;Product&gt; is implemented by ProductDAO.
 *
 * Database tier (tier 3). DAO = "Data Access Object": a class whose only job is to run the SQL
 * for one table and turn rows into Java objects. The Controller tier calls DAOs; it never writes SQL.
 *
 * Java concepts shown:
 * - interface: only method headers, every implementing class must write the bodies;
 * - generics: the type parameter T lets one interface work for products, orders, users, ...
 *   and the compiler checks the types (no casts needed);
 * - checked exception: every method may throw SQLException, so the caller must handle it.
 */
public interface DAO<T> {

    /**
     * The row with this id, or null if there is none.
     *
     * @param id primary key
     * @return the object, or null
     * @throws SQLException if the database cannot be read
     */
    T findById(int id) throws SQLException;

    /**
     * All rows of the table.
     *
     * @return a list (empty if the table is empty)
     * @throws SQLException if the database cannot be read
     */
    ArrayList<T> findAll() throws SQLException;
}
