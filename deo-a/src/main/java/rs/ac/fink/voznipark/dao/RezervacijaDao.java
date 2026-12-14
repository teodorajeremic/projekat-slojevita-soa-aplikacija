package rs.ac.fink.voznipark.dao;

import rs.ac.fink.voznipark.model.Rezervacija;
import rs.ac.fink.voznipark.model.StatusRezervacije;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// pristup tabeli rezervacija
// kao i VoziloDao: konekciju dobija od servisa, ne otvara je, ne zatvara i ne radi commit
public class RezervacijaDao {

    // registracija se cita iz tabele vozilo
    private static final String COLUMNS =
            "r.rezervacija_id, r.vozilo_id, v.registracija, r.korisnik_id, r.pocetak, r.kraj, r.status, "
            + "r.km_pri_vracanju, r.kreirana";
    private static final String FROM = " FROM rezervacija r JOIN vozilo v ON v.vozilo_id = r.vozilo_id";

    // vraca rezervaciju, ili null ako ne postoji
    public Rezervacija findById(Connection con, int id) throws SQLException {
        String sql = "SELECT " + COLUMNS + FROM + " WHERE r.rezervacija_id = ?";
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

    // koliko aktivnih rezervacija ima korisnik (pravilo: najvise 2)
    public int countAktivneZaKorisnika(Connection con, int korisnikId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rezervacija WHERE korisnik_id = ? AND status = 'AKTIVNA'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, korisnikId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // da li vozilo vec ima aktivnu rezervaciju koja se preklapa sa terminom [pocetak, kraj)
    // dva termina se preklapaju ako: postojeci.pocetak < novi.kraj I postojeci.kraj > novi.pocetak
    public boolean postojiPreklapanje(Connection con, int voziloId, LocalDateTime pocetak,
                                      LocalDateTime kraj) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rezervacija "
                + "WHERE vozilo_id = ? AND status = 'AKTIVNA' AND pocetak < ? AND kraj > ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, voziloId);
            ps.setObject(2, kraj);
            ps.setObject(3, pocetak);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // upisuje novu rezervaciju i vraca id koji je dodelila baza
    public int insert(Connection con, Rezervacija r) throws SQLException {
        String sql = "INSERT INTO rezervacija (vozilo_id, korisnik_id, pocetak, kraj, status, kreirana) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getVoziloId());
            ps.setInt(2, r.getKorisnikId());
            ps.setObject(3, r.getPocetak());
            ps.setObject(4, r.getKraj());
            ps.setString(5, r.getStatus().name());
            ps.setObject(6, r.getKreirana());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // ResultSet red -> objekat
    private Rezervacija map(ResultSet rs) throws SQLException {
        Rezervacija r = new Rezervacija();
        r.setId(rs.getInt("rezervacija_id"));
        r.setVoziloId(rs.getInt("vozilo_id"));
        r.setRegistracija(rs.getString("registracija"));
        r.setKorisnikId(rs.getInt("korisnik_id"));
        r.setPocetak(rs.getObject("pocetak", LocalDateTime.class));
        r.setKraj(rs.getObject("kraj", LocalDateTime.class));
        r.setStatus(StatusRezervacije.valueOf(rs.getString("status")));
        r.setKmPriVracanju(rs.getObject("km_pri_vracanju", Integer.class));   // moze biti NULL
        r.setKreirana(rs.getObject("kreirana", LocalDateTime.class));
        return r;
    }

    // otkazivanje: menja samo status
    public void updateStatus(Connection con, int id, StatusRezervacije status) throws SQLException {
        String sql = "UPDATE rezervacija SET status = ? WHERE rezervacija_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // vracanje vozila: rezervacija postaje ZAVRSENA i pamti se kilometraza
    public void zavrsi(Connection con, int id, int kmPriVracanju) throws SQLException {
        String sql = "UPDATE rezervacija SET status = 'ZAVRSENA', km_pri_vracanju = ? WHERE rezervacija_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, kmPriVracanju);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // jedna stranica rezervacija
    // filteri koji su null se preskacu (isto kao VoziloDao.findAll)
    public List<Rezervacija> findAll(Connection con, Integer voziloId, StatusRezervacije status,
                                     int limit, int offset) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + FROM + where(voziloId, status, params)
                + " ORDER BY r.rezervacija_id LIMIT ? OFFSET ?";
        params.add(limit);
        params.add(offset);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Rezervacija> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    // ukupan broj rezervacija za iste filtere
    public long count(Connection con, Integer voziloId, StatusRezervacije status) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM rezervacija r" + where(voziloId, status, params);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    // WHERE deo za filtere
    private String where(Integer voziloId, StatusRezervacije status, List<Object> params) {
        List<String> uslovi = new ArrayList<>();
        if (voziloId != null) {
            uslovi.add("r.vozilo_id = ?");
            params.add(voziloId);
        }
        if (status != null) {
            uslovi.add("r.status = ?");
            params.add(status.name());
        }
        return uslovi.isEmpty() ? "" : " WHERE " + String.join(" AND ", uslovi);
    }
}
