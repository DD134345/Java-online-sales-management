package freshlink.database.dao;

import java.sql.SQLException;
import java.util.ArrayList;

/**
 * Generic interface (Lectures 5 and 7) for the DAO classes that read one kind of row.
 * T is the model class, e.g. DAO&lt;Product&gt; is implemented by ProductDAO.
 */
public interface DAO<T> {

    /** The row with this id, or null if there is none. */
    T findById(int id) throws SQLException;

    /** All rows of the table. */
    ArrayList<T> findAll() throws SQLException;
}
