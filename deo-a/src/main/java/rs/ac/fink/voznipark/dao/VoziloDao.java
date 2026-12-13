package rs.ac.fink.voznipark.dao;

import rs.ac.fink.voznipark.model.Kategorija;
import rs.ac.fink.voznipark.model.StatusVozila;
import rs.ac.fink.voznipark.model.Vozilo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// pristup tabeli vozilo
// DAO ne otvara i ne zatvara konekciju i ne radi commit
// konekciju dobija od servisa  koji upravlja transakcijom

public class VoziloDao {

    private static final String COLUMNS =
            "vozilo_id, registracija, marka, model, godina_proizvodnje, kategorija, status, "
            + "kilometraza, km_poslednjeg_servisa, version";

    // vraca vozilo, ili null ako ne postoji
    public Vozilo findById(Connection con, int id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM vozilo WHERE vozilo_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
                return null;   // nema takvog reda
            }
        }
    }

    // jedna stranica vozila
    public List<Vozilo> findAll(Connection con, StatusVozila status, Kategorija kategorija,
                                int limit, int offset) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM vozilo" + where(status, kategorija, params)
                + " ORDER BY vozilo_id LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            setParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<Vozilo> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    // ukupan broj vozila za iste filtere
    public long count(Connection con, StatusVozila status, Kategorija kategorija) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM vozilo" + where(status, kategorija, params);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            setParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    // broj vozila koja se racunaju u kapacitet (sva osim otpisanih)
    public int countUVoznomParku(Connection con) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vozilo WHERE status <> 'OTPISANO'";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // proveravamo da li registraciju vec ima neko drugo vozilo
    public boolean existsByRegistracija(Connection con, String registracija, Integer excludeId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM vozilo WHERE registracija = ? AND vozilo_id <> ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, registracija);
            ps.setInt(2, excludeId == null ? 0 : excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // proveravamo da li vozilo ima aktivnu rezervaciju (tada ne moze da se otpise)
    public boolean hasAktivneRezervacije(Connection con, int voziloId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rezervacija WHERE vozilo_id = ? AND status = 'AKTIVNA'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, voziloId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // kreira novo vozilo i vraca id
    public int insert(Connection con, Vozilo v) throws SQLException {
        String sql = "INSERT INTO vozilo (registracija, marka, model, godina_proizvodnje, kategorija, "
                + "status, kilometraza, km_poslednjeg_servisa) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, v.getRegistracija());
            ps.setString(2, v.getMarka());
            ps.setString(3, v.getModel());
            ps.setInt(4, v.getGodinaProizvodnje());
            ps.setString(5, v.getKategorija().name());
            ps.setString(6, v.getStatus().name());
            ps.setInt(7, v.getKilometraza());
            ps.setInt(8, v.getKmPoslednjegServisa());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // menja opisne podatke vozila
    public void update(Connection con, Vozilo v) throws SQLException {
        String sql = "UPDATE vozilo SET registracija = ?, marka = ?, model = ?, godina_proizvodnje = ?, "
                + "kategorija = ? WHERE vozilo_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, v.getRegistracija());
            ps.setString(2, v.getMarka());
            ps.setString(3, v.getModel());
            ps.setInt(4, v.getGodinaProizvodnje());
            ps.setString(5, v.getKategorija().name());
            ps.setInt(6, v.getId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection con, int id, StatusVozila status) throws SQLException {
        String sql = "UPDATE vozilo SET status = ? WHERE vozilo_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // kreira WHERE deo za filtere i kreira listu parametara

    private String where(StatusVozila status, Kategorija kategorija, List<Object> params) {
        List<String> uslovi = new ArrayList<>();
        if (status != null) {
            uslovi.add("status = ?");
            params.add(status.name());
        }
        if (kategorija != null) {
            uslovi.add("kategorija = ?");
            params.add(kategorija.name());
        }
        return uslovi.isEmpty() ? "" : " WHERE " + String.join(" AND ", uslovi);
    }

    private void setParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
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

    // posle vracanja vozila upisuje novu kilometrazu
    public void updateKilometraza(Connection con, int id, int kilometraza) throws SQLException {
        String sql = "UPDATE vozilo SET kilometraza = ? WHERE vozilo_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, kilometraza);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // zavrsetak servisa: vozilo je opet DOSTUPNO, a servis je uradjen na trenutnoj kilometrazi
    public void zavrsiServis(Connection con, int id) throws SQLException {
        String sql = "UPDATE vozilo SET status = 'DOSTUPNO', km_poslednjeg_servisa = kilometraza "
                + "WHERE vozilo_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // PESIMISTICKA ZASTITA
    // baza zakljucava red vozila do commit-a ili rollback-a ove transakcije
    // svaka druga transakcija koja trazi isti red sa FOR UPDATE ceka dok se on ne otkljuca
    // vraca vozilo, ili null ako ne postoji
    public Vozilo findByIdForUpdate(Connection con, int id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM vozilo WHERE vozilo_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
                return null;   // nema takvog reda
            }
        }
    }

    // OPTIMISTICKA ZASTITA
    // povecava verziju vozila, ali samo ako je i dalje ona koju smo procitali
    // vraca false ako je neko drugi u medjuvremenu promenio verziju (0 izmenjenih redova)
    public boolean povecajVerziju(Connection con, int id, int procitanaVerzija) throws SQLException {
        String sql = "UPDATE vozilo SET version = version + 1 WHERE vozilo_id = ? AND version = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, procitanaVerzija);
            int izmenjeno = ps.executeUpdate();
            return izmenjeno == 1;
        }
    }
}
