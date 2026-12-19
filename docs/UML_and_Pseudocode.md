# UML Diagrams and Pseudocode

These match the submitted code in [`src/Main.java`](../src/Main.java).
The diagrams are written in Mermaid, which GitHub renders automatically.

---

## 1. Class Diagram

```mermaid
classDiagram
    direction TB

    class JFrame {
        <<Swing>>
    }

    class BaseFrame {
        <<abstract>>
        #BaseFrame(title, width, height)
        #backToDashboard() void
    }

    class LoginFrame {
        -JTextField adminEmail
        -JPasswordField adminPass
        -JTextField libEmail
        -JPasswordField libPass
        +LoginFrame()
        -buildPanel(role, email, pass) JPanel
        -attemptLogin(role, email, pass) void
    }

    class DashboardFrame {
        +DashboardFrame()
        -menuButton(text, action) JButton
    }

    class AddBookFrame {
        -JTextField title
        -JTextField author
        -JTextField isbn
        -JTextField year
        +AddBookFrame()
    }

    class ViewBookFrame {
        -DefaultTableModel model
        -JTable table
        -JTextField search
        +ViewBookFrame()
        -refresh() void
        -removeSelected() void
    }

    class IssueBookFrame {
        -JTextField isbn
        -JTextField studentName
        -JTextField studentId
        -JTextField phone
        -JTextField date
        +IssueBookFrame()
    }

    class IssuedBooksFrame {
        +IssuedBooksFrame()
    }

    class ReturnBookFrame {
        -JTextField isbn
        -JTextField studentId
        -JTextField date
        +ReturnBookFrame()
    }

    class LibraryData {
        +int LOAN_DAYS$
        +double FINE_PER_DAY$
        +String currentRole$
        +List books$
        +List issues$
        +authenticate(role, email, password) boolean$
        +isAdmin() boolean$
        +normaliseIsbn(raw) String$
        +isValidIsbn(isbn) boolean$
        +findBook(isbn) BookRecord$
        +addBook(title, author, isbn, year) Result$
        +removeBook(book) Result$
        +issueBook(isbn, name, studentId, phone, date) Result$
        +returnBook(isbn, studentId, date) Result$
        +countAvailable() int$
    }

    class BookRecord {
        -String title
        -String author
        -String isbn
        -int year
        -boolean available
        +BookRecord(title, author, isbn, year)
        +isAvailable() boolean
        +setAvailable(available) void
    }

    class IssueRecord {
        -String studentName
        -String studentId
        -String phone
        -LocalDate issued
        -LocalDate returned
        +IssueRecord(book, name, id, phone, issued)
        +getDue() LocalDate
        +isOpen() boolean
        +setReturned(date) void
    }

    class Result {
        +boolean ok
        +String message
        +Result(ok, message)
    }

    JFrame <|-- BaseFrame
    BaseFrame <|-- LoginFrame
    BaseFrame <|-- DashboardFrame
    BaseFrame <|-- AddBookFrame
    BaseFrame <|-- ViewBookFrame
    BaseFrame <|-- IssueBookFrame
    BaseFrame <|-- IssuedBooksFrame
    BaseFrame <|-- ReturnBookFrame

    LibraryData "1" o-- "*" BookRecord : stores
    LibraryData "1" o-- "*" IssueRecord : stores
    IssueRecord "*" --> "1" BookRecord : loan of

    LoginFrame ..> LibraryData : authenticate
    AddBookFrame ..> LibraryData : addBook
    ViewBookFrame ..> LibraryData : view / remove
    IssueBookFrame ..> LibraryData : issueBook
    IssuedBooksFrame ..> LibraryData : reads issues
    ReturnBookFrame ..> LibraryData : returnBook
    LibraryData ..> Result : returns
```

---

## 2. Screen Navigation

```mermaid
flowchart LR
    L[LoginFrame] -->|valid credentials| D[DashboardFrame]
    D --> A[AddBookFrame]
    D --> V[ViewBookFrame]
    D --> I[IssueBookFrame]
    D --> IB[IssuedBooksFrame]
    D --> R[ReturnBookFrame]
    D -->|Logout| L
    A -->|Previous| D
    V -->|Previous| D
    I -->|Previous| D
    IB -->|Previous| D
    R -->|Previous| D
```

---

## 3. Use Case Diagram

```mermaid
flowchart LR
    Admin([Admin])
    Lib([Librarian])

    subgraph System[Library Management System]
        UC1(Log in)
        UC2(Add book)
        UC3(View / search books)
        UC4(Issue book)
        UC5(View issued books)
        UC6(Return book and calculate fine)
        UC7(Remove book)
    end

    Lib --> UC1
    Lib --> UC2
    Lib --> UC3
    Lib --> UC4
    Lib --> UC5
    Lib --> UC6
    Admin --> UC1
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6
    Admin --> UC7
```

---

## 4. Pseudocode

### 4.1 Program start
```
PROGRAM Main
    START Swing event thread
    CREATE LoginFrame
END PROGRAM
```

### 4.2 Login
```
FUNCTION attemptLogin(role, emailField, passwordField)
    email    = TRIM(text of emailField)
    password = text of passwordField

    IF email is empty OR password is empty THEN
        SHOW error "Enter both email and password"
        RETURN
    END IF

    IF authenticate(role, email, password) THEN
        SET currentRole = role
        CLOSE LoginFrame
        OPEN DashboardFrame
    ELSE
        CLEAR passwordField
        SHOW error "Invalid credentials"
    END IF
END FUNCTION

FUNCTION authenticate(role, email, password)
    IF role = "Admin" THEN
        RETURN email matches adminEmail (ignore case) AND password = adminPassword
    ELSE
        RETURN email matches librarianEmail (ignore case) AND password = librarianPassword
    END IF
END FUNCTION
```

### 4.3 Add book
```
FUNCTION addBook(title, author, rawIsbn, yearText)
    isbn = REMOVE spaces and hyphens FROM rawIsbn

    IF any of title, author, isbn, yearText is empty THEN
        RETURN Result(false, "Please fill in every field")
    END IF
    IF isbn is NOT 13 digits AND NOT (9 digits followed by a digit or X) THEN
        RETURN Result(false, "Invalid ISBN")
    END IF

    TRY
        year = CONVERT yearText TO integer
    CATCH NumberFormatException
        RETURN Result(false, "Year must be a whole number")
    END TRY

    IF year < 1000 OR year > current year THEN
        RETURN Result(false, "Year out of range")
    END IF
    IF findBook(isbn) EXISTS THEN
        RETURN Result(false, "Duplicate ISBN")
    END IF

    ADD new BookRecord(title, author, isbn, year) TO books
    RETURN Result(true, "Book added")
END FUNCTION
```

### 4.4 View and search books
```
FUNCTION refresh()
    query = LOWERCASE(TRIM(text of searchField))
    CLEAR table rows
    FOR EACH book IN books
        IF query is empty
           OR title contains query
           OR author contains query
           OR isbn contains query THEN
            ADD row (title, author, isbn, year, "Available" or "Issued")
        END IF
    END FOR
END FUNCTION
```

### 4.5 Remove book (Admin only)
```
FUNCTION removeBook(book)
    IF book is not available THEN
        RETURN Result(false, "Book is currently issued")
    END IF
    REMOVE book FROM books
    RETURN Result(true, "Book removed")
END FUNCTION
```

### 4.6 Issue book
```
FUNCTION issueBook(rawIsbn, studentName, studentId, phone, dateText)
    isbn = REMOVE spaces and hyphens FROM rawIsbn

    IF any input is empty THEN
        RETURN Result(false, "Please fill in every field")
    END IF

    book = findBook(isbn)
    IF book does not exist THEN
        RETURN Result(false, "No book with that ISBN")
    END IF
    IF book is not available THEN
        RETURN Result(false, "Book already issued")
    END IF
    IF studentId is NOT 4-15 letters/digits THEN
        RETURN Result(false, "Invalid student ID")
    END IF
    IF phone is NOT 10-15 digits (optional leading +) THEN
        RETURN Result(false, "Invalid phone number")
    END IF

    date = PARSE dateText AS yyyy-MM-dd
    IF parse fails THEN
        RETURN Result(false, "Invalid date format")
    END IF

    ADD new IssueRecord(book, studentName, studentId, phone, date) TO issues
    SET book.available = false
    RETURN Result(true, "Issued. Due on " + (date + 14 days))
END FUNCTION
```

### 4.7 Return book and fine
```
FUNCTION returnBook(rawIsbn, studentId, dateText)
    isbn = REMOVE spaces and hyphens FROM rawIsbn

    IF any input is empty THEN
        RETURN Result(false, "Please fill in every field")
    END IF

    date = PARSE dateText AS yyyy-MM-dd
    IF parse fails THEN
        RETURN Result(false, "Invalid date format")
    END IF

    record = FIND open IssueRecord WHERE book.isbn = isbn AND studentId matches
    IF record does not exist THEN
        RETURN Result(false, "No open loan found")
    END IF
    IF date is before record.issued THEN
        RETURN Result(false, "Return date before issue date")
    END IF

    SET record.returned = date
    SET record.book.available = true

    lateDays = DAYS BETWEEN record.due AND date
    IF lateDays > 0 THEN
        fine = lateDays * 2.00
        RETURN Result(true, "Returned late. Fine: R" + fine)
    ELSE
        RETURN Result(true, "Returned on time. No fine")
    END IF
END FUNCTION
```

### 4.8 Issued books status
```
FUNCTION buildIssuedTable()
    today = CURRENT date
    FOR EACH record IN issues
        IF record is returned THEN
            status = "Returned " + record.returned
        ELSE IF today > record.due THEN
            status = "OVERDUE"
        ELSE
            status = "Issued"
        END IF
        ADD row (title, isbn, student, studentId, phone, issued, due, status)
    END FOR
END FUNCTION
```
