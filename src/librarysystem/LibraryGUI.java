package librarysystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

class LibraryGUI extends JFrame {
    
    private List<Book> rawBooks = new ArrayList<>();
    private BinarySearchTree bst;
    private GenreDictionary genreIndex;
    private SparseInventoryMatrix inventoryMatrix;
    
    private JTable table;
    private DefaultTableModel tableModel;
    private JComboBox<String> genreCombo;
    private JTextField searchField;
    private JPanel statsPanel;

    private final String DB_FILE = "biblioteca_db.txt";

    public LibraryGUI() {
        super("Sistema de Biblioteca - Estructuras de Datos");
        setSize(1200, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        inventoryMatrix = new SparseInventoryMatrix();
        
        loadData(); 
        rebuildStructures();
        
        initUI();
        refreshTable();
    }

    private void initUI() {
        setLayout(new BorderLayout());

        // ---------------------------------------------------------
        // 1. CREAR TABLA PRIMERO (Para evitar el NullPointerException)
        // ---------------------------------------------------------
        String[] cols = {"ID", "Título", "Autor", "Año", "Género", "Copias (Disp/Total)", "Estado"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        table = new JTable(tableModel);
        table.setRowHeight(30);
        table.setFont(new Font("SansSerif", Font.PLAIN, 14));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));

        // ---------------------------------------------------------
        // 2. BARRA SUPERIOR (Ahora que la tabla existe, podemos crear el combo)
        // ---------------------------------------------------------
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        topPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        topPanel.setBackground(new Color(240, 240, 245));

        JButton btnAdd = new JButton(" + Nuevo Libro ");
        btnAdd.setBackground(new Color(50, 100, 200));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.addActionListener(e -> showAddBookDialog());

        searchField = new JTextField(20);
        JButton btnSearch = new JButton("Buscar");
        btnSearch.addActionListener(e -> refreshTable());

        genreCombo = new JComboBox<>();
        genreCombo.addItem("Todos");
        genreCombo.addActionListener(e -> refreshTable()); // Ya no lanzará error
        
        // Llenar el combo de géneros
        updateGenreCombo();

        topPanel.add(btnAdd);
        topPanel.add(new JLabel("   |   Buscar:"));
        topPanel.add(searchField);
        topPanel.add(btnSearch);
        topPanel.add(new JLabel("   |   Filtrar Género:"));
        topPanel.add(genreCombo);

        add(topPanel, BorderLayout.NORTH);

        // ---------------------------------------------------------
        // 3. PESTAÑAS Y PANELES
        // ---------------------------------------------------------
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("SansSerif", Font.BOLD, 13));

        // PESTAÑA 1: LISTADO
        JPanel listPanel = new JPanel(new BorderLayout());
        JScrollPane scrollPane = new JScrollPane(table);
        listPanel.add(scrollPane, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnBorrow = new JButton("Prestar Copia (-)");
        btnBorrow.setBackground(new Color(255, 165, 0));
        
        JButton btnReturn = new JButton("Devolver Copia (+)");
        btnReturn.setBackground(new Color(60, 179, 113));

        JButton btnDelete = new JButton("Eliminar Libro");
        btnDelete.setBackground(new Color(220, 53, 69));
        btnDelete.setForeground(Color.WHITE);

        btnBorrow.addActionListener(e -> handleBorrow());
        btnReturn.addActionListener(e -> handleReturn());
        btnDelete.addActionListener(e -> handleDelete());

        actionPanel.add(btnBorrow);
        actionPanel.add(btnReturn);
        actionPanel.add(new JSeparator(SwingConstants.VERTICAL));
        actionPanel.add(btnDelete);
        listPanel.add(actionPanel, BorderLayout.SOUTH);

        tabbedPane.addTab("📚 Listado (Árbol BST)", listPanel);

        // PESTAÑA 2: MATRIZ
        JPanel statsContainer = new JPanel(new BorderLayout());
        statsPanel = new JPanel();
        statsPanel.setLayout(new BoxLayout(statsPanel, BoxLayout.Y_AXIS));
        statsPanel.setBackground(Color.WHITE);
        
        statsContainer.add(new JScrollPane(statsPanel), BorderLayout.CENTER);
        tabbedPane.addTab("📊 Inventario & Matriz Dispersa", statsContainer);

        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 1) refreshStatsView();
        });

        add(tabbedPane, BorderLayout.CENTER);
    }

    // --- LÓGICA ---

    private void rebuildStructures() {
        bst = new BinarySearchTree();
        genreIndex = new GenreDictionary();

        for (Book b : rawBooks) {
            int borrowed = inventoryMatrix.getBorrowedCount(b.id, b.totalCopies);
            b.availableCopies = b.totalCopies - borrowed;
            bst.insert(b);
            genreIndex.add(b);
        }
    }

    private void refreshTable() {
        // CORRECCIÓN DE BUG: Verificar si tableModel es null antes de usarlo
        if (tableModel == null) return;

        tableModel.setRowCount(0);
        List<Book> booksToShow;

        String genre = (String) genreCombo.getSelectedItem();
        String query = searchField.getText().toLowerCase();

        if (genre != null && !genre.equals("Todos")) {
            booksToShow = genreIndex.getByGenre(genre);
            booksToShow.sort(Comparator.comparing(b -> b.title));
        } else {
            booksToShow = bst.inOrderTraversal();
        }

        if (!query.isEmpty()) {
            booksToShow = booksToShow.stream()
                .filter(b -> b.title.toLowerCase().contains(query) || b.author.toLowerCase().contains(query))
                .collect(Collectors.toList());
        }

        for (Book b : booksToShow) {
            String status = (b.availableCopies > 0) ? "DISPONIBLE" : "AGOTADO";
            String copiesStr = b.availableCopies + " / " + b.totalCopies;
            Object[] row = {b.id, b.title, b.author, b.year, b.genre, copiesStr, status};
            tableModel.addRow(row);
        }
    }

    private void refreshStatsView() {
        statsPanel.removeAll();
        
        // Resumen
        JPanel summary = new JPanel(new GridLayout(1, 3, 20, 20));
        summary.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        summary.setBackground(new Color(245, 247, 250));
        summary.setMaximumSize(new Dimension(2000, 100));
        
        int totalBooks = rawBooks.size();
        int totalInventory = rawBooks.stream().mapToInt(b -> b.totalCopies).sum();
        int uniqueGenres = genreIndex.getAllGenres().size();
        
        summary.add(createStatCard("Títulos", String.valueOf(totalBooks)));
        summary.add(createStatCard("Inventario Total", String.valueOf(totalInventory)));
        summary.add(createStatCard("Géneros", String.valueOf(uniqueGenres)));
        
        statsPanel.add(summary);
        statsPanel.add(Box.createVerticalStrut(20));
        
        JLabel title = new JLabel(" Visualización de la Matriz Dispersa");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setBorder(BorderFactory.createEmptyBorder(0, 20, 10, 0));
        statsPanel.add(title);

        List<Book> sortedBooks = bst.inOrderTraversal();
        
        for (Book b : sortedBooks) {
            JPanel bookRow = new JPanel(new BorderLayout());
            bookRow.setBackground(Color.WHITE);
            bookRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 20, 5, 20),
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY)
            ));
            bookRow.setMaximumSize(new Dimension(2000, 60));

            JLabel lblTitle = new JLabel(String.format("<html><b>%s</b> <span style='color:gray'>(ID:%d)</span></html>", b.title, b.id));
            lblTitle.setPreferredSize(new Dimension(250, 40));
            bookRow.add(lblTitle, BorderLayout.WEST);

            JPanel boxesPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
            boxesPanel.setBackground(Color.WHITE);

            for (int i = 1; i <= b.totalCopies; i++) {
                boolean isOccupied = inventoryMatrix.isCopyOccupied(b.id, i);
                JLabel box = new JLabel(String.valueOf(i), SwingConstants.CENTER);
                box.setPreferredSize(new Dimension(30, 30));
                box.setOpaque(true);
                
                if (isOccupied) {
                    box.setBackground(new Color(255, 200, 200));
                    box.setBorder(BorderFactory.createLineBorder(Color.RED));
                    box.setToolTipText("Prestado");
                } else {
                    box.setBackground(new Color(200, 255, 200));
                    box.setBorder(BorderFactory.createLineBorder(new Color(0, 150, 0)));
                    box.setToolTipText("Disponible");
                }
                boxesPanel.add(box);
            }
            bookRow.add(boxesPanel, BorderLayout.CENTER);
            statsPanel.add(bookRow);
        }
        
        statsPanel.revalidate();
        statsPanel.repaint();
    }

    private JPanel createStatCard(String title, String value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1));
        JLabel lblVal = new JLabel(value, SwingConstants.CENTER);
        lblVal.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblVal.setForeground(new Color(50, 100, 200));
        JLabel lblTitle = new JLabel(title, SwingConstants.CENTER);
        lblTitle.setForeground(Color.GRAY);
        lblTitle.setBorder(BorderFactory.createEmptyBorder(5, 5, 10, 5));
        p.add(lblVal, BorderLayout.CENTER);
        p.add(lblTitle, BorderLayout.SOUTH);
        return p;
    }

    private void updateGenreCombo() {
        if (genreCombo == null) return;
        String current = (String) genreCombo.getSelectedItem();
        genreCombo.removeAllItems();
        genreCombo.addItem("Todos");
        for (String g : genreIndex.getAllGenres()) {
            genreCombo.addItem(g);
        }
        if (current != null) genreCombo.setSelectedItem(current);
    }

    // --- MANEJADORES DE EVENTOS ---

    private Book getSelectedBook() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un libro de la tabla.");
            return null;
        }
        long id = (long) tableModel.getValueAt(row, 0);
        for (Book b : rawBooks) {
            if (b.id == id) return b;
        }
        return null;
    }

    private void handleBorrow() {
        Book b = getSelectedBook();
        if (b == null) return;

        if (b.availableCopies > 0) {
            for (int i = 1; i <= b.totalCopies; i++) {
                if (!inventoryMatrix.isCopyOccupied(b.id, i)) {
                    inventoryMatrix.borrowCopy(b.id, i);
                    break;
                }
            }
            saveAndRefresh("Copia prestada correctamente.");
        } else {
            JOptionPane.showMessageDialog(this, "No quedan copias disponibles.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleReturn() {
        Book b = getSelectedBook();
        if (b == null) return;

        if (b.availableCopies < b.totalCopies) {
            for (int i = 1; i <= b.totalCopies; i++) {
                if (inventoryMatrix.isCopyOccupied(b.id, i)) {
                    inventoryMatrix.returnCopy(b.id, i);
                    break;
                }
            }
            saveAndRefresh("Copia devuelta correctamente.");
        } else {
            JOptionPane.showMessageDialog(this, "Todas las copias ya están en biblioteca.");
        }
    }

    private void handleDelete() {
        Book b = getSelectedBook();
        if (b == null) return;

        int opt = JOptionPane.showConfirmDialog(this, "¿Estás seguro de eliminar '" + b.title + "'?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (opt == JOptionPane.YES_OPTION) {
            rawBooks.remove(b);
            saveAndRefresh("Libro eliminado del sistema.");
        }
    }

    private void showAddBookDialog() {
        JDialog d = new JDialog(this, "Nuevo Libro", true);
        d.setLayout(new GridLayout(7, 2, 10, 10));
        d.setSize(400, 380);
        d.setLocationRelativeTo(this);

        JTextField txtTitle = new JTextField();
        JTextField txtAuthor = new JTextField();
        JTextField txtYear = new JTextField();
        
        String[] genres = {"Novela", "Ciencia Ficción", "Historia", "Tecnología", "Fantasía", "Terror"};
        JComboBox<String> cmbGenre = new JComboBox<>(genres);
        cmbGenre.setEditable(true);
        
        JTextField txtIsbn = new JTextField();
        JSpinner spinCopies = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));

        d.add(new JLabel("  Título:")); d.add(txtTitle);
        d.add(new JLabel("  Autor:")); d.add(txtAuthor);
        d.add(new JLabel("  Año:")); d.add(txtYear);
        d.add(new JLabel("  Género:")); d.add(cmbGenre);
        d.add(new JLabel("  ISBN:")); d.add(txtIsbn);
        d.add(new JLabel("  Copias Totales:")); d.add(spinCopies);

        JButton btnSave = new JButton("Guardar Libro");
        btnSave.addActionListener(e -> {
            try {
                String t = txtTitle.getText().trim();
                String a = txtAuthor.getText().trim();
                int y = Integer.parseInt(txtYear.getText().trim());
                String g = (String) cmbGenre.getSelectedItem();
                String i = txtIsbn.getText().trim();
                int c = (int) spinCopies.getValue();

                if (t.isEmpty() || a.isEmpty()) throw new Exception("Campos vacíos");

                long id = System.currentTimeMillis();
                Book newBook = new Book(id, t, a, y, g, i, c);
                
                rawBooks.add(newBook);
                saveAndRefresh("Libro guardado con éxito.");
                d.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(d, "Error: Verifique los datos (Año debe ser número).");
            }
        });

        d.add(new JLabel("")); d.add(btnSave);
        d.setVisible(true);
    }

    private void saveAndRefresh(String msg) {
        saveData();
        rebuildStructures();
        refreshTable();
        updateGenreCombo();
        if (msg != null) JOptionPane.showMessageDialog(this, msg);
    }

    private void saveData() {
        try (PrintWriter out = new PrintWriter(new FileWriter(DB_FILE))) {
            out.println(inventoryMatrix.serialize());
            for (Book b : rawBooks) {
                out.println(b.toDataString());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadData() {
        File f = new File(DB_FILE);
        if (!f.exists()) {
            seedData();
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String matrixLine = br.readLine();
            if (matrixLine != null) inventoryMatrix.deserialize(matrixLine);
            
            String line;
            while ((line = br.readLine()) != null) {
                Book b = Book.fromDataString(line);
                if (b != null) rawBooks.add(b);
            }
        } catch (Exception e) {
            seedData();
        }
    }

    private void seedData() {
        rawBooks.add(new Book(1, "Cien Años de Soledad", "García Márquez", 1967, "Realismo Mágico", "978-123", 5));
        rawBooks.add(new Book(2, "1984", "George Orwell", 1949, "Distopía", "978-456", 3));
        rawBooks.add(new Book(3, "Clean Code", "Robert C. Martin", 2008, "Tecnología", "978-789", 2));
    }
}