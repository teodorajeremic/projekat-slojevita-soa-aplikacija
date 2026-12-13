package rs.ac.fink.voznipark.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;

// pristup tabeli servis (istorija servisa)
// kao i ostali DAO: konekciju dobija od servisa
public class ServisDao {

    // otvara novi servis
    // zavrsetak ostaje NULL dok je vozilo na servisu
    public void insert(Connection con, int voziloId, int kilometraza, LocalDateTime pocetak, String opis)
            throws SQLException {
        String sql = "INSERT INTO servis (vozilo_id, kilometraza, pocetak, opis) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, voziloId);
            ps.setInt(2, kilometraza);
            ps.setObject(3, pocetak);
            ps.setString(4, opis);
            ps.executeUpdate();
        }
    }

    // zatvara servis koji je u toku (onaj kome je zavrsetak jos NULL)
    public void zavrsi(Connection con, int voziloId, LocalDateTime zavrsetak) throws SQLException {
        String sql = "UPDATE servis SET zavrsetak = ? WHERE vozilo_id = ? AND zavrsetak IS NULL";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, zavrsetak);
            ps.setInt(2, voziloId);
            ps.executeUpdate();
        }
    }
}
