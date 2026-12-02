package rs.ac.fink.voznipark.model;

// Red tabele vozilo
// Pravi ga DAO iz ResultSet-a
public class Vozilo {

    private int id;
    private String registracija;
    private String marka;
    private String model;
    private int godinaProizvodnje;
    private Kategorija kategorija;
    private StatusVozila status;
    private int kilometraza;
    private int kmPoslednjegServisa;
    private int version;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getRegistracija() { return registracija; }
    public void setRegistracija(String registracija) { this.registracija = registracija; }

    public String getMarka() { return marka; }
    public void setMarka(String marka) { this.marka = marka; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getGodinaProizvodnje() { return godinaProizvodnje; }
    public void setGodinaProizvodnje(int godinaProizvodnje) { this.godinaProizvodnje = godinaProizvodnje; }

    public Kategorija getKategorija() { return kategorija; }
    public void setKategorija(Kategorija kategorija) { this.kategorija = kategorija; }

    public StatusVozila getStatus() { return status; }
    public void setStatus(StatusVozila status) { this.status = status; }

    public int getKilometraza() { return kilometraza; }
    public void setKilometraza(int kilometraza) { this.kilometraza = kilometraza; }

    public int getKmPoslednjegServisa() { return kmPoslednjegServisa; }
    public void setKmPoslednjegServisa(int kmPoslednjegServisa) { this.kmPoslednjegServisa = kmPoslednjegServisa; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
}
