package rs.ac.fink.voznipark.dto;

// telo zahteva POST /api/rezervacije/{id}/vracanje
// klijent salje samo kilometrazu pri vracanju vozila
public record VracanjeRequest(Integer kilometraza) {

    public void validate() {
        new Validacija()
                .broj("kilometraza", kilometraza, 0, 2_000_000)
                .proveri();
    }
}
