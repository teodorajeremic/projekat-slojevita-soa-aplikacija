# Projekat 2 – Slojevita SOA aplikacija: Vozni park

**Student:** Teodora Jeremic · **Broj indeksa:** 309/2026 · **c = 9**
**Repozitorijum:** `projekat-slojevita-soa-aplikacija` (GitHub)

Isti REST servis za vozni park napravljen je dva puta: u Delu A rucno (JDBC, Jersey, Jackson,
HikariCP), a u Delu B na Spring Boot-u 3.5 sa Spring Data JPA. Oba dela koriste istu semu baze
(`db/schema.sql`), isti REST ugovor i istu Postman kolekciju, a ista operacija sa ogranicenim
resursom (rezervacija vozila) testirana je istim klijentom za opterecenje.

Parametri za c = 9: prag za servis **14.000 km** od poslednjeg servisa, najduzi termin
**4 dana**, kapacitet **19 vozila**, jedan korisnik najvise **2 aktivne rezervacije**.

Dokument ima cetiri dela: odluke o specifikaciji, rezultate testa konkurentnosti, poredjenje
Dela A i Dela B i izjavu o AI alatima. Potpun spisak od 55 odluka, redom kojim su donete, nalazi
se u `docs/odluke-o-specifikaciji.md`.

---

## 1. Odluke o specifikaciji

### 1.1 Nedoslednosti i praznine u specifikaciji

| Sta specifikacija kaze (ili ne kaze) | Izabrano resenje | Zasto |
|---|---|---|
| Deo A trazi "jedinstveni JSON format" gresaka, Deo B `ProblemDetail` | I Deo A vraca oblik `ProblemDetail`: `type`, `title`, `status`, `detail` (+ `errors` po poljima) | Ista Postman kolekcija mora da prodje nad oba dela (1) |
| "Kapacitet 10 + c" bez objasnjenja na sta se odnosi | 19 vozila u voznom parku koja nisu otpisana; 20. vraca 409 | Ograniceni resurs za test je rezervacija istog vozila u istom terminu, ne broj vozila (6, 25) |
| Termin "od–do" | Interval `[pocetak, kraj)`; termin koji pocinje tacno kad se drugi zavrsava nije preklapanje | `do` je rezervisana rec u Javi; poluotvoren interval dozvoljava rezervacije "jedna za drugom" (5) |
| Ne kaze sta je "aktivna" rezervacija | Rezervacija u statusu `AKTIVNA` (nije otkazana ni zavrsena) | Potrebno za pravilo "najvise 2 aktivne" (7) |
| Ne pominje zavrsetak servisa | Dodata operacija `POST /api/vozila/{id}/zavrsetak-servisa` | Bez nje vozilo koje ode na servis nikad ne bi moglo ponovo da se rezervise (35) |
| Ne kaze sta biva sa buducim rezervacijama vozila koje ode na servis | Ostaju aktivne; nova rezervacija tog vozila nije moguca dok je na servisu | Najjednostavnije resenje koje ne brise podatke bez zahteva korisnika (36) |
| "Novac je BigDecimal" | U domenu voznog parka nema novca; kilometraza je `INT`, datumi `LocalDateTime` | Pravilo ne vazi za ovaj domen (4) |
| Ne kaze kako se otkazuje i vraca vozilo | `POST /api/rezervacije/{id}/otkazivanje` i `/{id}/vracanje`; rezervacija se nikad ne brise | To su akcije nad rezervacijom, a rezervacija je istorija koriscenja vozila (31) |

### 1.2 Poslovna pravila

- **Rezervacija:** redosled provera je isti u oba dela: podaci iz zahteva (400), vozilo (404 ili
  409 ako je na servisu ili otpisano), korisnik (404 ili 409 ako vec ima 2 aktivne) i na kraju
  preklapanje termina (409). `pocetak` mora biti pre `kraj`, ne sme biti u proslosti, a termin
  traje najvise 4 dana (29).
- **Otkazivanje:** samo `AKTIVNA` rezervacija koja jos nije pocela (32).
- **Vracanje vozila:** rezervacija mora biti `AKTIVNA`, nova kilometraza ne sme biti manja od
  trenutne. Ako je `kilometraza - km_poslednjeg_servisa >= 14.000`, vozilo dobija status
  `NA_SERVISU` i upisuje se red u tabelu `servis`, sve u istoj transakciji (33, 34).
- **Brisanje vozila je otpis** (`status = OTPISANO`), jer na vozilo pokazuju rezervacije i servisi.
  Ponovljeno brisanje vraca 204 (DELETE je idempotentan); vozilo sa aktivnom rezervacijom ne moze
  da se otpise (22).
- **Izmena vozila (PUT)** menja samo opisne podatke. Kilometraza i status se menjaju samo kroz
  poslovne operacije, da se ne bi zaobisao prag servisa (23).

### 1.3 Sema baze

- Statusi i kategorije su `VARCHAR` sa `CHECK` ogranicenjem, a ne MySQL `ENUM`; datumi su
  `DATETIME` (bez konverzije po vremenskoj zoni) (13, 14).
- Baza ne moze da zabrani preklapanje termina (MySQL nema ogranicenje kao `EXCLUDE` u
  PostgreSQL-u), pa je ta provera u servisnom sloju. Zato je bas ona operacija na kojoj se
  testira konkurentnost (15).
- Kolona `version` postoji samo na tabeli `vozilo`, jer je vozilo zajednicki resurs koji se
  zakljucava pri rezervaciji (17).
- Sve tabele su eksplicitno `ENGINE=InnoDB`. WampServer podrazumevano pravi MyISAM tabele, koje
  nemaju transakcije ni zakljucavanje redova; prvi test pesimisticke verzije je zbog toga pustio
  10 rezervacija istog vozila (43).
- Test podaci sadrze broj indeksa: registracije `BG-309-..`, korisnici `load309_01`–`load309_60`
  za klijent za opterecenje (18).

### 1.4 Deo A i Deo B

- **Deo A** koristi ugradjeni Grizzly server iz `main` metode, pa radi u bilo kom okruzenju bez
  instaliranja aplikacionog servera; servisi i DAO objekti se prave sa `new` (19, 20).
- **Deo B:** Spring Boot 3.5.6 umesto 3.4.1 sa vezbi, jer Hibernate iz 3.4.x ne radi na Javi 25
  (instalirani JDK) (44). `ddl-auto=validate`, pa su entiteti prilagodjeni semi (odeljak 3.4).
- **Izbor zastite od konkurentnosti** je podesavanje `rezervacija.zastita` (`app.properties`,
  odnosno `application.yml`), a ne posebni endpoint-i, jer REST ugovor mora ostati isti (40, 51).
- **Testovi Dela B** rade nad istom MySQL bazom, ali ne zavise od `data.sql`: svaki test pravi
  svoje podatke i na kraju ih ponistava ili brise (55).

---

## 2. Test konkurentnosti

**Postavka.** Klijent `load-client/LoadClient.java` (jedan Java fajl, bez biblioteka) preko
`ExecutorService` sa 50 niti salje **50 istovremenih rezervacija vozila 1** (`BG-309-LT`) za isti
termin 2027-06-01 09:00 – 2027-06-03 09:00, svaku od drugog korisnika (`load309_01` –
`load309_50`), pa pravilo o 2 aktivne rezervacije ne utice na test. Sve niti cekaju na zajednicki
`CountDownLatch`, pa krecu u istom trenutku. Posle testa klijent preko API-ja cita broj aktivnih
rezervacija vozila 1. Pre svakog testa baza je resetovana. Baza: MySQL 8.0.18, InnoDB, izolacija
REPEATABLE READ (podrazumevana). Logovi su u folderu `logs/`.

### 2.1 Rezultati

| Deo | Verzija | Uspesnih (201) | Odbijenih (409) | Aktivnih rezervacija vozila 1 u bazi | Trajanje | Log |
|---|---|---|---|---|---|---|
| A | Bez zastite | 12 | 38 | **12** (dvostruka rezervacija) | 431 ms | `deo-a-bez-zastite.log` |
| A | Pesimisticka (`SELECT ... FOR UPDATE`) | 1 | 49 | 1 | 530 ms | `deo-a-pesimisticka.log` |
| A | Optimisticka (kolona `version`) | 1 | 49 | 1 | 354 ms | `deo-a-optimisticka.log` |
| B | Pesimisticka (`@Lock(PESSIMISTIC_WRITE)`) | 1 | 49 | 1 | 1239 ms | `deo-b-pesimisticka.log` |
| B | Optimisticka (`@Version`) | 1 | 49 | 1 | 977 ms | `deo-b-optimisticka.log` |

Trajanje je izmereno jednim pokretanjem i zavisi od racunara, pa je samo gruba slika.

### 2.2 Objasnjenje razlika

**Bez zastite.** Operacija je "proveri preklapanje (SELECT), pa upisi (INSERT)". Obican SELECT u
InnoDB-u ne zakljucava nista i cita snimak baze. Kad vise transakcija istovremeno uradi SELECT,
sve vide da je termin slobodan, jer nijedna jos nije upisala svoj red, i sve urade INSERT. Zato je
proslo 12 rezervacija istog vozila.

**Izolacija transakcije.** REPEATABLE READ to ne sprecava: on garantuje da transakcija dosledno
vidi svoj snimak, a ne da drugi ne mogu da upisu nove redove. Sprecila bi ga izolacija
**SERIALIZABLE**, u kojoj InnoDB svaki obican SELECT izvrsava kao `SELECT ... LOCK IN SHARE MODE`.
Tada bi istovremene transakcije cesto zavrsavale u deadlock-u, pa bi i dalje trebalo obraditi
gresku. Zato je bolje zakljucati samo ono sto treba (red vozila) nego celu bazu podici na
najstroziju izolaciju.

**Pesimisticka.** Prvi upit u transakciji je `SELECT ... FROM vozilo WHERE vozilo_id = 1 FOR
UPDATE`. Prva transakcija dobija katanac na redu vozila, a ostale cekaju na tom upitu dok ona ne
uradi `commit`. Svaka sledeca zatim vidi vec upisanu rezervaciju i vraca 409. Bitno je da je
`FOR UPDATE` **prvi** upit: u REPEATABLE READ snimak nastaje pri prvom obicnom SELECT-u, pa bi
transakcija koja je pre katanca vec procitala nesto i dalje gledala stari snimak (41). U Delu B
Hibernate od `@Lock(PESSIMISTIC_WRITE)` pravi isti upit (52).

**Optimisticka.** Nista se ne zakljucava unapred: sve transakcije procitaju vozilo sa istom
verzijom i prodju proveru preklapanja. Zatim svaka pokusa
`UPDATE vozilo SET version = ... WHERE vozilo_id = 1 AND version = <procitana>`. Prvi UPDATE
uspe; ostali posle njegovog `commit`-a vide novu verziju, menjaju 0 redova i vracaju 409, a
`rollback` ponistava sve sto su uradili.

**Optimisticka, razlika A i B.** U Delu A verzija se povecava *pre* upisa rezervacije (42), pa
transakcija koja izgubi nikad ne uradi INSERT. U Delu B Hibernate povecava verziju tek *na kraju*
transakcije (`OPTIMISTIC_FORCE_INCREMENT`, 53), dakle posle upisa. Zato vise transakcija stigne do
INSERT-a, pa ih `rollback` ponisti. To se vidi po id-ju pobednicke rezervacije: posle `data.sql`
sledeci slobodan id je 7. U pesimistickoj verziji Dela B pobednik je dobio bas 7, a u
optimistickoj **21**, jer je pre njega najmanje 14 transakcija uradilo INSERT koji je ponisten
(ponisten INSERT ne vraca potroseni AUTO_INCREMENT broj). Deo tih transakcija MySQL ponisti kao
deadlock (upis rezervacije postavlja deljeni katanac na red vozila zbog stranog kljuca), a ostale
pukne provera verzije; obe greske daju 409.

### 2.3 Kada koja

- **Pesimisticka** je bolja kada se mnogo zahteva bori za isti resurs, kao u ovom testu: konflikt
  se resava cekanjem, bez uzaludnog posla (id 7).
- **Optimisticka** je bolja kada su konflikti retki: niko ne ceka, a cena konflikta (409 i ponovni
  pokusaj) placa se samo kad se konflikt stvarno desi. Pod ovakvim opterecenjem ona radi uzaludan
  posao (id 21).

Obe zastite daju isti, ispravan rezultat u oba dela. Razlike u vremenu su u okviru slucajnih
odstupanja jednog merenja.

---

## 3. Poredjenje Dela A i Dela B

### 3.1 SQL upiti: rucno pisani naspram Hibernate logova

Hibernate upiti su iz loga (`logging.level.org.hibernate.SQL: debug`, `format_sql: true`).
Hibernate kolonama daje alijase (`r1_0`, `v1_0`) i uvek navodi sve kolone entiteta.

**Lista rezervacija** (`GET /api/rezervacije`)

Deo A, `RezervacijaDao.findAll`:

```sql
SELECT r.rezervacija_id, r.vozilo_id, v.registracija, r.korisnik_id, r.pocetak, r.kraj,
       r.status, r.km_pri_vracanju, r.kreirana
FROM rezervacija r JOIN vozilo v ON v.vozilo_id = r.vozilo_id
ORDER BY r.rezervacija_id LIMIT ? OFFSET ?
```

Deo B, sa `@EntityGraph(attributePaths = "vozilo")` (`logs/deo-b-n-plus-1-posle.log`):

```sql
select r1_0.rezervacija_id, r1_0.km_pri_vracanju, r1_0.korisnik_id, r1_0.kraj, r1_0.kreirana,
       r1_0.pocetak, r1_0.status, r1_0.vozilo_id,
       v1_0.vozilo_id, v1_0.godina_proizvodnje, v1_0.kategorija, v1_0.kilometraza,
       v1_0.km_poslednjeg_servisa, v1_0.marka, v1_0.model, v1_0.registracija, v1_0.status,
       v1_0.version
from rezervacija r1_0 join vozilo v1_0 on v1_0.vozilo_id=r1_0.vozilo_id
order by r1_0.rezervacija_id limit ?, ?
```

Oba dela prave jedan upit sa JOIN-om. Razlika: Deo A cita iz tabele `vozilo` samo `registracija`,
a Hibernate ucitava ceo entitet `Vozilo` (10 kolona), jer pravi objekat, a ne samo DTO.

**N+1 problem.** Bez `@EntityGraph` (`logs/deo-b-n-plus-1-pre.log`) Hibernate za istu listu od 6
rezervacija pravi **7 upita**: jedan `select ... from rezervacija ... limit ?, ?` i jos sest
`select ... from vozilo v1_0 where v1_0.vozilo_id=?`, po jedan za vozilo svake rezervacije, jer je
veza `LAZY`, a `RezervacijaDto` trazi registraciju. Sa `@EntityGraph` je to **1 upit**. Hibernate
ne ponavlja upit za vozilo koje je vec ucitao, pa je N broj razlicitih vozila na stranici (50).

**Lista vozila sa filterom** (`GET /api/vozila?status=DOSTUPNO&kategorija=KOMBI&page=0&size=5`)

Deo A, `VoziloDao.findAll` (uslovi se dodaju samo za zadate filtere):

```sql
SELECT vozilo_id, registracija, marka, model, godina_proizvodnje, kategorija, status,
       kilometraza, km_poslednjeg_servisa, version
FROM vozilo WHERE status = ? AND kategorija = ?
ORDER BY vozilo_id LIMIT ? OFFSET ?

SELECT COUNT(*) FROM vozilo WHERE status = ? AND kategorija = ?
```

Deo B, `Specification` + `Pageable` (`logs/deo-b-sql-lista-vozila.log`):

```sql
select v1_0.vozilo_id, v1_0.godina_proizvodnje, v1_0.kategorija, v1_0.kilometraza,
       v1_0.km_poslednjeg_servisa, v1_0.marka, v1_0.model, v1_0.registracija, v1_0.status,
       v1_0.version
from vozilo v1_0
where v1_0.status=? and v1_0.kategorija=?
order by v1_0.vozilo_id limit ?, ?
```

Upiti su isti; razlikuju se samo alijasi i oblik `LIMIT`-a. `Specification` dodaje uslov samo za
zadati filter, kao metoda `where(...)` u Delu A. Hibernate ovde nije poslao `count` upit: rezultat
je stao na prvu stranicu, pa Spring zna ukupan broj i bez njega. Deo A `COUNT(*)` salje uvek.

**Pesimisticko citanje vozila pri rezervaciji**

Deo A, `VoziloDao.findByIdForUpdate`:

```sql
SELECT vozilo_id, registracija, ..., version FROM vozilo WHERE vozilo_id = ? FOR UPDATE
```

Deo B, `@Lock(PESSIMISTIC_WRITE)` (`logs/deo-b-sql-pesimisticka.log`), prvi upit rezervacije:

```sql
select v1_0.vozilo_id, ..., v1_0.version from vozilo v1_0 where v1_0.vozilo_id=? for update
```

Hibernate od anotacije pravi isti `FOR UPDATE` koji je u Delu A napisan rucno. Ceo redosled upita
rezervacije je u oba dela isti: vozilo, korisnik, broj aktivnih rezervacija korisnika, preklapanje
termina, INSERT. Jedna razlika: izvedeni upit `countByKorisnik_IdAndStatus` Hibernate je preveo u
`select count(...) from rezervacija r1_0 join korisnik k1_0 on ... where k1_0.korisnik_id=? and
r1_0.status=?`, sa JOIN-om koji nije potreban, jer je `korisnik_id` vec u tabeli `rezervacija`.
Rucni upit u Delu A je `SELECT COUNT(*) FROM rezervacija WHERE korisnik_id = ? AND status = 'AKTIVNA'`.
Rezultat je isti, ali ovo je primer da generisan SQL treba proveriti u logu.

**Optimisticka provera verzije**

Deo A, `VoziloDao.povecajVerziju` (pre upisa rezervacije):

```sql
UPDATE vozilo SET version = version + 1 WHERE vozilo_id = ? AND version = ?
```

Deo B, `@Lock(OPTIMISTIC_FORCE_INCREMENT)` (`logs/deo-b-sql-optimisticka.log`), poslednja dva
upita rezervacije:

```sql
insert into rezervacija (km_pri_vracanju, korisnik_id, kraj, kreirana, pocetak, status, vozilo_id)
values (?, ?, ?, ?, ?, ?, ?)

update vozilo set version=? where vozilo_id=? and version=?
```

Vozilo se cita obicnim SELECT-om, bez `FOR UPDATE`. Log potvrdjuje razliku iz odeljka 2.2: u Delu B
se verzija povecava tek posle INSERT-a rezervacije, a u Delu A pre njega. Hibernate novu vrednost
verzije izracuna sam i posalje je kao parametar (`version=?`), a Deo A pise `version = version + 1`.

### 3.2 Broj linija koda po sloju

Brojane su linije bez praznih redova i komentara, samo `src/main/java`.

| Sloj | Deo A | Deo B | Sta je u Delu B zamenilo rucni kod |
|---|---:|---:|---|
| Pristup bazi (DAO / repozitorijumi) | 382 | 89 | Izvedeni upiti, JPQL `@Query`, `Specification`; nema `map(ResultSet)` |
| Servisi | 442 | 352 | `@Transactional` umesto `setAutoCommit`/`commit`/`rollback` u svakoj metodi |
| REST (resursi / kontroleri) | 116 | 133 | Isto; u Delu B ukljuceni i `@Operation` opisi za Swagger |
| Model / entiteti | 76 | 201 | Entiteti nose mapiranje na semu (`@Column`, `@ManyToOne`, `@Version`) |
| DTO i validacija | 129 | 105 | Bean Validation anotacije umesto klase `Validacija` |
| Obrada gresaka | 111 | 73 | `@RestControllerAdvice` sa `ProblemDetail` umesto `ExceptionMapper` + `ErrorDto` |
| Infrastruktura (pokretanje, konfiguracija, pul konekcija, Jackson) | 138 | 35 | Spring Boot automatska konfiguracija |
| **Ukupno** | **1394** | **988** | |

Deo B je oko 30% kraci. Najveca usteda je u sloju pristupa bazi (382 naspram 89 linija): sav
rucni SQL, postavljanje parametara i citanje `ResultSet`-a radi Hibernate. Entiteti su, s druge
strane, duzi od modela Dela A, jer mapiranje na semu, koje je u Delu A bilo u DAO klasama, sada
stoji na samom entitetu. Servisi su slicne duzine, jer poslovna pravila i redosled provera ostaju
isti; nestao je samo kod za transakcije. Testovi Dela B imaju jos 481 liniju (`src/test/java`).

### 3.3 Isti posao, rucno i preko Spring-a

| Posao | Deo A (rucno) | Deo B (Spring) |
|---|---|---|
| Transakcija | `con.setAutoCommit(false)`, `commit`/`rollback` u `try`, konekcija u servisu | `@Transactional` (`readOnly = true` za citanje) |
| Povezivanje slojeva | `new VoziloDao()` u servisu | Konstruktor; Spring prosledjuje repozitorijume |
| Red tabele u objekat | `map(ResultSet)` u svakom DAO-u | `@Entity`, `@Column` |
| Filteri liste | metoda `where(...)` koja slaze uslove | `Specification` (`VoziloSpecs`, `RezervacijaSpecs`) |
| Stranicenje | `LIMIT ? OFFSET ?` + `SELECT COUNT(*)` | `Pageable`, `Page` |
| Validacija polja | klasa `Validacija` u `validate()` metodi DTO-a | `@NotNull`, `@Size`, `@Min`... + `@Valid` |
| Greske | `GlobalExceptionMapper` (JAX-RS `ExceptionMapper`) | `GlobalExceptionHandler` (`@RestControllerAdvice`) |
| Pesimisticko zakljucavanje | `SELECT ... FOR UPDATE` u `VoziloDao` | `@Lock(PESSIMISTIC_WRITE)` na metodi repozitorijuma |
| Optimisticko zakljucavanje | `UPDATE ... WHERE version = ?` u `VoziloDao` | `@Version` na entitetu + `@Lock(OPTIMISTIC_FORCE_INCREMENT)` |
| Rezervacija sa registracijom vozila | `JOIN vozilo` u upitu | `@EntityGraph` (bez njega N+1) |
| Dokumentacija API-ja | nema | springdoc, `/swagger-ui.html`, `@Tag`, `@Operation` |

### 3.4 Prilagodjavanje entiteta semi (`ddl-auto=validate`)

`validate` ne menja semu, nego pri pokretanju proverava da li se entiteti poklapaju sa njom, pa
aplikacija ne krece ako se ne poklapaju. Podesavanja `update`, `create` i `create-drop` nisu
dozvoljena, jer je sema zajednicka sa Delom A i pravi se SQL skriptom. Trebalo je prilagoditi (45):

- imena kolona sa donjom crtom preko `@Column(name = "godina_proizvodnje")` i id kolone
  (`vozilo_id`) preko `@Column` na polju `id`;
- enum kolone: Hibernate 6 na MySQL-u za `@Enumerated(EnumType.STRING)` ocekuje kolonu tipa `ENUM`,
  a sema ima `VARCHAR`; zato enum polja imaju i `@JdbcTypeCode(SqlTypes.VARCHAR)`;
- strani kljucevi su `@ManyToOne(fetch = LAZY)` na ceo objekat, a ne brojevi kao u Delu A.

### 3.5 Provera ispravnosti

| | Deo A | Deo B |
|---|---|---|
| Postman kolekcija (`postman/vozni-park.postman_collection.json`, 4 foldera, automatski testovi) | prolazi | prolazi |
| Klijent za opterecenje | 3 verzije | 2 verzije |
| JUnit testovi | nema (nisu trazeni) | 20 testova: `@DataJpaTest` (7), `@WebMvcTest` (5), integracioni (2), granice poslovnih pravila (6) |

Testovi na granicama pravila proveravaju svako pravilo tacno na granici i odmah iza nje (13.999 i
14.000 km od servisa, termin od 4 dana i minut duzi, treca aktivna rezervacija, 19. i 20. vozilo).
Granice su u testu upisane kao brojevi, pa promena parametra `c` odmah obara test.

---

## 4. Izjava o koriscenju AI alata

U izradi projekta koristila sam **Claude** (Anthropic) za:

- predloge koda za oba dela (slojevi, upiti, zastite od konkurentnosti, testovi), koje sam
  citala, pokretala i proveravala Postman kolekcijom, klijentom za opterecenje i testovima, i tek
  onda komitovala, u vise manjih commit-ova
- objasnjenja koda i pojmova koje nisam razumela (transakcije, izolacija, N+1, `@Version`)
- otkrivanje problema pri pokretanju (MyISAM tabele, verzija Spring Boot-a za Javu 25)
- nacrt dokumentacije koji sam popunjavala

Odluke o specifikaciji, rezultati testova i logovi su iz mojih pokretanja
