import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Library Management System (Java Swing, in-memory data).
 * Software Design 150s group project.
 *
 * Screens: Login -> Dashboard -> Add Book / View Books / Issue Book /
 *          Issued Books / Return Book.
 *
 * NOTE: the login details below are DEMO values for coursework only.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame());
    }

    // =====================================================================
    //  MODEL CLASSES
    // =====================================================================

    /** A book in the catalogue. */
    public static class BookRecord {
        private final String title;
        private final String author;
        private final String isbn;
        private final int year;
        private boolean available = true;

        public BookRecord(String title, String author, String isbn, int year) {
            this.title = title;
            this.author = author;
            this.isbn = isbn;
            this.year = year;
        }

        public String getTitle()  { return title; }
        public String getAuthor() { return author; }
        public String getIsbn()   { return isbn; }
        public int getYear()      { return year; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
    }

    /** One loan: created when a book is issued, completed when it is returned. */
    public static class IssueRecord {
        private final BookRecord book;
        private final String studentName;
        private final String studentId;
        private final String phone;
        private final LocalDate issued;
        private LocalDate returned; // null while the book is still out

        public IssueRecord(BookRecord book, String studentName, String studentId,
                           String phone, LocalDate issued) {
            this.book = book;
            this.studentName = studentName;
            this.studentId = studentId;
            this.phone = phone;
            this.issued = issued;
        }

        public BookRecord getBook()      { return book; }
        public String getStudentName()   { return studentName; }
        public String getStudentId()     { return studentId; }
        public String getPhone()         { return phone; }
        public LocalDate getIssued()     { return issued; }
        public LocalDate getReturned()   { return returned; }
        public void setReturned(LocalDate returned) { this.returned = returned; }
        public LocalDate getDue()        { return issued.plusDays(LibraryData.LOAN_DAYS); }
        public boolean isOpen()          { return returned == null; }
    }

    /** Result of an operation: success flag plus a message for the user. */
    public static class Result {
        public final boolean ok;
        public final String message;

        public Result(boolean ok, String message) {
            this.ok = ok;
            this.message = message;
        }
    }

    // =====================================================================
    //  DATA + BUSINESS RULES (all validation lives here)
    // =====================================================================

    public static class LibraryData {
        public static final int LOAN_DAYS = 14;
        public static final double FINE_PER_DAY = 2.00;

        // Demo credentials (coursework only - never hard-code real ones)
        private static final String ADMIN_EMAIL = "admin@library.demo";
        private static final String ADMIN_PASS = "admin123";
        private static final String LIBRARIAN_EMAIL = "librarian@library.demo";
        private static final String LIBRARIAN_PASS = "librarian123";

        public static final String ROLE_ADMIN = "Admin";
        public static final String ROLE_LIBRARIAN = "Librarian";

        public static String currentRole = "";

        public static final List<BookRecord> books = new ArrayList<>();
        public static final List<IssueRecord> issues = new ArrayList<>();

        static { // starter catalogue so the app is not empty on first run
            books.add(new BookRecord("A Darker Shade of Magic", "V.E. Schwab", "9780765376459", 2015));
            books.add(new BookRecord("The Final Empire", "Brandon Sanderson", "9780765311788", 2016));
            books.add(new BookRecord("Caraval", "Stephanie Garber", "9781250095251", 2018));
            books.add(new BookRecord("Murder in the Family", "Cara Hunter", "9780008530020", 2023));
            books.add(new BookRecord("The Teacher", "Freida McFadden", "9781464221378", 2024));
            books.add(new BookRecord("Long Walk to Freedom", "Nelson Mandela", "9781405091886", 1994));
            books.add(new BookRecord("Modern Software Engineering", "David Farley", "9780137314911", 2022));
            books.add(new BookRecord("Designing Machine Learning Systems", "Chip Huyen", "9781098107963", 2022));
        }

        /** True if the email and password match the demo account for this role. */
        public static boolean authenticate(String role, String email, String password) {
            if (ROLE_ADMIN.equals(role)) {
                return ADMIN_EMAIL.equalsIgnoreCase(email) && ADMIN_PASS.equals(password);
            }
            return LIBRARIAN_EMAIL.equalsIgnoreCase(email) && LIBRARIAN_PASS.equals(password);
        }

        public static boolean isAdmin() {
            return ROLE_ADMIN.equals(currentRole);
        }

        /** Removes spaces and hyphens so 978-0-14... and 9780... match. */
        public static String normaliseIsbn(String raw) {
            return raw == null ? "" : raw.replaceAll("[\\s-]", "").toUpperCase();
        }

        /** ISBN-10 (last char may be X) or ISBN-13. */
        public static boolean isValidIsbn(String isbn) {
            return isbn.matches("\\d{13}") || isbn.matches("\\d{9}[\\dX]");
        }

        public static BookRecord findBook(String isbn) {
            for (BookRecord b : books) {
                if (b.getIsbn().equals(isbn)) {
                    return b;
                }
            }
            return null;
        }

        private static IssueRecord findOpenIssue(String isbn, String studentId) {
            for (IssueRecord r : issues) {
                if (r.isOpen() && r.getBook().getIsbn().equals(isbn)
                        && r.getStudentId().equalsIgnoreCase(studentId)) {
                    return r;
                }
            }
            return null;
        }

        private static LocalDate parseDate(String text) {
            try {
                return LocalDate.parse(text.trim());
            } catch (DateTimeParseException ex) {
                return null;
            }
        }

        public static Result addBook(String title, String author, String rawIsbn, String yearText) {
            title = title.trim();
            author = author.trim();
            String isbn = normaliseIsbn(rawIsbn);

            if (title.isEmpty() || author.isEmpty() || isbn.isEmpty() || yearText.trim().isEmpty()) {
                return new Result(false, "Please fill in every field.");
            }
            if (!isValidIsbn(isbn)) {
                return new Result(false, "ISBN must be 10 or 13 characters (digits only; hyphens allowed).");
            }
            int year;
            try {
                year = Integer.parseInt(yearText.trim());
            } catch (NumberFormatException ex) {
                return new Result(false, "Year must be a whole number, e.g. 2021.");
            }
            if (year < 1000 || year > LocalDate.now().getYear()) {
                return new Result(false, "Year must be between 1000 and " + LocalDate.now().getYear() + ".");
            }
            if (findBook(isbn) != null) {
                return new Result(false, "A book with this ISBN already exists.");
            }
            books.add(new BookRecord(title, author, isbn, year));
            return new Result(true, "\"" + title + "\" was added to the library.");
        }

        public static Result removeBook(BookRecord book) {
            if (!book.isAvailable()) {
                return new Result(false, "This book is currently issued and cannot be removed.");
            }
            books.remove(book);
            return new Result(true, "Book removed.");
        }

        public static Result issueBook(String rawIsbn, String studentName, String studentId,
                                       String phone, String dateText) {
            String isbn = normaliseIsbn(rawIsbn);
            studentName = studentName.trim();
            studentId = studentId.trim();
            phone = phone.trim();

            if (isbn.isEmpty() || studentName.isEmpty() || studentId.isEmpty()
                    || phone.isEmpty() || dateText.trim().isEmpty()) {
                return new Result(false, "Please fill in every field.");
            }
            BookRecord book = findBook(isbn);
            if (book == null) {
                return new Result(false, "No book with that ISBN exists in the library.");
            }
            if (!book.isAvailable()) {
                return new Result(false, "\"" + book.getTitle() + "\" is already issued.");
            }
            if (!studentId.matches("[A-Za-z0-9]{4,15}")) {
                return new Result(false, "Student ID must be 4-15 letters/digits.");
            }
            if (!phone.matches("\\+?\\d{10,15}")) {
                return new Result(false, "Phone must be 10-15 digits (optional leading +).");
            }
            LocalDate date = parseDate(dateText);
            if (date == null) {
                return new Result(false, "Date must be in the format yyyy-MM-dd, e.g. 2025-03-14.");
            }
            issues.add(new IssueRecord(book, studentName, studentId, phone, date));
            book.setAvailable(false);
            return new Result(true, "\"" + book.getTitle() + "\" issued to " + studentName
                    + ".\nDue back on " + date.plusDays(LOAN_DAYS) + ".");
        }

        public static Result returnBook(String rawIsbn, String studentId, String dateText) {
            String isbn = normaliseIsbn(rawIsbn);
            studentId = studentId.trim();

            if (isbn.isEmpty() || studentId.isEmpty() || dateText.trim().isEmpty()) {
                return new Result(false, "Please fill in every field.");
            }
            LocalDate date = parseDate(dateText);
            if (date == null) {
                return new Result(false, "Date must be in the format yyyy-MM-dd, e.g. 2025-03-28.");
            }
            IssueRecord record = findOpenIssue(isbn, studentId);
            if (record == null) {
                return new Result(false, "No open loan found for that ISBN and student ID.");
            }
            if (date.isBefore(record.getIssued())) {
                return new Result(false, "Return date cannot be before the issue date ("
                        + record.getIssued() + ").");
            }
            record.setReturned(date);
            record.getBook().setAvailable(true);

            long lateDays = ChronoUnit.DAYS.between(record.getDue(), date);
            if (lateDays > 0) {
                return new Result(true, "Book returned " + lateDays + " day(s) late.\nFine: R"
                        + String.format("%.2f", lateDays * FINE_PER_DAY));
            }
            return new Result(true, "Book returned on time. No fine.");
        }

        public static int countAvailable() {
            int n = 0;
            for (BookRecord b : books) {
                if (b.isAvailable()) {
                    n++;
                }
            }
            return n;
        }
    }

    // =====================================================================
    //  UI HELPERS
    // =====================================================================

    private static JPanel newFormPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));
        return p;
    }

    private static void addRow(JPanel panel, int row, String label, Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(6, 6, 6, 12);
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
    }

    private static JLabel heading(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, 20));
        l.setBorder(BorderFactory.createEmptyBorder(15, 0, 5, 0));
        return l;
    }

    private static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    private static void showResult(Component parent, Result r) {
        JOptionPane.showMessageDialog(parent, r.message,
                r.ok ? "Success" : "Error",
                r.ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    /** Base window: sets the common frame options once. */
    public abstract static class BaseFrame extends JFrame {
        protected BaseFrame(String title, int width, int height) {
            setTitle(title);
            setSize(width, height);
            setLocationRelativeTo(null);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        }

        protected void backToDashboard() {
            dispose();
            new DashboardFrame();
        }
    }

    // =====================================================================
    //  SCREENS
    // =====================================================================

    /** Login screen with separate Admin and Librarian panels. */
    public static class LoginFrame extends BaseFrame {
        private final JTextField adminEmail = new JTextField(14);
        private final JPasswordField adminPass = new JPasswordField(14);
        private final JTextField libEmail = new JTextField(14);
        private final JPasswordField libPass = new JPasswordField(14);

        public LoginFrame() {
            super("Library Management - Login", 620, 360);
            setLayout(new BorderLayout());
            add(heading("eLibrary"), BorderLayout.NORTH);

            JPanel centre = new JPanel(new GridLayout(1, 2, 10, 0));
            centre.add(buildPanel(LibraryData.ROLE_ADMIN, adminEmail, adminPass));
            centre.add(buildPanel(LibraryData.ROLE_LIBRARIAN, libEmail, libPass));
            add(centre, BorderLayout.CENTER);

            JLabel hint = new JLabel("Demo logins: admin@library.demo / admin123   |   "
                    + "librarian@library.demo / librarian123", SwingConstants.CENTER);
            hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 11f));
            hint.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
            add(hint, BorderLayout.SOUTH);

            setVisible(true);
        }

        private JPanel buildPanel(String role, JTextField email, JPasswordField pass) {
            JPanel p = newFormPanel();
            p.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder(role + " Login"),
                    BorderFactory.createEmptyBorder(10, 10, 10, 10)));
            addRow(p, 0, "Email", email);
            addRow(p, 1, "Password", pass);

            JButton login = new JButton("Login - " + role);
            login.addActionListener(e -> attemptLogin(role, email, pass));
            pass.addActionListener(e -> attemptLogin(role, email, pass)); // Enter key

            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = 2;
            c.gridwidth = 2;
            c.insets = new Insets(15, 6, 6, 6);
            p.add(login, c);
            return p;
        }

        private void attemptLogin(String role, JTextField email, JPasswordField pass) {
            String e = email.getText().trim();
            String p = String.valueOf(pass.getPassword());
            if (e.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter both email and password.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (LibraryData.authenticate(role, e, p)) {
                LibraryData.currentRole = role;
                dispose();
                new DashboardFrame();
            } else {
                pass.setText("");
                JOptionPane.showMessageDialog(this, "Invalid credentials.",
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Main menu shown after login. */
    public static class DashboardFrame extends BaseFrame {
        public DashboardFrame() {
            super("Library - Dashboard", 640, 340);
            setLayout(new BorderLayout());
            add(heading("Welcome, " + LibraryData.currentRole), BorderLayout.NORTH);

            int total = LibraryData.books.size();
            int available = LibraryData.countAvailable();
            JLabel stats = new JLabel("Books: " + total + "   |   Available: " + available
                    + "   |   Issued: " + (total - available), SwingConstants.CENTER);
            JPanel top = new JPanel(new BorderLayout());
            top.add(stats, BorderLayout.CENTER);
            add(top, BorderLayout.CENTER);

            JPanel buttons = new JPanel(new GridLayout(2, 3, 12, 12));
            buttons.setBorder(BorderFactory.createEmptyBorder(10, 20, 25, 20));
            buttons.add(menuButton("Add Book", () -> new AddBookFrame()));
            buttons.add(menuButton("View Books", () -> new ViewBookFrame()));
            buttons.add(menuButton("Issue Book", () -> new IssueBookFrame()));
            buttons.add(menuButton("Issued Books", () -> new IssuedBooksFrame()));
            buttons.add(menuButton("Return Book", () -> new ReturnBookFrame()));
            buttons.add(menuButton("Logout", () -> {
                LibraryData.currentRole = "";
                new LoginFrame();
            }));
            add(buttons, BorderLayout.SOUTH);

            setVisible(true);
        }

        private JButton menuButton(String text, Runnable action) {
            JButton b = new JButton(text);
            b.addActionListener(e -> {
                dispose();
                action.run();
            });
            return b;
        }
    }

    /** Form to register a new book. */
    public static class AddBookFrame extends BaseFrame {
        private final JTextField title = new JTextField(20);
        private final JTextField author = new JTextField(20);
        private final JTextField isbn = new JTextField(20);
        private final JTextField year = new JTextField(20);

        public AddBookFrame() {
            super("Add Book", 420, 330);
            setLayout(new BorderLayout());
            add(heading("Add Book"), BorderLayout.NORTH);

            JPanel form = newFormPanel();
            addRow(form, 0, "Title", title);
            addRow(form, 1, "Author", author);
            addRow(form, 2, "ISBN", isbn);
            addRow(form, 3, "Year", year);
            add(form, BorderLayout.CENTER);

            JButton submit = new JButton("Submit");
            JButton back = new JButton("Previous");
            submit.addActionListener(e -> {
                Result r = LibraryData.addBook(title.getText(), author.getText(),
                        isbn.getText(), year.getText());
                showResult(this, r);
                if (r.ok) {
                    title.setText("");
                    author.setText("");
                    isbn.setText("");
                    year.setText("");
                }
            });
            back.addActionListener(e -> backToDashboard());

            JPanel south = new JPanel(new FlowLayout());
            south.add(submit);
            south.add(back);
            add(south, BorderLayout.SOUTH);
            setVisible(true);
        }
    }

    /** Table of all books with search; admins can also remove books. */
    public static class ViewBookFrame extends BaseFrame {
        private final DefaultTableModel model =
                readOnlyModel(new String[]{"Title", "Author", "ISBN", "Year", "Status"});
        private final JTable table = new JTable(model);
        private final JTextField search = new JTextField(20);
        private final List<BookRecord> shown = new ArrayList<>();

        public ViewBookFrame() {
            super("View Books", 760, 460);
            setLayout(new BorderLayout());
            add(heading("Library Books"), BorderLayout.NORTH);

            JPanel center = new JPanel(new BorderLayout());
            JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton go = new JButton("Search");
            JButton clear = new JButton("Clear");
            searchBar.add(new JLabel("Title / author / ISBN:"));
            searchBar.add(search);
            searchBar.add(go);
            searchBar.add(clear);
            center.add(searchBar, BorderLayout.NORTH);
            center.add(new JScrollPane(table), BorderLayout.CENTER);
            add(center, BorderLayout.CENTER);

            go.addActionListener(e -> refresh());
            search.addActionListener(e -> refresh());
            clear.addActionListener(e -> {
                search.setText("");
                refresh();
            });

            JPanel south = new JPanel(new FlowLayout());
            if (LibraryData.isAdmin()) {
                JButton remove = new JButton("Remove Selected (Admin)");
                remove.addActionListener(e -> removeSelected());
                south.add(remove);
            }
            JButton back = new JButton("Previous");
            back.addActionListener(e -> backToDashboard());
            south.add(back);
            add(south, BorderLayout.SOUTH);

            refresh();
            setVisible(true);
        }

        private void refresh() {
            String q = search.getText().trim().toLowerCase();
            model.setRowCount(0);
            shown.clear();
            for (BookRecord b : LibraryData.books) {
                boolean match = q.isEmpty()
                        || b.getTitle().toLowerCase().contains(q)
                        || b.getAuthor().toLowerCase().contains(q)
                        || b.getIsbn().contains(LibraryData.normaliseIsbn(q));
                if (match) {
                    shown.add(b);
                    model.addRow(new Object[]{b.getTitle(), b.getAuthor(), b.getIsbn(),
                            b.getYear(), b.isAvailable() ? "Available" : "Issued"});
                }
            }
        }

        private void removeSelected() {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a book first.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            BookRecord book = shown.get(row);
            int ok = JOptionPane.showConfirmDialog(this,
                    "Remove \"" + book.getTitle() + "\"?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                Result r = LibraryData.removeBook(book);
                showResult(this, r);
                refresh();
            }
        }
    }

    /** Form to issue a book to a student. */
    public static class IssueBookFrame extends BaseFrame {
        private final JTextField isbn = new JTextField(20);
        private final JTextField studentName = new JTextField(20);
        private final JTextField studentId = new JTextField(20);
        private final JTextField phone = new JTextField(20);
        private final JTextField date = new JTextField(LocalDate.now().toString(), 20);

        public IssueBookFrame() {
            super("Issue Book", 440, 360);
            setLayout(new BorderLayout());
            add(heading("Issue Book"), BorderLayout.NORTH);

            JPanel form = newFormPanel();
            addRow(form, 0, "Book ISBN", isbn);
            addRow(form, 1, "Student name", studentName);
            addRow(form, 2, "Student ID", studentId);
            addRow(form, 3, "Student phone", phone);
            addRow(form, 4, "Issue date (yyyy-MM-dd)", date);
            add(form, BorderLayout.CENTER);

            JButton issue = new JButton("Issue Book");
            JButton back = new JButton("Previous");
            issue.addActionListener(e -> {
                Result r = LibraryData.issueBook(isbn.getText(), studentName.getText(),
                        studentId.getText(), phone.getText(), date.getText());
                showResult(this, r);
                if (r.ok) {
                    isbn.setText("");
                    studentName.setText("");
                    studentId.setText("");
                    phone.setText("");
                }
            });
            back.addActionListener(e -> backToDashboard());

            JPanel south = new JPanel(new FlowLayout());
            south.add(issue);
            south.add(back);
            add(south, BorderLayout.SOUTH);
            setVisible(true);
        }
    }

    /** Table of every loan (open and returned). */
    public static class IssuedBooksFrame extends BaseFrame {
        public IssuedBooksFrame() {
            super("Issued Books", 900, 440);
            setLayout(new BorderLayout());
            add(heading("Issued Books"), BorderLayout.NORTH);

            DefaultTableModel model = readOnlyModel(new String[]{
                    "Title", "ISBN", "Student", "Student ID", "Phone", "Issued", "Due", "Status"});
            LocalDate today = LocalDate.now();
            for (IssueRecord r : LibraryData.issues) {
                String status;
                if (!r.isOpen()) {
                    status = "Returned " + r.getReturned();
                } else if (today.isAfter(r.getDue())) {
                    status = "OVERDUE";
                } else {
                    status = "Issued";
                }
                model.addRow(new Object[]{r.getBook().getTitle(), r.getBook().getIsbn(),
                        r.getStudentName(), r.getStudentId(), r.getPhone(),
                        r.getIssued(), r.getDue(), status});
            }
            add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);

            JButton back = new JButton("Previous");
            back.addActionListener(e -> backToDashboard());
            JPanel south = new JPanel(new FlowLayout());
            south.add(back);
            add(south, BorderLayout.SOUTH);
            setVisible(true);
        }
    }

    /** Form to return a book; calculates any late fine. */
    public static class ReturnBookFrame extends BaseFrame {
        private final JTextField isbn = new JTextField(20);
        private final JTextField studentId = new JTextField(20);
        private final JTextField date = new JTextField(LocalDate.now().toString(), 20);

        public ReturnBookFrame() {
            super("Return Book", 420, 300);
            setLayout(new BorderLayout());
            add(heading("Return Book"), BorderLayout.NORTH);

            JPanel form = newFormPanel();
            addRow(form, 0, "Book ISBN", isbn);
            addRow(form, 1, "Student ID", studentId);
            addRow(form, 2, "Return date (yyyy-MM-dd)", date);
            add(form, BorderLayout.CENTER);

            JButton ret = new JButton("Return Book");
            JButton back = new JButton("Previous");
            ret.addActionListener(e -> {
                Result r = LibraryData.returnBook(isbn.getText(), studentId.getText(), date.getText());
                showResult(this, r);
                if (r.ok) {
                    isbn.setText("");
                    studentId.setText("");
                }
            });
            back.addActionListener(e -> backToDashboard());

            JPanel south = new JPanel(new FlowLayout());
            south.add(ret);
            south.add(back);
            add(south, BorderLayout.SOUTH);
            setVisible(true);
        }
    }
}
