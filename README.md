# CampusDesk

Student records and course tracker. Java 17, Maven, editable HTML/CSS/JavaScript, MySQL via XAMPP. Uses the built-in Java HTTP server and JDBC; Spring Boot is not used.

## Requirements
- JDK 17 or newer
- IntelliJ IDEA (Community is fine) with Maven support
- XAMPP with MySQL running

## Start
1. Start **MySQL** in XAMPP.
2. Open `http://localhost/phpmyadmin`, choose **Import**, and import `database/setup.sql`. It creates the database and table safely on repeated imports without deleting existing records.
3. Open this project folder in IntelliJ and allow Maven to load dependencies (internet required for the first download).
4. Run `local.demo.Main` from `src/main/java/local/demo/Main.java`, or run `mvn exec:java` in IntelliJ's terminal.
5. Visit `http://localhost:8080`.

Default XAMPP connection is `localhost:3306`, user `root`, blank password. If yours differs, set `DB_URL`, `DB_USER`, `DB_PASSWORD` environment variables in the IntelliJ run configuration. Set `PORT` if 8080 is already used.

## Customize
Edit `src/main/resources/web/index.html` and `styles.css` directly; `app.js` contains the frontend behavior. Database fields are defined in `Main.java` and `database/setup.sql`. Keep SQL field names aligned when changing the form.

## Repeat runs
The app uses `CREATE TABLE IF NOT EXISTS` at startup and does not drop or reset data. Stop the old run before starting another instance on the same port. To run both projects at once, set different `PORT` values (e.g. 8080 and 8081); both databases are separate.
