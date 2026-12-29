# KrishiSetu — Farmer Loan Management System (without notifications)

A Java 17 + Spring Boot + MySQL academic project with a responsive web interface.

## Features
- Farmer loan application form
- Loan application list
- Admin approve / reject / pending decision controls
- Dashboard totals and approved amount
- EMI/payment entry and payment history
- MySQL database storage
- No notification, email, SMS, or reminder module

## Run on Windows (VS Code)

1. Install **JDK 17 or newer** and **MySQL Server**.
2. Open this project folder in VS Code.
3. Open Terminal → New Terminal.
4. Set your MySQL credentials in PowerShell (replace the password with your actual MySQL root password):

   ```powershell
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
   ```

   If your MySQL server uses another port, set `DB_URL` too. Example for port 3307:

   ```powershell
   $env:DB_URL="jdbc:mysql://localhost:3307/farmer_loan_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
   ```

5. Run:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   If this folder does not contain Maven Wrapper, install Maven and run `mvn spring-boot:run` instead.

6. Open **http://localhost:8081** in Chrome.
7. Database tables are created/updated automatically. This version uses fresh table names (`farmer_loan_applications` and `farmer_loan_payments`) so it will not conflict with the old `application_no` table structure.

## Important
- Port **8081** is used to avoid the previous app already occupying port 8080.
- Keep the same PowerShell terminal open while the app is running; stop it with `Ctrl + C`.
- If MySQL password is unknown, reset/recover it before running; do not leave a made-up password here.
- This is an academic demo, not production banking software. It has no secure login/roles, KYC, automatic EMI schedule, notifications, payment gateway, or audit log. Approval controls are not protected by authentication. Do not enter real sensitive farmer data.
