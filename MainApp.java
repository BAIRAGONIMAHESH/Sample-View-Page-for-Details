package loginapp;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;

public class MainApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainApp().showMainMenu());
    }

    public Connection getConnection() throws SQLException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(
          "jdbc:mysql://localhost:3306/TASK8", "root", ""
        );
    }

    public void showMainMenu() {
        JFrame frame = new JFrame("Pharmacy Management Dashboard");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(450, 300);
        frame.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(4, 1, 15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JButton buyersBtn = new JButton("👤 View Buyers");
        JButton productsBtn = new JButton("📦 View Products");
        JButton transactionsBtn = new JButton("💳 View Transactions");
        JButton exitBtn = new JButton("🚪 Exit");

        buyersBtn.addActionListener(e -> showBuyersTable());
        productsBtn.addActionListener(e -> showProductsTable());
        transactionsBtn.addActionListener(e -> showTransactionsTable());
        exitBtn.addActionListener(e -> System.exit(0));

        panel.add(buyersBtn);
        panel.add(productsBtn);
        panel.add(transactionsBtn);
        panel.add(exitBtn);

        frame.add(panel);
        frame.setVisible(true);
    }

    public void showBuyersTable() {
        JFrame frame = new JFrame("Buyers");
        DefaultTableModel model = new DefaultTableModel(new Object[]{"Name","Email","Phone","Address"}, 0);
        JTable table = new JTable(model);

        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT name,email,phone,address FROM buyers")) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("phone"),
                    rs.getString("address")
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        TableRowSorter<TableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        JTextField searchField = new JTextField(20);
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { search(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { search(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { search(); }
            private void search() {
                String t = searchField.getText();
                sorter.setRowFilter(RowFilter.regexFilter("(?i)" + t));
            }
        });

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(searchField, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.add(panel);
        frame.setSize(800, 400);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public void showProductsTable() {
        JFrame frame = new JFrame("Products");
        DefaultTableModel model = new DefaultTableModel(
          new Object[]{"Product Name","Category","Price","Stock","Description"}, 0
        );
        JTable table = new JTable(model);

        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT name,category,unit_price,stock,description FROM products")) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("name"),
                    rs.getString("category"),
                    rs.getDouble("unit_price"),
                    rs.getInt("stock"),
                    rs.getString("description")
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object val, boolean isSelected,
                                                           boolean hasFocus, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, val, isSelected, hasFocus, r, c);
                if (!isSelected && c == 3) {
                    int stk = Integer.parseInt(t.getValueAt(r, c).toString());
                    if (stk > 50) comp.setBackground(Color.GREEN);
                    else if (stk > 0) comp.setBackground(Color.YELLOW);
                    else comp.setBackground(Color.RED);
                } else {
                    comp.setBackground(isSelected ? t.getSelectionBackground() : Color.WHITE);
                }
                comp.setForeground(isSelected ? t.getSelectionForeground() : Color.BLACK);
                return comp;
            }
        });

        frame.add(new JScrollPane(table));
        frame.setSize(900, 500);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public void showTransactionsTable() {
        JFrame frame = new JFrame("Transactions");
        DefaultTableModel model = new DefaultTableModel(
          new Object[]{"Txn ID","Buyer","Date","Payment Method","Qty","Total Amount"}, 0
        );
        JTable table = new JTable(model);

        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("""
                SELECT t.id, b.name, t.date, t.payment_method, SUM(ti.quantity) AS qty, t.total
                FROM transactions t
                JOIN buyers b ON t.buyer_id = b.id
                JOIN transaction_items ti ON ti.transaction_id = t.id
                GROUP BY t.id, b.name, t.date, t.payment_method, t.total
            """)) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getDate("date"),
                    rs.getString("payment_method"),
                    rs.getInt("qty"),
                    rs.getDouble("total")
                });
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        JButton exportBtn = new JButton("Export to CSV");
        exportBtn.addActionListener(e -> exportTableToCSV(table, "transactions.csv"));

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(exportBtn, BorderLayout.SOUTH);

        frame.add(panel);
        frame.setSize(1000, 500);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public void exportTableToCSV(JTable table, String filePath) {
        try (FileWriter fw = new FileWriter(filePath)) {
            for (int c = 0; c < table.getColumnCount(); c++) {
                fw.write("\"" + table.getColumnName(c).replace("\"", "\"\"") + "\"");
                if (c < table.getColumnCount() - 1) fw.write(",");
            }
            fw.write("\n");
            for (int r = 0; r < table.getRowCount(); r++) {
                for (int c = 0; c < table.getColumnCount(); c++) {
                    String val = table.getValueAt(r, c).toString().replace("\"", "\"\"");
                    fw.write("\"" + val + "\"");
                    if (c < table.getColumnCount() - 1) fw.write(",");
                }
                fw.write("\n");
            }
            JOptionPane.showMessageDialog(null, "Exported to " + filePath);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
