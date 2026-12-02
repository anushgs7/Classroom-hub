# Classroom Hub

Student–lecturer work sharing: quizzes, assignments, homework and progress dashboards.

**Stack:** Java 21+ · Spring Boot 3.5 (MVC, Security, Data JPA) · Thymeleaf · embedded H2 file database (no DB server to install).

## Run

```bash
mvn spring-boot:run          # or: mvn package && java -jar target/classroom-hub-1.0.0.jar
```
Open http://localhost:8080

Demo accounts (created on first start): `lecturer / lecturer123`, `student / student123`.
Anyone can register as a student. Registering as a **lecturer** needs the access code in
`application.properties` (`app.lecturer-code`, default `LECTURER2026`), so change it.
Set `app.seed-demo=false` to skip the demo accounts.

Data is stored in `./data` (database) and `./uploads` (PDFs).

## Features

**Lecturer**
- Quizzes: any number of MCQ questions (4 options, one correct), start and end date/time. Per-quiz results show who has not attempted.
- Assignments / Homework: title, description, due date, optional PDF. View every submission, open the PDFs, give marks (0–100) and feedback.
- Dashboard: one row per student (quizzes taken, average score, assignments/homework submitted, average marks, overall %). Click a student for a full breakdown.

**Student**
- Quizzes can only be taken between start and end. One attempt each. The score and correct answers appear immediately after submitting. A countdown auto-submits at the deadline (15 s server grace).
- Assignments / Homework: submit a note and/or PDF before the due time (resubmit until then). Marks and feedback show up once graded.
- "My progress" dashboard with the same stats.

## Notes
- Overall % = (quizzes taken + assignments done + homework done) ÷ (quizzes started + all assignments + all homework).
- Times use the server's time zone.
- Uploads are accepted only if the name ends in `.pdf` and the file starts with the `%PDF-` signature. They are stored under random names and served only to permitted users.
