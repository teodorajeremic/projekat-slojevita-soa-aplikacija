# Projekat 2 – Slojevita SOA aplikacija: Vozni park

**Student:** Teodora Jeremic · **Broj indeksa:** 309/2026 · **c = 9**

Isti REST servis za vozni park (vozila, rezervacije, servisi, kilometraza) napravljen dva puta:

| Deo | Tehnologije | Folder |
|---|---|---|
| A – rucna implementacija | JDBC, MySQL, JAX-RS (Jersey), Jackson, HikariCP | `deo-a/` |
| B – Spring Boot | Spring Boot 3, Spring Data JPA (Hibernate), Validation, springdoc-openapi | `deo-b/` |

Oba dela koriste **istu semu baze** (`db/schema.sql`) i **isti REST ugovor**.

## Parametri poslovnih pravila (c = 9)

| Parametar | Formula | Vrednost |
|---|---|---|
| Prag za servis | 5.000 + c × 1.000 km od poslednjeg servisa | **14.000 km** |
| Najduzi termin rezervacije | 3 + (c mod 4) dana | **4 dana** |
| Kapacitet voznog parka | 10 + c vozila | **19 vozila** |
| Dodatno pravilo | c neparno | **jedan korisnik najvise 2 aktivne rezervacije** |

## Struktura repozitorijuma

```
db/            schema.sql, data.sql (test podaci sa brojem indeksa 309)
deo-a/         Maven projekat – Jersey + JDBC
deo-b/         Maven projekat – Spring Boot + JPA
load-client/   klijent za opterecenje (isti za oba dela)
postman/       Postman kolekcija (prolazi nad oba dela)
logs/          logovi testa konkurentnosti (3 verzije Deo A, 2 verzije Deo B) i N+1 upita
docs/          dokumentacija.md (glavni dokument), odluke o specifikaciji, konkurentnost
```

## Pokretanje

### Baza (MySQL 8, port 3308)

```sql
CREATE DATABASE vozni_park CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE vozni_park;
SOURCE db/schema.sql;
SOURCE db/data.sql;
```

### Deo A

Otvoriti folder `deo-a` kao Maven projekat i pokrenuti klasu `rs.ac.fink.voznipark.Main`, ili:

    cd deo-a
    mvn compile exec:java

Podesavanja su u `deo-a/src/main/resources/app.properties` (port baze, korisnik, lozinka).

Provera: http://localhost:8080/api/vozila/1

### Deo B

Otvoriti folder `deo-b` kao Maven projekat i pokrenuti klasu `rs.ac.fink.voznipark.VozniParkApplication`, ili:

    cd deo-b
    mvn spring-boot:run

Podesavanja su u `deo-b/src/main/resources/application.yml`. Hibernate ne pravi semu
(`ddl-auto: validate`), pa baza mora biti napravljena skriptama iz `db/` pre pokretanja.
Deo A i Deo B rade na istom portu (8080), pa se pokrece jedan po jedan.

Provera: http://localhost:8080/api/vozila/1

Dokumentacija API-ja (Swagger UI): http://localhost:8080/swagger-ui.html

### Testiranje API-ja

Postman: **Import** fajla `postman/vozni-park.postman_collection.json`, pa **Run collection**.
Ista kolekcija prolazi nad oba dela. Pre pokretanja baza se resetuje (`schema.sql`, `data.sql`).

### Testovi (Deo B)

U IntelliJ-u: desni klik na `deo-b/src/test/java` → **Run 'All Tests'**, ili `mvn test` u folderu `deo-b`.
Testovi koriste istu MySQL bazu, pa MySQL mora da radi; ne zavise od `data.sql` i na kraju ne
ostavljaju svoje podatke u bazi.

### Test konkurentnosti

Baza se resetuje, server (Deo A ili Deo B) se pokrene sa zeljenom zastitom
(`rezervacija.zastita` u `app.properties`, odnosno `application.yml`), pa iz foldera `load-client`:

    java LoadClient.java <naziv-testa>

Rezultat se upisuje u `logs/<naziv-testa>.log`.
