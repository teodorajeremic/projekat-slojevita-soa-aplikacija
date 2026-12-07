package rs.ac.fink.voznipark.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// pristup tabeli korisnik
// za sada nam treba samo provera da li korisnik postoji
public class KorisnikDao {

    public boolean exists(Connection con, int id) throws SQLException {
        String sql = "SELECT COUNT(*) FROM korisnik WHERE korisnik_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }
}
