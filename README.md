#git init (Java Swing + SQLite + JDBC)

## Run
Requires JDK 17+ and Maven.

    mvn package
    java -jar target/library-management-system-1.0.jar

The SQLite file `library.db` is created in the folder you run the app from.
Default admin login: **admin / admin123** (password stored as a SHA-256 hash).

## Features
- Admin login / logout
- Books: add, update, delete, search (title, author, ISBN, category), "available only" filter
- Categories: add, rename, delete (blocked while books use it)
- Students: add, search, delete
- Issue books (14-day default loan, adjustable per issue); return books
- Available copies tracked live (Books tab summary + per-book Available column)
- Late fine: 2.00 per day after the due date (see `Dao.FINE_PER_DAY`, `Dao.LOAN_DAYS`)
- History tab: all issues/returns, filter by text and status, total fines

## Structure (src/main/java/library)
- `Database` schema + connection | `Dao` all JDBC queries/transactions
- `LoginFrame`, `MainFrame` + one panel per tab | `Ui` shared Swing helpers
