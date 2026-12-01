# Projekat 2 – Slojevita SOA aplikacija: Vozni park

**Student:** Teodora · **Broj indeksa:** 309/2026 · **c = 9**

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
postman/       Postman kolekcija + requests.http
logs/          logovi testa konkurentnosti (3 verzije Deo A, 2 verzije Deo B)
docs/          dokumentacija i odluke o specifikaciji
```

## Pokretanje

_Dopunjava se kako projekat napreduje._
