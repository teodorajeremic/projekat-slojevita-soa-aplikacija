package rs.ac.fink.voznipark.config;

// parametri poslovnih pravila za moj indeks 309/2026 (c = 9), isti kao u delu a
public final class PoslovnaPravila {

    // poslednja cifra broja indeksa
    public static final int C = 9;

    // prag za servis: 5.000 + c * 1.000 km od poslednjeg servisa = 14.000 km
    public static final int PRAG_SERVISA_KM = 5_000 + C * 1_000;

    // najduzi termin rezervacije: 3 + (c mod 4) dana = 4 dana
    public static final int NAJDUZI_TERMIN_DANA = 3 + (C % 4);

    // kapacitet voznog parka: 10 + c vozila = 19 vozila (otpisana se ne racunaju)
    public static final int KAPACITET_VOZNOG_PARKA = 10 + C;

    // c neparno: jedan korisnik najvise 2 aktivne rezervacije
    public static final int MAX_AKTIVNIH_REZERVACIJA = 2;

    private PoslovnaPravila() {
    }
}
