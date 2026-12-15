# Test konkurentnosti

Klijent: `load-client/LoadClient.java`. 50 istovremenih zahteva za rezervaciju vozila 1
(`BG-309-LT`) za isti termin 2027-06-01 09:00 - 2027-06-03 09:00, svaki od drugog korisnika
(`load309_01` - `load309_50`). Pre svakog testa baza je resetovana (`schema.sql`, `data.sql`).
Baza: MySQL 8.0.18, InnoDB, izolacija REPEATABLE READ (podrazumevana). Logovi su u folderu `logs/`.

## Deo A (JDBC)

| Verzija | Uspesnih (201) | Odbijenih (409) | Aktivnih rezervacija vozila 1 u bazi | Trajanje | Log |
|---|---|---|---|---|---|
| Bez zastite | 12 | 38 | **12** (dvostruka rezervacija) | 431 ms | `deo-a-bez-zastite.log` |
| Pesimisticka (`SELECT ... FOR UPDATE`) | 1 | 49 | 1 | 530 ms | `deo-a-pesimisticka.log` |
| Optimisticka (kolona `version`) | 1 | 49 | 1 | 354 ms | `deo-a-optimisticka.log` |

Trajanje je izmereno jednim pokretanjem i zavisi od racunara

## Deo B (Spring Data JPA)

Isti klijent, isti termin, ista baza. Zadatak za Deo B trazi samo dve verzije (odluka 51).

| Verzija | Uspesnih (201) | Odbijenih (409) | Aktivnih rezervacija vozila 1 u bazi | Id pobednicke rezervacije | Trajanje | Log |
|---|---|---|---|---|---|---|
| Pesimisticka (`@Lock(PESSIMISTIC_WRITE)`) | 1 | 49 | 1 | 7 | 1239 ms | `deo-b-pesimisticka.log` |
| Optimisticka (`@Version`, `@Lock(OPTIMISTIC_FORCE_INCREMENT)`) | 1 | 49 | 1 | 21 | 977 ms | `deo-b-optimisticka.log` |

Ishod je isti kao u Delu A: obe zastite pustaju tacno jednu rezervaciju.

## Objasnjenje razlika

**Bez zastite.** Operacija je "proveri preklapanje (SELECT), pa upisi (INSERT)". Obican SELECT u
InnoDB-u ne zakljucava nista i cita snimak baze. Kada vise transakcija istovremeno uradi SELECT, sve
vide da je termin slobodan, jer nijedna jos nije upisala svoj red, i sve urade INSERT. Zato je
proslo 12 rezervacija istog vozila. REPEATABLE READ to ne sprecava: on garantuje da transakcija
dosledno vidi svoj snimak, a ne da drugi ne mogu da upisu nove redove. Sprecila bi ga tek izolacija
SERIALIZABLE, u kojoj InnoDB svaki obican SELECT izvrsava kao `SELECT ... LOCK IN SHARE MODE`; tada
bi istovremene transakcije cesto zavrsavale u deadlock-u, pa bi i dalje trebalo obraditi gresku.

**Pesimisticka.** Prvi upit u transakciji je `SELECT ... FROM vozilo WHERE vozilo_id = 1 FOR UPDATE`.
Prva transakcija dobija katanac na redu vozila, a ostale cekaju na tom upitu dok ona ne uradi
`commit`. Svaka sledeca zatim pravi snimak tek posle dobijanja katanca, vidi vec upisanu rezervaciju
i vraca 409. Zahtevi za isto vozilo se izvrsavaju jedan po jedan (odluka 41).

**Optimisticka.** Nista se ne zakljucava unapred: sve transakcije procitaju vozilo sa istom
verzijom i prodju proveru preklapanja. Na kraju svaka pokusa
`UPDATE vozilo SET version = version + 1 WHERE vozilo_id = 1 AND version = <procitana>`. Prvi UPDATE
uspe; ostali cekaju na katanac reda koji je on zauzeo, a posle njegovog `commit`-a vide novu verziju,
menjaju 0 redova i vracaju 409, a `rollback` ponistava njihov INSERT (odluka 42).

## Deo B: sta je drugacije

**Pesimisticka** radi isto kao u Delu A. `@Lock(PESSIMISTIC_WRITE)` na metodi repozitorijuma
Hibernate prevodi u isti `SELECT ... FOR UPDATE` koji smo u Delu A pisali rucno (odluka 52).

**Optimisticka** se razlikuje po redosledu. U Delu A verzija vozila se povecava PRE upisa
rezervacije, pa transakcija koja izgubi nikad ne uradi INSERT. U Delu B Hibernate povecava verziju
tek na kraju transakcije (`OPTIMISTIC_FORCE_INCREMENT`), dakle POSLE upisa rezervacije. Zato vise
transakcija stigne do INSERT-a, a zatim ih `rollback` ponisti. To se vidi po id-ju pobednicke
rezervacije: posle `data.sql` sledeci slobodan id je 7. Kod pesimisticke je pobednik dobio bas 7,
jer niko drugi nije stigao do INSERT-a. Kod optimisticke je dobio 21, sto znaci da je pre njega
najmanje 14 transakcija uradilo INSERT koji je ponisten (ponisten INSERT ne vraca potroseni
AUTO_INCREMENT broj). Neke od tih transakcija MySQL ponisti kao deadlock (odluka 53), a ostale
pukne provera verzije; obe greske daju 409.

## Kada koja

- **Pesimisticka** je bolja kada se mnogo zahteva bori za isti resurs (kao u ovom testu): konflikt
  se resava cekanjem, bez uzaludnog posla.
- **Optimisticka** je bolja kada su konflikti retki: niko ne ceka na pocetku, a cena konflikta
  (409 i ponovni pokusaj) placa se samo kad se konflikt stvarno desi.

U ovom testu obe verzije daju isti, ispravan rezultat. Razlika u vremenu je mala jer svaka
transakcija traje nekoliko milisekundi.
Id 21 u optimistickoj verziji Dela B je konkretan primer "uzaludnog posla": rezervacije su upisane
pa ponistene. Kraci rad optimisticke verzije (977 ms naspram 1239 ms) ovde ne znaci da je ona bolja
za ovakvo opterecenje, jer je merenje jedno pokretanje i razlika je u okviru slucajnih odstupanja.

## Napomena: MyISAM

Prvi test pesimisticke verzije pustio je 10 rezervacija, jer su tabele bile napravljene kao MyISAM
(podrazumevano u WampServer-u), koji nema transakcije ni zakljucavanje redova. Posle dodavanja
`ENGINE=InnoDB` u `schema.sql` (odluka 43) sva tri testa su ponovljena; u tabeli su rezultati nad
InnoDB tabelama.
