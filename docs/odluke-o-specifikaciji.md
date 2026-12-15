# Odluke o specifikaciji

Specifikacija je namerno nepotpuna i mestimicno nedosledna. Ovde su zabelezene uocene
nedoslednosti, izabrano resenje i obrazlozenje, redom kojim su donete tokom rada.
Najvaznije od njih su ukratko u `dokumentacija.md` (poglavlje 1).

## Opste (vazi za Deo A i Deo B)

1. **Format greske.** Deo A trazi "jedinstveni JSON format", Deo B `ProblemDetail`. Posto ista
   Postman kolekcija mora da prodje nad oba dela, i Deo A vraca isti oblik:
   `{ "type": "about:blank", "title": "...", "status": 409, "detail": "..." }`.
2. **Stranicenje.** `?page=&size=`, stranice se broje od 0 (kao Spring `Pageable`). Odgovor je
   sopstveni `PageDto { content, page, size, totalElements, totalPages }` u oba dela, jer se
   Spring-ov `Page` serijalizuje drugacije.
3. **Statusni kodovi.** Pored 400, 404 i 409 koristi se i 201 Created za kreiranje (rezervacija,
   vozilo) i 204 No Content za brisanje.
4. **Novac i datumi.** Novac nije deo domena voznog parka; kilometraza je `INT`, datumi i vreme
   su `java.time.LocalDateTime` / `LocalDate`.

## Vozni park (c = 9)

5. **Termin rezervacije** je interval `[pocetak, kraj)` tipa `LocalDateTime`. Dva termina se
   preklapaju ako `a.pocetak < b.kraj && b.pocetak < a.kraj` (termin koji pocinje tacno kad se
   drugi zavrsava nije preklapanje). Trajanje je najvise **4 dana**, `pocetak` mora biti pre
   `kraj` i ne sme biti u proslosti. Specifikacija kaze "od-do", ali `do` je rezervisana rec u
   Javi, pa se polja zovu `pocetak` i `kraj` u bazi, u kodu i u JSON-u.
6. **"Kapacitet 19 vozila"** se odnosi na velicinu voznog parka, a ne na rezervacije: dodavanje
   20. vozila (koje nije otpisano) vraca 409. Ograniceni resurs za test konkurentnosti je
   rezervacija istog vozila u istom terminu.
7. **Aktivna rezervacija** je rezervacija u statusu `AKTIVNA` (nije otkazana ni zavrsena).
   Jedan korisnik moze imati najvise **2** aktivne rezervacije; treca vraca 409.
8. **Otkazivanje** je moguce samo za `AKTIVNA` rezervaciju koja jos nije pocela.
9. **Vracanje vozila** zavrsava rezervaciju i upisuje novu kilometrazu, koja ne sme biti manja
   od trenutne. Ako je predjeno >= **14.000 km** od poslednjeg servisa, vozilo automatski dobija
   status `NA_SERVISU` i upisuje se zapis u tabelu servisa.
10. **Vozilo na servisu** ne moze da se rezervise (409). Zavrsetak servisa vraca status
    `DOSTUPNO` i pamti kilometrazu poslednjeg servisa.
11. **Optimisticko zakljucavanje kod preklapanja.** Nova rezervacija je INSERT, pa nema reda cija bi
    se verzija prirodno promenila. Zato svaka rezervacija podize `version` na redu vozila
    (`UPDATE vozilo SET version = version + 1 WHERE id = ? AND version = ?`); 0 izmenjenih redova
    znaci konflikt (409).
12. **Verzija bez zastite** radi obrazac "proveri preklapanje pa upisi" bez zakljucavanja; pod
    MySQL podrazumevanom izolacijom REPEATABLE READ to dozvoljava dvostruku rezervaciju.

## Sema baze

13. **Statusi i kategorije su `VARCHAR` sa `CHECK` ogranicenjem, a ne MySQL `ENUM`.** U Delu B se
    mapiraju sa `@Enumerated(EnumType.STRING)`, sto Hibernate ocekuje kao `varchar`; MySQL `ENUM`
    bi pravio probleme sa `ddl-auto=validate`, a dodavanje nove vrednosti trazi `ALTER TABLE`.
14. **Datumi su `DATETIME`**, sto odgovara `LocalDateTime` bez vremenske zone. `TIMESTAMP` bi
    MySQL konvertovao po zoni servera.
15. **Baza ne sprecava preklapanje termina.** MySQL nema ogranicenje "termini se ne smeju
    preklapati" (kao `EXCLUDE` u PostgreSQL-u), pa provera mora da bude u servisnom sloju. Upravo
    zato je ovo operacija na kojoj se testira konkurentnost.
16. **Kilometraza poslednjeg servisa** se cuva u tabeli `vozilo` (`km_poslednjeg_servisa`), da bi
    provera praga bila jedan red, bez trazenja po istoriji servisa. Tabela `servis` cuva istoriju.
17. **Kolona `version`** postoji samo na tabeli `vozilo`, jer je vozilo zajednicki resurs koji se
    zakljucava pri rezervaciji (odluka 11).
18. **Test podaci**: 3 obicna korisnika, 60 korisnika `load309_01`-`load309_60` za klijent za
    opterecenje (svaki zahtev salje drugi korisnik, pa pravilo o 2 aktivne rezervacije ne utice na
    test), 12 vozila od kojih je vozilo 1 (`BG-309-LT`) namenjeno testu konkurentnosti, a vozilo 2
    (`BG-309-AA`) je 13.900 km od servisa, pa vracanje sa +100 km pokrece automatski servis.

## Deo A - infrastruktura

19. **Server.** Deo A koristi ugradjeni Grizzly HTTP server (Jersey `GrizzlyHttpServerFactory`) i
    pokrece se iz `main` metode, pa radi u bilo kom okruzenju (NetBeans, IntelliJ, `mvn exec:java`)
    bez instaliranja GlassFish-a ili Tomcat-a. Port je 8080, isti kao u Delu B, pa Postman
    kolekcija i klijent za opterecenje rade bez izmena (delovi se pokrecu jedan po jedan).
20. **HK2.** Jersey interno zahteva `jersey-hk2`, ali ga aplikacija ne koristi kao DI kontejner:
    servisi i DAO objekti se prave sa `new`, sto je u skladu sa zabranom DI kontejnera.
21. **Radne niti servera** su podignute na 64, da bi 50+ istovremenih zahteva klijenta za
    opterecenje zaista stiglo do servisa u isto vreme; sa malim brojem niti zahtevi bi se
    izvrsavali skoro redom i verzija bez zastite ne bi pokazala gresku.

## Operacija 1: CRUD vozila

22. **Brisanje vozila je otpis** (`status = OTPISANO`), a ne `DELETE` reda: na vozilo pokazuju
    rezervacije i servisi, i ta istorija treba da ostane. Ponovljeno brisanje vraca 204 i nista
    ne menja (DELETE je idempotentan). Vozilo sa aktivnom rezervacijom ne moze da se otpise (409).
23. **Izmena (PUT) menja samo opisne podatke**: registraciju, marku, model, godinu i kategoriju.
    Kilometraza i status se menjaju iskljucivo kroz poslovne operacije (vracanje vozila, servis,
    otpis), da ne bi mogli da se zaobidju prag servisa i pravila rezervacije. Otpisano vozilo ne
    moze da se menja (409).
24. **Novo vozilo** dobija status `DOSTUPNO`, a `km_poslednjeg_servisa` jednaku pocetnoj
    kilometrazi (pretpostavka: vozilo je pregledano pri prijemu u vozni park).
25. **Kapacitet od 19 vozila** broji vozila koja nisu otpisana; dodavanje 20. vraca 409. Ova
    provera nije zasticena od istovremenih zahteva, jer nije operacija na kojoj se testira
    konkurentnost; dupla registracija bi u tom slucaju pala na UNIQUE ogranicenju u bazi.
26. **Filteri i stranicenje**: `status` i `kategorija` nisu obavezni; nepostojeca vrednost je 400.
    Primaju se kao tekst, jer bi JAX-RS za neispravan enum u query parametru vratio 404, sto nije
    tacno. `page` se broji od 0, `size` je podrazumevano 20 (kao Spring), najvise 100; lista je
    sortirana po id.
27. **Validacija polja**: registracija do 20 znakova, marka i model do 50, godina proizvodnje
    1990-2030, kilometraza 0-2.000.000. Sve greske se vracaju zajedno, po poljima. Iste granice
    dobijaju Bean Validation anotacije u Delu B.

## Operacija 2: rezervacija vozila

28. **Zahtev** je `POST /api/rezervacije` sa telom `{ voziloId, korisnikId, pocetak, kraj }`.
    Datumi se salju kao ISO tekst (`"2027-03-01T09:00:00"`). Odgovor je 201 sa zaglavljem
    `Location`; nova rezervacija je uvek `AKTIVNA`, a vreme kreiranja upisuje servis.
29. **Redosled provera**: prvo podaci iz zahteva (400: obavezna polja, `pocetak` pre `kraj`,
    `pocetak` nije u proslosti, najvise 4 dana), pa vozilo (404 ako ne postoji, 409 ako je na
    servisu ili otpisano), pa korisnik (404, 409 ako vec ima 2 aktivne), i na kraju preklapanje
    termina (409).
30. **Prva verzija rezervacije je bila bez zastite od konkurentnosti** (odluka 12): provera
    preklapanja i upis su dva odvojena SQL upita bez zakljucavanja. Pesimisticka i optimisticka
    verzija su dodate uz klijent za opterecenje (odluke 40-42), a verzija bez zastite je ostala
    kao jedna od tri koje se biraju podesavanjem.

## Operacije 3-5: otkazivanje, vracanje vozila i servis

31. **Otkazivanje i vracanje su akcije nad rezervacijom**, pa imaju svoje putanje:
    `POST /api/rezervacije/{id}/otkazivanje` (bez tela) i `POST /api/rezervacije/{id}/vracanje`
    (telo `{ "kilometraza": ... }`). Obe vracaju 200 sa izmenjenom rezervacijom. Rezervacija se ne
    brise, jer je to istorija koriscenja vozila.
32. **Otkazivanje**: samo `AKTIVNA` rezervacija ciji `pocetak` je u buducnosti; inace 409.
33. **Vracanje** nije vezano za termin: vozilo moze da se vrati i pre isteka termina. Rezervacija
    mora biti `AKTIVNA`, a nova kilometraza ne sme biti manja od trenutne (409). Rezervacija postaje
    `ZAVRSENA`, a vozilo dobija novu kilometrazu.
34. **Automatski servis** se proverava pri svakom vracanju: ako je `kilometraza -
    km_poslednjeg_servisa >= 14.000`, vozilo dobija status `NA_SERVISU` i upisuje se red u tabelu
    `servis` (sa `zavrsetak = NULL`). Sve je u istoj transakciji kao i vracanje.
35. **Zavrsetak servisa** (`POST /api/vozila/{id}/zavrsetak-servisa`, bez tela) vraca vozilo u
    `DOSTUPNO`, postavlja `km_poslednjeg_servisa` na trenutnu kilometrazu i upisuje `zavrsetak`
    servisa. Vozilo koje nije na servisu vraca 409. Specifikacija ovu operaciju ne pominje, ali bez
    nje vozilo koje ode na servis nikad ne bi moglo ponovo da se rezervise.
36. **Buduce rezervacije vozila koje ode na servis se ne diraju.** Specifikacija o tome nista ne kaze;
    najjednostavnije je da ostanu aktivne, a nova rezervacija tog vozila nije moguca dok je na servisu.

## Konkurentnost

37. **Lista rezervacija** `GET /api/rezervacije?voziloId=&status=&page=&size=` radi isto kao lista
    vozila (odluke 2 i 26). Potrebna je i klijentu za opterecenje, da posle testa procita stanje u
    bazi preko API-ja, pa isti klijent radi nad Delom A i Delom B bez pristupa bazi.
38. **Klijent za opterecenje** (`load-client/LoadClient.java`) je jedan Java fajl bez biblioteka
    (`java.net.http.HttpClient`). Preko `ExecutorService` sa 50 niti salje 50 rezervacija vozila 1
    (`BG-309-LT`) za isti termin, svaku od drugog korisnika (`load309_01`-`load309_50`). Svi zahtevi
    cekaju na zajednicki `CountDownLatch`, pa krecu u istom trenutku. Rezultat (broj 201, broj 409,
    broj aktivnih rezervacija u bazi) upisuje se u `logs/<naziv-testa>.log`.
39. **Pre svakog pokretanja klijenta baza se resetuje** (`schema.sql`, `data.sql`), da bi vozilo 1
    bilo slobodno u tom terminu i da bi rezultati razlicitih verzija bili uporedivi.
40. **Izbor verzije zastite** je podesavanje `rezervacija.zastita` u `app.properties`
    (`BEZ_ZASTITE`, `PESIMISTICKA`, `OPTIMISTICKA`), a ne tri razlicita endpoint-a, jer REST ugovor
    mora ostati isti (Postman kolekcija i klijent za opterecenje se ne menjaju). Server pri
    pokretanju ispisuje koja je verzija ukljucena i odbija nepoznatu vrednost.
41. **Pesimisticka verzija: `SELECT ... FOR UPDATE` mora biti prvi upit u transakciji.** MySQL
    (InnoDB) u izolaciji REPEATABLE READ pravi "snimak" baze pri PRVOM obicnom SELECT-u u
    transakciji i do kraja transakcije cita iz tog snimka. Kad bi prvi upit bio obican SELECT, pa tek
    onda FOR UPDATE, zahtev bi posle cekanja na katanac i dalje gledao stari snimak, ne bi video
    rezervaciju koju je upisao prethodni zahtev, i dvostruka rezervacija bi ostala moguca. Zato se
    vozilo cita sa `findByIdForUpdate` kao prvi upit: snimak nastaje tek posle dobijanja katanca.
42. **Optimisticka verzija** podize `version` na redu vozila tek posle svih provera
    (`UPDATE ... WHERE vozilo_id = ? AND version = <procitana>`, odluka 11). Ako je drugi zahtev
    vec promenio verziju, menja se 0 redova i vraca se 409, a `rollback` ponistava sve. Klijent ne
    ponavlja zahtev automatski: za ovaj test je 409 ispravan odgovor, jer je vozilo zaista zauzeto.
43. **Sve tabele su `ENGINE=InnoDB`, eksplicitno u `schema.sql`.** WampServer podrazumevano pravi
    MyISAM tabele, koje nemaju transakcije ni zakljucavanje redova: `FOR UPDATE` se tiho ignorise,
    a `rollback` nista ne ponistava. Prvi test pesimisticke verzije je zato pustio 10 rezervacija
    istog vozila. Posle dodavanja `ENGINE=InnoDB` sema ne zavisi od podesavanja MySQL servera.

## Deo B - Spring Boot + JPA

44. **Spring Boot 3.5.6**, a ne 3.4.1 kao na vezbama: Hibernate iz 3.4.x koristi Byte Buddy koji ne
    podrzava Javu 25 (instalirani JDK). Zadatak trazi Spring Boot 3.x, pa je izbor u okviru zahteva.
45. **Entiteti se prilagodjavaju semi, ne obrnuto** (`ddl-auto=validate`). Sta je trebalo prilagoditi:
    - imena kolona sa donjom crtom (`godina_proizvodnje`, `km_poslednjeg_servisa`...) preko
      `@Column(name = ...)`, a id kolone (`vozilo_id`...) preko `@Column` na polju `id`;
    - **enum kolone**: Hibernate 6 na MySQL-u za `@Enumerated(EnumType.STRING)` ocekuje kolonu tipa
      `ENUM`, a sema ima `VARCHAR` sa `CHECK` (odluka 13). Zato enum polja imaju i
      `@JdbcTypeCode(SqlTypes.VARCHAR)`; bez toga aplikacija ne moze da se pokrene;
    - strani kljucevi (`vozilo_id`, `korisnik_id`) su veze `@ManyToOne(fetch = LAZY)` na ceo
      objekat, a ne obicni brojevi kao u modelu Dela A.
46. **`@Version` na vozilu** znaci da Hibernate povecava verziju pri SVAKOJ izmeni vozila (PUT,
    vracanje, servis, otpis), a ne samo pri rezervaciji kao u Delu A. Na ponasanje API-ja to ne
    utice, osim sto istovremena izmena istog vozila daje 409 umesto da jedna izmena tiho pregazi drugu.
47. **Rezervacija u odgovoru vraca i `registracija` vozila** (u oba dela). Klijentu je korisno da vidi
    koje je vozilo, a ne samo njegov id. U Delu A to je jedan `JOIN vozilo` u `RezervacijaDao`. U Delu B
    vozilo u rezervaciji je `LAZY`, pa lista rezervacija bez posebnog resenja pravi 1 + N upita (N+1
    problem); to je pokazano u Hibernate logu i reseno sa `@EntityGraph` (odluka 50).
48. **Rezervacija u Delu B je prvo napisana bez zastite od istovremenih zahteva**, da bi se ostala
    pravila proverila Postman kolekcijom. Zadatak za Deo B trazi samo pesimisticku i optimisticku
    verziju, pa su one zatim dodate (odluke 51-53), a verzija bez zastite u Delu B ne postoji.
49. **Provere termina rezervacije su u servisu, a ne Bean Validation anotacije.** Anotacije proveravaju
    jedno polje (`@NotNull`), a ove provere porede dva polja i trenutno vreme. Poruke i statusni kod
    (400) su isti kao u Delu A.
50. **N+1 u listi rezervacija Dela B resava se sa `@EntityGraph(attributePaths = "vozilo")`** na
    metodi `findAll(Specification, Pageable)` u `RezervacijaRepository`. Bez toga lista od N
    rezervacija pravi 1 upit za stranicu i jos po jedan upit za svako vozilo (Hibernate ne ponavlja
    upit za vozilo koje je vec ucitao, pa je N broj razlicitih vozila na stranici). Sa njom je to
    jedan `SELECT ... JOIN vozilo`, isto kao rucni upit u Delu A. Izabran je `@EntityGraph`, a ne
    `JOIN FETCH` u `@Query`, jer lista vec koristi `Specification` i stranicenje, a `@EntityGraph`
    se samo doda na postojecu metodu. Veza je `@ManyToOne`, pa JOIN ne umnozava redove i
    stranicenje ostaje u bazi (`LIMIT`).
51. **Izbor zastite u Delu B** je podesavanje `rezervacija.zastita` u `application.yml`
    (`PESIMISTICKA` ili `OPTIMISTICKA`), isto kao `app.properties` u Delu A. Verzija bez zastite u
    Delu B ne postoji, jer je zadatak za Deo B ne trazi.
52. **Pesimisticka verzija u Delu B**: `@Lock(PESSIMISTIC_WRITE)` na metodi
    `VoziloRepository.findByIdPesimisticki`. Hibernate pravi `SELECT ... FOR UPDATE`. Kao u Delu A
    (odluka 41), to je prvi upit u transakciji rezervacije.
53. **Optimisticka verzija u Delu B**: `@Lock(OPTIMISTIC_FORCE_INCREMENT)` na metodi
    `VoziloRepository.findByIdOptimisticki`. Rezervacija ne menja nijedno polje vozila, pa Hibernate
    sam ne bi povecao `version`; `FORCE_INCREMENT` ga primorava da na kraju transakcije uradi
    `UPDATE vozilo SET version = ? WHERE vozilo_id = ? AND version = ?`. Ako red nije nadjen, Spring
    baca `ObjectOptimisticLockingFailureException`, a `GlobalExceptionHandler` vraca 409.
    Razlika u odnosu na Deo A: tamo se verzija povecava PRE upisa rezervacije, a ovde POSLE (na
    kraju transakcije). Upis rezervacije u InnoDB-u postavlja deljeni katanac na red vozila (zbog
    stranog kljuca), pa dve istovremene transakcije mogu da se zakljucaju medjusobno (deadlock).
    MySQL to sam prepozna i ponisti jednu od njih; Spring tu gresku prijavljuje kao
    `ConcurrencyFailureException`, koja takodje daje 409. Ishod je isti: prolazi tacno jedna rezervacija.
54. **OpenAPI dokumentacija** je na `/swagger-ui.html` (JSON opis na `/v3/api-docs`). Naslov i opis
    API-ja su u `config/OpenApiConfig`, kao na vezbama. Svaki kontroler ima `@Tag`, a svaka operacija
    `@Operation` sa kratkim opisom i statusnim kodovima gresaka u zagradi. Anotacije su samo opis i
    ne menjaju ponasanje API-ja.
55. **Testovi Dela B rade nad istom MySQL bazom** (`@AutoConfigureTestDatabase(replace = NONE)`),
    a ne nad ugradjenom test bazom (H2), jer je sema ista i ne treba odrzavati drugu. Zato **testovi
    ne zavise od `data.sql`**: svaki test pravi svoje vozilo i korisnike. `@DataJpaTest` i prvi
    integracioni test na kraju ponistavaju sve sto su upisali (rollback). Integracioni test
    konkurentnosti mora stvarno da upise rezervacije (commit), inace niti ne bi videle jedna drugu,
    pa svoje podatke na kraju brise sam. Za pokretanje testova MySQL mora da radi.
    - `@DataJpaTest` (`RezervacijaRepositoryTest`, `VoziloRepositoryTest`): upiti repozitorijuma
      (preklapanje termina, broj aktivnih rezervacija, izvedeni upiti, `Specification`), `@Version`
      i resenje N+1 (`Hibernate.isInitialized` za vozilo u listi naspram `findById`);
    - `@WebMvcTest` (`RezervacijaControllerTest`): samo web sloj, servis je mock (`@MockitoBean`);
      proverava 201 i `Location`, 400 sa greskama po poljima, 404 i 409 u `ProblemDetail` obliku;
    - integracioni test (`RezervacijaIntegrationTest`, `@SpringBootTest`): ceo tok rezervacije kroz
      HTTP do baze (rezervacija, zauzet termin, vracanje preko praga, vozilo na servisu) i 10
      istovremenih rezervacija istog vozila, od kojih prolazi tacno jedna;
    - testovi na granicama pravila (`PoslovnaPravilaTest`, `@SpringBootTest`): 13.999 km od servisa
      ostavlja vozilo dostupno, a tacno 14.000 ga salje na servis; termin od tacno 4 dana prolazi, a
      minut duzi daje 400; treca aktivna rezervacija daje 409; 19. vozilo prolazi, a 20. daje 409.
      Granice su u testu napisane kao brojevi, a ne kao konstante iz `PoslovnaPravila`: kad se
      promeni `C`, ovi testovi padaju i tako pokazuju da se pravilo promenilo.
