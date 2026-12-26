# Ebook Shop

A Java servlet and JSP bookstore coursework project with a subject catalog, account registration, sign-in and saved fictional single-book orders. The prepared catalog preserves 48 original book titles and categories. Original book photographs and personal seller details stay outside this source-only copy; original generated preview covers represent the catalog. Prices are whole MMK; one malformed psychology price requires review.

## Run locally

Use JDK 17+, Maven, Apache Tomcat 9 and MySQL. Create a fresh database and import the public schema.

```sh
mysql -u YOUR_LOCAL_USER -p -e 'CREATE DATABASE ebook_shop'
mysql -u YOUR_LOCAL_USER -p ebook_shop < database/schema.sql
export EBOOK_DB_URL='jdbc:mysql://127.0.0.1:3306/ebook_shop'
export EBOOK_DB_USER='YOUR_LOCAL_USER'
printf 'Local database password: '; read -rs EBOOK_DB_PASSWORD; printf '\n'; export EBOOK_DB_PASSWORD
mvn clean package
cp target/ebook-shop.war "$CATALINA_HOME/webapps/"
"$CATALINA_HOME/bin/catalina.sh" run
```

Configure Tomcat for loopback-only local testing. Open http://127.0.0.1:8080/ebook-shop/. Register a fictional account, sign in, choose a catalog book and save a fictional order. The order history remains in the fresh local database.

## Layout

- src/main/java — servlet, catalog, password and database code
- src/main/resources — catalog metadata
- src/main/webapp — JSP view, stylesheet and original preview covers
- database/schema.sql — fresh fictional account and order tables
- tests/smoke.py — real HTTP journey against a freshly initialized database

Run the smoke test with Python 3: `python3 tests/smoke.py --base http://127.0.0.1:8080/ebook-shop`. It expects an empty demo database.

This is local coursework. It does not process payments or fulfill deliveries. Keep actual database credentials and customer records private.

## Verification

The Maven WAR built successfully. On a temporary Tomcat 9.0.125 instance and real disposable MySQL database, all three HTTP smoke journeys passed. The catalog, duplicate registration, invalid login, successful sign-in, delivery-detail validation, saved order history and signed-out order refusal were checked. A separate authenticated session and a full Tomcat restart both retrieved the same stored order. One database order and a non-plaintext password were verified.

The former catalog links and personal seller details have been replaced by stable catalog routes and generated preview artwork. The original coursework remains available separately.
