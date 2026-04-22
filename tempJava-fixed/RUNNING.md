# Running QuickCommerceApp

Platform-specific instructions for building and running the Spring Boot + Swing
application on **Windows** and **Arch Linux**. macOS instructions live in
[`README.md`](README.md).

The project targets **Java 17** and uses **Maven** to build. It needs a reachable
**MySQL 8+** on `localhost:3306` with database `quickcommerce` and user
`root` / password `neko` (configured in `src/main/resources/application.properties`).

---

## 1. Windows (PowerShell)

### 1.1 Install prerequisites

Using `winget` (comes with Windows 10/11):

```powershell
winget install --id EclipseAdoptium.Temurin.17.JDK -e
winget install --id Apache.Maven -e
winget install --id Oracle.MySQL -e
```

> If you prefer **Chocolatey**:
> ```powershell
> choco install temurin17 maven mysql -y
> ```

Verify the toolchain after installation (open a **new** PowerShell window so PATH
changes take effect):

```powershell
java -version          # should report 17.x
mvn -version           # should report Maven 3.6+ on Java 17
mysql --version        # should report MySQL 8.x
```

### 1.2 Start MySQL and create the database

```powershell
# Start the MySQL service (installer registers it as "MySQL80" or similar)
Get-Service MySQL* | Start-Service

# Connect as root (installer will have prompted you for a root password)
# and create the database + align the password with application.properties
mysql -u root -p
```

At the `mysql>` prompt run:

```sql
ALTER USER 'root'@'localhost' IDENTIFIED BY 'neko';
CREATE DATABASE IF NOT EXISTS quickcommerce CHARACTER SET utf8mb4;
FLUSH PRIVILEGES;
EXIT;
```

> If you set a different root password during install and don't want to change
> it, instead edit `src/main/resources/application.properties` and set
> `spring.datasource.password=<your-password>`.

### 1.3 Build and run

From the project root (folder containing `pom.xml`):

```powershell
# Build an executable jar
mvn -DskipTests clean package

# Run it (opens the Swing login window)
java -jar target\QuickCommerceApp-1.0.0.jar
```

Alternative: run through Maven without producing a jar:

```powershell
mvn spring-boot:run
```

### 1.4 Useful extras on Windows

```powershell
# Stop the running app (find the java PID, then kill it)
Get-Process -Name java | Where-Object { $_.Path -like "*QuickCommerceApp*" -or $_.MainWindowTitle -like "*Quick*" } |
    Stop-Process -Force

# Stop MySQL when you're done for the day
Get-Service MySQL* | Stop-Service

# Peek at the data
mysql -u root -pneko quickcommerce -e "SELECT order_id, status, assigned_partner_id FROM orders;"

# Wipe data so the app re-seeds on next launch
mysql -u root -pneko quickcommerce -e "DELETE FROM order_items; DELETE FROM orders; DELETE FROM payments; DELETE FROM users;"
```

---

## 2. Arch Linux

### 2.1 Install prerequisites

```bash
sudo pacman -Syu --needed jdk17-openjdk maven mariadb
```

> The project's JDBC URL uses the MySQL driver, but **MariaDB is wire-compatible
> with MySQL 8** and is the default in the Arch repos. If you specifically want
> Oracle MySQL, install it from the AUR instead (e.g. `yay -S mysql`).

Make sure Java 17 is the active JDK:

```bash
sudo archlinux-java status
sudo archlinux-java set java-17-openjdk    # only if 17 isn't already default

java -version       # should report 17.x
mvn -version        # should report Maven 3.6+ on Java 17
```

### 2.2 Initialize and start MariaDB

First-time setup only:

```bash
sudo mariadb-install-db --user=mysql --basedir=/usr --datadir=/var/lib/mysql
sudo systemctl enable --now mariadb
sudo mariadb-secure-installation     # optional hardening; set any root password you like
```

Every day after that:

```bash
sudo systemctl start mariadb
```

### 2.3 Create the database and align the password

```bash
sudo mariadb -u root
```

At the `MariaDB [(none)]>` prompt:

```sql
ALTER USER 'root'@'localhost' IDENTIFIED BY 'neko';
CREATE DATABASE IF NOT EXISTS quickcommerce CHARACTER SET utf8mb4;
FLUSH PRIVILEGES;
EXIT;
```

Verify:

```bash
mariadb -u root -pneko -e "SHOW DATABASES;"
```

### 2.4 Build and run

From the project root (folder containing `pom.xml`):

```bash
mvn -DskipTests clean package
java -jar target/QuickCommerceApp-1.0.0.jar
```

Alternative:

```bash
mvn spring-boot:run
```

### 2.5 Useful extras on Arch

```bash
# Stop the running app
pgrep -f QuickCommerceApp-1.0.0.jar | xargs -r kill

# Stop the database when you're done for the day
sudo systemctl stop mariadb

# Peek at the data
mariadb -u root -pneko quickcommerce -e "SELECT order_id, status, assigned_partner_id FROM orders;"

# Wipe data so the app re-seeds on next launch
mariadb -u root -pneko quickcommerce -e "DELETE FROM order_items; DELETE FROM orders; DELETE FROM payments; DELETE FROM users;"
```

---

## 3. Seeded login credentials

The first run seeds the database via `AppContext.seedData()`. Use any of these
accounts to log in to the Swing UI:

| Role              | Email                         | Password   |
|-------------------|-------------------------------|------------|
| Customer          | `priya@gmail.com`             | `priya123` |
| Vendor            | `ravi@freshmart.com`          | `vendor123`|
| Delivery Partner  | `arjun@delivery.com`          | `arjun123` |
| Delivery Partner  | `kiran@delivery.com`          | `kiran123` |
| Administrator     | `alice@quickcommerce.com`     | `admin123` |

---

## 4. Expected order-flow (after the recent fixes)

1. **Customer** places an order and pays → order status `PENDING`.
2. **Vendor** opens the Orders page and clicks **Confirm Selected Order**
   → status becomes `CONFIRMED` and the order is auto-dispatched to an
   available delivery partner.
3. **Delivery Partner** sees the order on their dashboard with status
   `CONFIRMED`, then uses the dropdown to set `OUT_FOR_DELIVERY`, and
   finally `DELIVERED`.

---

## 5. Troubleshooting

| Symptom | Fix |
|---|---|
| `Communications link failure` / `Connection refused` on startup | MySQL/MariaDB is not running. Start it (see sections 1.2 / 2.2). |
| `Access denied for user 'root'@'localhost'` | Root password doesn't match `application.properties`. Either run the `ALTER USER ... IDENTIFIED BY 'neko';` statement above, or change `spring.datasource.password` to your actual password. |
| `Unknown database 'quickcommerce'` | Run the `CREATE DATABASE` statement above. |
| UI doesn't appear but logs show `Started SpringApp ...` | The JVM may be running headless. Make sure you launch from a desktop session (not an SSH/headless terminal) and that `spring.main.headless=false` is still set in `application.properties`. |
| Maven can't download Spring artifacts | Check proxy/network settings, then re-run with `mvn -U clean package`. |
| Old data interferes with testing | See the "wipe data" command in sections 1.4 / 2.5; the app re-seeds on next launch. |
