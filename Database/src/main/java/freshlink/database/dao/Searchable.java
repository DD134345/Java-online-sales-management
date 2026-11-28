package freshlink.database.dao;

import java.sql.SQLException;
import java.util.ArrayList;

/** A DAO whose rows can be found by a keyword typed in a search box. */
public interface Searchable<T> {

    ArrayList<T> search(String keyword) throws SQLException;
}
