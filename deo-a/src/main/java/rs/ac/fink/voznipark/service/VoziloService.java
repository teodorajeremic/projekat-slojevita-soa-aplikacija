package rs.ac.fink.voznipark.service;

import rs.ac.fink.voznipark.dao.VoziloDao;
import rs.ac.fink.voznipark.db.ResourcesManager;
import rs.ac.fink.voznipark.dto.VoziloDto;
import rs.ac.fink.voznipark.exception.DataAccessException;
import rs.ac.fink.voznipark.exception.NotFoundException;

import java.sql.Connection;
import java.sql.SQLException;

// poslovna logika za vozila
// ovde se otvara konekcija i upravlja transakcijom: jedna poslovna operacija = jedna konekcija = jedna transakcija
// u delu b ce isto raditi @Transactional

public class VoziloService {

    private final VoziloDao voziloDao = new VoziloDao();

    public VoziloDto findById(int id) {
        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false); // pocetak transakcije
            con.setReadOnly(true);
            try {
                VoziloDto result = voziloDao.findById(con, id)
                        .map(VoziloDto::from)
                        .orElseThrow(() -> new NotFoundException("Vozilo", id));
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();// svaka greska ponistava transakciju
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }
}
