# Clinic waiting

Patients check today's waiting time for a doctor before they come to the clinic. Clinic staff log in and update the times.

- **Patients** choose a type of doctor from a list and see the waiting time. They don't need an account.
- **Staff** log in with one shared worker account. They change the time for each type of doctor and can add new types.
- The app shows times for **today only**. A time saved yesterday is never shown.

## Use the app online

These links work on any computer or phone:

| What | Link |
|---|---|
| Patient page | https://clinic-waiting.onrender.com |
| Waiting time for a dentist | https://clinic-waiting.onrender.com/doctor/dentist |
| Worker login | https://clinic-waiting.onrender.com/staff/login |
| All waiting times as API data | https://clinic-waiting.onrender.com/api/wait-times |

- Patients open the address and choose a doctor. They don't need an account.
- Staff click **Log in as worker**. The login for the demo is below.
- Outside opening hours (Monday to Friday, 08:00-18:00, Warsaw time), the page shows "The clinic is closed now".
- The app sleeps after 15 minutes without visitors. Then the first page can take a few minutes to open.

**Worker login for the demo**

| Field | Value |
|---|---|
| Username | `worker` |
| Password | `Taechka97!` |

This login is public, so it is only for the demo. A real clinic must use a different password.

## Photos

The times in the photos are examples.

| There is a waiting time | No wait |
|---|---|
| <img src="docs/images/patient-time.png" alt="Patient page: about 2 hours for a dentist" width="300"> | <img src="docs/images/patient-no-wait.png" alt="Patient page: no wait now for a cardiologist" width="300"> |

| No time yet today | Clinic closed |
|---|---|
| <img src="docs/images/patient-no-data.png" alt="Patient page: no waiting time yet today for a dentist" width="300"> | <img src="docs/images/patient-closed.png" alt="Patient page: the clinic is closed now, with the opening hours" width="300"> |

**Worker login**

<img src="docs/images/staff-login.png" alt="Login page with username and password" width="300">

**Staff dashboard**

<img src="docs/images/staff-dashboard.png" alt="Staff dashboard with a button to add a doctor type, and hours, minutes and a Save button for each type" width="800">

**Add a new doctor type**

<img src="docs/images/staff-add-type.png" alt="Form on the staff dashboard with the name of the new doctor type and the buttons Add and Cancel" width="800">

## Types of doctors

The app starts with two types: **Dentist** and **Cardiologist**. A worker can add more:

1. Log in as a worker.
2. On the staff dashboard, click **+ Add a new doctor type**.
3. Enter the name, for example "Neurologist", and click **Add**.

The new type appears on the dashboard, and patients see it in the list when they open or refresh the page. It shows "No waiting time yet today" until a worker saves a time.

- The name needs at least one letter and can have up to 60 characters.
- The same type can't be added twice. Capital letters, extra spaces and punctuation don't make a difference.
- The app makes the address from the name: "Eye doctor" becomes `/doctor/eye-doctor`.
- This version can't rename or delete a type.

## Technologies

| Part | Technology | Folder |
|---|---|---|
| Pages | Angular 22 | `frontend` |
| API | Java 21, Spring Boot 4 | `backend` |
| Database | PostgreSQL 17, Liquibase | `backend/compose.yaml`, `backend/src/main/resources/db/changelog` |

## Start the app on your computer (for developers)

You need Java 21, Maven, Docker Desktop, and Node.js 22.22.3+, 24.15+ or 26.

1. Start Docker Desktop.
2. Start the backend. The database starts automatically.

   ```
   cd backend
   mvn spring-boot:run
   ```

   In IntelliJ, you can use the run configuration **Clinic Waiting backend**.

3. Start the pages in a second terminal.

   ```
   cd frontend
   npm install
   npm start
   ```

4. Open http://localhost:4200.

The worker login for development is at the top of `backend/src/main/resources/application-dev.yml`. Never use this password on a real server.

### Test when the clinic is closed

The clinic is open Monday to Friday, 08:00-18:00 (Warsaw time). To see waiting times at any hour, start the backend like this:

```
mvn spring-boot:run "-Dspring-boot.run.arguments=--clinic.opens=00:00 --clinic.closes=23:59 --clinic.last-day=SUNDAY"
```

## API

| Request | What it does | Who can use it |
|---|---|---|
| `GET /api/wait-times` | Gets today's times for all types | Everyone |
| `GET /api/wait-times/{type}` | Gets today's time for one type, for example `dentist` | Everyone |
| `PUT /api/wait-times/{type}` | Changes the time, for example `{"waitMinutes": 120}` | Staff |
| `POST /api/doctor-types` | Adds a new type of doctor, for example `{"name": "Neurologist"}` | Staff |
| `POST /api/login` | Logs in a worker | Staff |
| `POST /api/logout` | Logs out a worker | Staff |
| `GET /api/session` | Checks if a worker is logged in | Staff |

Each waiting time has a status:

- `AVAILABLE`: there is a time for today
- `NO_DATA`: staff have not saved a time today
- `CLOSED`: the clinic is closed now

**Swagger:** when the backend runs in development, open http://localhost:8080/swagger-ui.html to read about the API and try it. This address works only on your own computer.
To change a time or add a doctor type there, run `POST /api/login` first with **Try it out**. After a logout, refresh the page before you log in again.

Swagger is off outside development.

### Example requests

The commands work in Git Bash, macOS and Linux. First, choose the app that you want to use:

```bash
# The online app
URL=https://clinic-waiting.onrender.com

# Or the app on your computer: start the backend first, and remove the # below
# URL=http://localhost:8080
```

**As a patient**

```bash
# All types of doctors
curl "$URL/api/wait-times"

# One type of doctor
curl "$URL/api/wait-times/dentist"

# Unknown type: returns 404
curl -i "$URL/api/wait-times/abc"
```

Example answer for one type:

```json
{
  "type": "dentist",
  "name": "Dentist",
  "status": "AVAILABLE",
  "waitMinutes": 120,
  "updatedAt": "2026-12-28T09:15:00Z",
  "openingHours": "Monday to Friday, 08:00-18:00"
}
```

`updatedAt` is in UTC. The pages show it in local time.

**As a worker**

Every `POST` and `PUT` needs the CSRF token from the `XSRF-TOKEN` cookie. Angular and Swagger send it automatically, but with `curl` you must send it yourself. Run these commands in the same terminal. In the online app, they change the real waiting time for a dentist:

```bash
# Online: the password from "Worker login for the demo"
# On your computer: the password at the top of backend/src/main/resources/application-dev.yml
read -rsp "Worker password: " PASSWORD
```

```bash
# Reads the newest token from the saved cookies
token() { curl -s -o /dev/null -b cookies.txt -c cookies.txt "$URL/api/wait-times"; awk '$6 == "XSRF-TOKEN" { print $7 }' cookies.txt; }

# Log in: returns 204
curl -i -b cookies.txt -c cookies.txt -H "X-XSRF-TOKEN: $(token)" \
  --data-urlencode "username=worker" --data-urlencode "password=$PASSWORD" \
  "$URL/api/login"

# Set the dentist to 2 hours: returns 200
curl -i -X PUT -b cookies.txt -H "X-XSRF-TOKEN: $(token)" \
  -H "Content-Type: application/json" -d '{"waitMinutes": 120}' \
  "$URL/api/wait-times/dentist"

# Wrong value: returns 400, and the old time stays
curl -i -X PUT -b cookies.txt -H "X-XSRF-TOKEN: $(token)" \
  -H "Content-Type: application/json" -d '{"waitMinutes": -5}' \
  "$URL/api/wait-times/dentist"

# Same type again: returns 409, and nothing changes
curl -i -X POST -b cookies.txt -H "X-XSRF-TOKEN: $(token)" \
  -H "Content-Type: application/json" -d '{"name": "Dentist"}' \
  "$URL/api/doctor-types"

# Add a new type: returns 201. Remove the # below to run it. You can't delete a type later.
# curl -i -X POST -b cookies.txt -H "X-XSRF-TOKEN: $(token)" \
#   -H "Content-Type: application/json" -d '{"name": "Neurologist"}' \
#   "$URL/api/doctor-types"

# Log out: returns 204
curl -i -X POST -b cookies.txt -c cookies.txt -H "X-XSRF-TOKEN: $(token)" \
  "$URL/api/logout"

# Change without login: returns 401
curl -i -X PUT -b cookies.txt -H "X-XSRF-TOKEN: $(token)" \
  -H "Content-Type: application/json" -d '{"waitMinutes": 10}' \
  "$URL/api/wait-times/dentist"

rm cookies.txt
```

## Tests

The backend tests need Docker, because they use a real PostgreSQL database.

```
cd backend
mvn test
```

```
cd frontend
npm test
```

## Settings

| Setting | Where | Default |
|---|---|---|
| Opening days, hours and time zone | `clinic` in `application.yml` | Monday to Friday, 08:00-18:00, Warsaw |
| Worker username | `STAFF_USERNAME` | `worker` |
| Worker password, as a BCrypt hash | `STAFF_PASSWORD_HASH` | None: the app doesn't start without it outside development |
| Types of doctors | Staff dashboard. The first two are in `001-create-doctor-type.xml` | Dentist and Cardiologist |

## Put the app online

The app runs on Render at https://clinic-waiting.onrender.com, with a PostgreSQL database on Aiven. See the [step-by-step instructions](DEPLOY.md).

## Database

| Table | What it stores | Columns |
|---|---|---|
| `doctor_type` | The types of doctors | `id`, `slug`, `name` |
| `wait_time` | The saved waiting times | `id`, `doctor_type_id`, `wait_minutes`, `updated_at` |

- Both tables use a UUID as the ID.
- `slug` is the name in the address, for example `dentist`. It is unique.
- The relationship is one-to-many: one doctor type can have many waiting times. This prepares the app for more clinics. For now, there is one clinic, so the app keeps one time for each type and changes it.
- In Java, only the `DoctorType` entity knows about the relationship.

Liquibase creates the tables when the app starts. The files are in `backend/src/main/resources/db/changelog/changes`:

| File | What it does |
|---|---|
| `001-create-doctor-type.xml` | Creates `doctor_type` and adds Dentist and Cardiologist |
| `002-create-wait-time.xml` | Creates `wait_time` and links it to `doctor_type` |

### Change the database

Never edit a Liquibase file that has already run. Add a new file, for example `003-add-column.xml`, and include it at the end of `db.changelog-master.xml`.

If your database has the tables from an older version, the app doesn't start. See [how to start the database again from zero](DEPLOY.md#start-the-database-again-from-zero).
