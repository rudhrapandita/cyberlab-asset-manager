# Cybersecurity Lab Asset Manager

A Java Swing desktop application that stores authorized lab assets, security findings and test activity logs in a local SQLite database.

## Requirements
- JDK 17 or newer
- Apache Maven 3.8 or newer
- Windows, Linux or macOS with a desktop environment

## Open and run in VS Code
1. Extract the project ZIP.
2. Open the folder containing `pom.xml` in VS Code.
3. Make sure the Extension Pack for Java and Maven for Java are installed.
4. Open the integrated terminal in the project root (the folder containing `pom.xml`).
5. Run:

   ```bash
   mvn clean compile
   mvn exec:java
   ```

The first run may take longer because Maven downloads SQLite JDBC and the Maven Exec plugin.

## Run in IntelliJ IDEA
1. Open the folder as a Maven project.
2. Wait for Maven dependency import to finish.
3. Run `src/main/java/com/cyberlab/Main.java`.

## Database
The application creates `cyberlab.db` in the current working directory on first launch. Keep this file to preserve your records. Do not delete it when updating the application.

The SQL table definitions are also available in `database/schema.sql`.

## Main features
- Dashboard counters for assets, findings and test logs.
- Asset CRUD with asset-type, operating-system and status dropdowns.
- Finding CRUD with asset selector, severity and status dropdowns.
- Test-log CRUD with asset selector and activity dropdown.
- Search, sorting, readable table headings, adjusted column widths and cell tooltips.
- JDBC `PreparedStatement` for parameterized insert, update, delete and search operations.
- SQLite foreign-key relationships between assets and their related records.

Use only systems and assets for which you have permission to maintain records or perform testing.


## Dark interface theme

This version uses FlatLaf Dark to keep Swing tabs, buttons, combo boxes, table headers, dialogs, and window decorations within the same dark color palette on Windows. Maven downloads FlatLaf automatically when the project is built.

## Included demonstration database

The project ZIP includes `cyberlab.db` in the project root with synthetic sample data: 4 lab assets, 4 demonstration findings, and 5 test logs. The IP addresses use a private lab range (`192.168.56.0/24`). The records are illustrative only; they do not assert that any real system is vulnerable.

When you run `mvn exec:java` from the project root, the application opens this database automatically. To start with an empty database, close the application and move or rename `cyberlab.db`; the application will create a new empty database on the next launch. Keep a backup before replacing or deleting the database.
