# Java Library Management System

A desktop **Library Management System** built with **Java Swing** to demonstrate object-oriented programming, GUI development, input validation, role-based actions, and basic library transaction logic.

This project was developed as part of a **Software Design 150s group project at CPUT** and is included here as a practical Java portfolio project.

## What the application does

The application provides separate **Admin** and **Librarian** login flows and supports common library operations:

- Add books with validation
- Search books by title, author, or ISBN
- View book availability
- Issue books to students
- View current and returned loans
- Detect overdue books
- Return books
- Calculate late fees automatically
- Allow Admin users to remove available books

## Technical highlights

- Java Swing desktop GUI
- Object-oriented model classes
- Role-based login flow
- ISBN and form validation
- Search and filtering
- Loan and return business rules
- Due-date handling with `LocalDate`
- Automatic late-fee calculation
- Read-only table models with `JTable`
- In-memory application state for the runnable demo

## Project structure

```text
java-library-management-system/
├── README.md
├── .gitignore
├── src/
│   └── Main.java
└── docs/
    ├── SoftwareDesign150s.md
    ├── UML_and_Pseudocode.md
    ├── ProjectBrief_Memo.md
    └── Book_list1.docx
```

## Run the project

### Requirements

- JDK 11 or newer

### Command line

```bash
cd src
javac Main.java
java Main
```

You can also open the project in **IntelliJ IDEA**, **NetBeans**, or **VS Code** and run `Main.java`.

## Demo login details

| Role | Email | Password |
|---|---|---|
| Admin | `admin@library.demo` | `admin123` |
| Librarian | `librarian@library.demo` | `librarian123` |

These are demo credentials used only for the portfolio/coursework version.

## Example business rules

- ISBN values are normalised and validated before a book is added.
- Duplicate ISBNs are rejected.
- Books cannot be issued if they are already on loan.
- Return dates cannot be earlier than issue dates.
- Loans use a 14-day period.
- Late returns are charged **R2.00 per day**.
- Books currently on loan cannot be removed.

## Current limitation

The runnable version stores data **in memory**, so records reset when the application closes.

The project documentation discusses a fuller design using **MySQL and JDBC**. Connecting the current Swing application to persistent database storage would be a logical next step.

## Skills demonstrated

`Java` · `Swing` · `OOP` · `GUI Development` · `Input Validation` · `JTable` · `LocalDate` · `Business Logic` · `Software Design`

## Academic context

**Module:** Software Design 150s  
**Institution:** Cape Peninsula University of Technology (CPUT)

This was completed collaboratively as a group project. The repository is presented as a portfolio example of the Java/Swing implementation and software-design concepts used in the project.
