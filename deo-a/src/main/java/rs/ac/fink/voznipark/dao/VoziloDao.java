package rs.ac.fink.voznipark.dao;

import rs.ac.fink.voznipark.model.Kategorija;
import rs.ac.fink.voznipark.model.StatusVozila;
import rs.ac.fink.voznipark.model.Vozilo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

// Pristup tabeli vozilo
// DAO ne otvara i ne zatvara konekciju i ne radi commit
// konekciju dobija od servisa koji upravlja transakcijom

public class VoziloDao {

    private static final String COLUMNS =
            "vozilo_id, registracija, marka, model, godina_proizvodnje, kategorija, status, "
            + "kilometraza, km_poslednjeg_servisa, version";

    public Optional<Vozilo> findById(Connection con, int id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM vozilo WHERE vozilo_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    // ResultSet red -> objekat
    private Vozilo map(ResultSet rs) throws SQLException {
        Vozilo v = new Vozilo();
        v.setId(rs.getInt("vozilo_id"));
        v.setRegistracija(rs.getString("registracija"));
        v.setMarka(rs.getString("marka"));
        v.setModel(rs.getString("model"));
        v.setGodinaProizvodnje(rs.getInt("godina_proizvodnje"));
        v.setKategorija(Kategorija.valueOf(rs.getString("kategorija")));
        v.setStatus(StatusVozila.valueOf(rs.getString("status")));
        v.setKilometraza(rs.getInt("kilometraza"));
        v.setKmPoslednjegServisa(rs.getInt("km_poslednjeg_servisa"));
        v.setVersion(rs.getInt("version"));
        return v;
    }
}
