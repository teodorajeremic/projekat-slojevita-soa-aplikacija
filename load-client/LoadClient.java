import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

// Klijent za opterecenje (test konkurentnosti)
//
// Salje 50 ISTOVREMENIH zahteva za rezervaciju ISTOG vozila u ISTOM terminu
// Svaki zahtev salje drugi korisnik (load309_01 ... load309_50), pa pravilo
// "najvise 2 aktivne rezervacije" ne utice na test
// Ispravan servis sme da pusti samo JEDNU rezervaciju, ostale moraju dobiti 409
//
// Ne koristi nijednu biblioteku, samo Javu, pa radi i nad Delom A i nad Delom B.
// Pokretanje iz foldera load-client (server mora da radi, baza mora biti resetovana):
//     java LoadClient.java deo-a-bez-zastite
// Argument je samo naziv testa
// rezultat se upisuje u ../logs/<naziv>.log
public class LoadClient {

    static final String BASE_URL = "http://localhost:8080";
    static final int BROJ_ZAHTEVA = 50;
    static final int VOZILO_ID = 1;                  // vozilo za test opterecenja
    static final String VOZILO_REGISTRACIJA = "BG-309-LT";
    static final int PRVI_KORISNIK_ID = 4;           // load309_01 ima id 4, load309_50 ima id 53
    static final String POCETAK = "2027-06-01T09:00:00";
    static final String KRAJ = "2027-06-03T09:00:00";

    static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    static final StringBuilder LOG = new StringBuilder();

    public static void main(String[] args) throws Exception {
        String naziv = args.length > 0 ? args[0] : "test";

        // 0. provera pre testa: vozilo ne sme vec imati aktivnu rezervaciju (baza mora biti resetovana)
        String pre = get("/api/rezervacije?voziloId=" + VOZILO_ID + "&status=AKTIVNA&size=100");
        int vecPostoji = procitajBroj(pre, "\"totalElements\":");
        if (vecPostoji != 0) {
            System.out.println("Vozilo " + VOZILO_ID + " vec ima " + vecPostoji + " aktivnih rezervacija.");
            System.out.println("Resetuj bazu (schema.sql, pa data.sql) i pokreni test ponovo. Log nije upisan.");
            return;
        }

        log("Test konkurentnosti: " + naziv + " (indeks 309/2026)");
        log("Vreme: " + LocalDateTime.now().withNano(0));
        log(BROJ_ZAHTEVA + " istovremenih rezervacija vozila " + VOZILO_ID + " (" + VOZILO_REGISTRACIJA
                + ") za termin " + POCETAK + " - " + KRAJ);
        log("Korisnici: " + korisnickoIme(PRVI_KORISNIK_ID) + " ... "
                + korisnickoIme(PRVI_KORISNIK_ID + BROJ_ZAHTEVA - 1));
        log("");

        // 1. pripremimo 50 zadataka; svi cekaju na isti "start" signal
        ExecutorService pool = Executors.newFixedThreadPool(BROJ_ZAHTEVA);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> rezultati = new ArrayList<>();

        for (int i = 0; i < BROJ_ZAHTEVA; i++) {
            int korisnikId = PRVI_KORISNIK_ID + i;
            rezultati.add(pool.submit(() -> {
                start.await();                       // cekaj dok svi ne budu spremni
                return posaljiRezervaciju(korisnikId);
            }));
        }

        // 2. pustamo sve zahteve u istom trenutku
        long t0 = System.currentTimeMillis();
        start.countDown();

        // 3. skupljamo odgovore
        int uspesno = 0;
        int odbijeno = 0;
        int ostalo = 0;
        for (Future<String> f : rezultati) {
            String odgovor = f.get();                // na primer "201 korisnik 7 (load309_04)"
            log(odgovor);
            if (odgovor.startsWith("201")) {
                uspesno++;
            } else if (odgovor.startsWith("409")) {
                odbijeno++;
            } else {
                ostalo++;
            }
        }
        long trajanje = System.currentTimeMillis() - t0;
        pool.shutdown();

        // 4. stanje u bazi posle testa: aktivne rezervacije vozila 1, preko API-ja
        String stanje = get("/api/rezervacije?voziloId=" + VOZILO_ID + "&status=AKTIVNA&size=100");
        int uBazi = procitajBroj(stanje, "\"totalElements\":");

        log("");
        log("REZULTAT");
        log("Uspesnih (201):            " + uspesno);
        log("Odbijenih (409):           " + odbijeno);
        log("Ostalih odgovora:          " + ostalo);
        log("Aktivnih rezervacija u bazi za vozilo " + VOZILO_REGISTRACIJA + ": " + uBazi);
        log("Trajanje:                  " + trajanje + " ms");
        log(uBazi == 1 ? "ISPRAVNO: vozilo je rezervisano tacno jednom"
                       : "GRESKA: dvostruka rezervacija, vozilo je rezervisano " + uBazi + " puta");
        log("");
        log("Odgovor servera (GET aktivne rezervacije vozila " + VOZILO_ID + "):");
        log(stanje);

        // 5. upis u log fajl
        Path fajl = Path.of("..", "logs", naziv + ".log");
        Files.createDirectories(fajl.getParent());
        Files.writeString(fajl, LOG.toString());
        System.out.println();
        System.out.println("Log je upisan u " + fajl.toAbsolutePath().normalize());
    }

    // salje jednu rezervaciju i vraca "status korisnik X (load309_YY)"
    static String posaljiRezervaciju(int korisnikId) {
        String json = "{\"voziloId\":" + VOZILO_ID + ",\"korisnikId\":" + korisnikId
                + ",\"pocetak\":\"" + POCETAK + "\",\"kraj\":\"" + KRAJ + "\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(BASE_URL + "/api/rezervacije"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        try {
            HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            return res.statusCode() + " korisnik " + korisnikId + " (" + korisnickoIme(korisnikId) + ")";
        } catch (IOException | InterruptedException e) {
            return "GRESKA korisnik " + korisnikId + " (" + korisnickoIme(korisnikId) + "): " + e.getMessage();
        }
    }

    // korisnik sa id 4 je load309_01, sa id 5 je load309_02 ... (vidi db/data.sql)
    static String korisnickoIme(int korisnikId) {
        int redniBroj = korisnikId - PRVI_KORISNIK_ID + 1;
        return String.format("load309_%02d", redniBroj);
    }

    static String get(String putanja) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(BASE_URL + putanja)).GET().build();
        return HTTP.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    // iz JSON teksta cita broj posle zadatog kljuca, npr. "totalElements":3 -> 3
    // (namerno bez JSON biblioteke, da klijent ostane jedan fajl bez zavisnosti)
    static int procitajBroj(String json, String kljuc) {
        int i = json.indexOf(kljuc);
        if (i < 0) {
            return -1;
        }
        int pocetak = i + kljuc.length();
        while (pocetak < json.length() && json.charAt(pocetak) == ' ') {
            pocetak++;                               // preskoci razmak posle dvotacke, ako ga ima
        }
        int kraj = pocetak;
        while (kraj < json.length() && Character.isDigit(json.charAt(kraj))) {
            kraj++;
        }
        return Integer.parseInt(json.substring(pocetak, kraj));
    }

    static void log(String red) {
        System.out.println(red);
        LOG.append(red).append(System.lineSeparator());
    }
}
