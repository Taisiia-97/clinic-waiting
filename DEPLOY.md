# Put the app online: Aiven and Render

The app is online at **https://clinic-waiting.onrender.com**. Use these steps to create it again or to change its settings.

- **Aiven** keeps the PostgreSQL database.
- **Render** runs one service with the Java backend and the Angular pages.
- **GitHub** keeps the code. Render builds the app from the `master` branch.

Both services have a free plan. If a page asks for a credit card or shows a price, stop and check that you chose **Free**.

## Before you start

Render reads the files `Dockerfile` and `render.yaml` from `master`, so the pull request with these files must be merged first.

## Step 1. Create the database on Aiven

1. Log in to the [Aiven Console](https://console.aiven.io) and open your project.
2. Click **Services**, and then **Create service**.
3. Choose **PostgreSQL**, and then the **Free** tier.
4. Enter a name, for example `clinic-waiting-db`, and click **Create service**.
5. Wait until the status is **Running**. This takes a few minutes.
6. Open the **Overview** page of the service and find the connection details. You need the host, port, database name, user and password.

Don't create any tables. The app creates them when it starts.

## Step 2. Choose the worker password

The app stores only a hash of the password. A hash is a coded text, and nobody can easily read the password from it.

1. Choose a new, long password (at least 16 characters). Don't use the development password. The login page will be public, and the app doesn't limit wrong attempts.
2. Start Docker Desktop and run this command in PowerShell:

   ```powershell
   docker run --rm -it httpd:2.4-alpine htpasswd -nBC 10 worker
   ```

3. Enter the password twice. You don't see it when you type.
4. The answer looks like `worker:$2y$10$...`. Copy only the part **after** `worker:`. It starts with `$2y$10$`.

Keep the password in a password manager.

## Step 3. Create the app on Render

1. Log in to the [Render Dashboard](https://dashboard.render.com).
2. Click **New**, and then **Blueprint**.
3. Connect your GitHub account if Render asks, and choose the `clinic-waiting` repository.
4. Render finds `render.yaml` and asks for four values:

   | Name | Value |
   |---|---|
   | `SPRING_DATASOURCE_URL` | `jdbc:postgresql://HOST:PORT/DATABASE?sslmode=require` |
   | `SPRING_DATASOURCE_USERNAME` | The user from Aiven, usually `avnadmin` |
   | `SPRING_DATASOURCE_PASSWORD` | The password from Aiven |
   | `STAFF_PASSWORD_HASH` | The hash from step 2 |

   In the first value, replace `HOST`, `PORT` and `DATABASE` with your details from Aiven. The database is usually `defaultdb`. Don't copy the whole address from Aiven: it starts with `postgres://`, and Java needs `jdbc:postgresql://` without the user and password.

5. Check that the plan is **Free**, and confirm.
6. Wait for the first build. It can take 10 minutes or more. When the service is live, Render shows its address. Ours is https://clinic-waiting.onrender.com.

## Step 4. Check the app

1. Open the address. You should see "Which doctor do you need?".
2. Choose a doctor. You should see "No waiting time yet today", or "The clinic is closed now" outside opening hours (Monday to Friday, 08:00-18:00, Warsaw time).
3. Click **Log in as worker**, and log in with the username `worker` and your new password.
4. Add the doctor types that you need. The app starts with Dentist and Cardiologist only.
5. Save a time, and check it on the patient page during opening hours.

## Start the database again from zero

Do this only when the Liquibase files were written again from the beginning. **It deletes all doctor types and waiting times, and you can't undo it.**

**On your computer**

1. Stop the backend.
2. In the project folder, run:

   ```powershell
   docker compose -f backend/compose.yaml down -v
   ```

3. Start the backend. It creates an empty database and the new tables.

**On Aiven**

1. Merge the pull request with the new Liquibase files. Render starts to build the app.
2. Connect to the database. Replace `HOST` and `PORT` with your details from Aiven, and enter the Aiven password when the command asks for it:

   ```powershell
   docker run --rm -it postgres:17-alpine psql "host=HOST port=PORT dbname=defaultdb user=avnadmin sslmode=require"
   ```

3. Delete the old tables:

   ```sql
   DROP TABLE IF EXISTS wait_time, doctor_type, databasechangelog, databasechangeloglock;
   ```

4. Write `\q` to close the connection.
5. Wait for the status **Live** on Render. If the deploy failed, click **Manual Deploy**, and then **Deploy latest commit**.

## Good to know

- **Sleep:** the free service sleeps after 15 minutes without visitors. The next visitor waits until the app starts again, which took about 2.5 minutes in our test. Before a demo, open the page early.
- **Login:** after a sleep or an update, the worker must log in again. Saved times stay in the database.
- **Updates:** Render deploys every change that is merged into `master`.
- **Aiven:** the free database can be switched off if nobody uses it for a long time. You can switch it on again in the Aiven Console.
- **Secrets:** enter passwords only on Aiven and Render. Never write them in the code, on GitHub or in a chat.

## If something doesn't work

Open the service on Render and read **Logs**.

| Text in the logs | What to do |
|---|---|
| `STAFF_PASSWORD_HASH` could not be resolved | Add this value in **Environment** |
| `password authentication failed` | Check the database user and password |
| `UnknownHostException` | Check the host in `SPRING_DATASOURCE_URL` |
| `Connection refused` or `connect timed out` | Check the port, and that the Aiven service is **Running** |
| `relation "wait_time" already exists` | The old tables are still there. See "Start the database again from zero" |
| `'url' must start with "jdbc"` | The address must start with `jdbc:postgresql://` |

If the login always says "Wrong username or password", check that `STAFF_PASSWORD_HASH` starts with `$2y$10$` and has no spaces.
