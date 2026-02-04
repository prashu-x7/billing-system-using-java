package com.nhce.billing;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.ImageIcon;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BillingApp extends JFrame {
    private static final String STORE_NAME = "HORIZON MART OF INDIA";
    private static final String STORE_ADDRESS = "BELLANDUR,MARATHAHALLI,BENGALURU";
    private static final String STORE_CONTACT = "Phone: 9909789803, Email: info@horizonmart.com";
    private static final double GST_RATE = 0.075;
    private static final String UPI_ID = "9032930667@ibl";
    private static final String PAYEE_NAME = "Horizon Mart";

    private final Map<String, Double> itemRates;

    private JTextField searchField;
    private JComboBox<String> itemCombo;
    private JTextField quantityField;
    private JComboBox<String> unitCombo;
    private JTextField rateField;
    private DefaultTableModel createTableModel;
    private JTable createTable;
    private JTextField customerNameField;
    private JTextField customerPhoneField;
    private JTextField customerEmailField;
    private JTextArea previewArea;

    private DefaultListModel<String> billListModel;
    private JList<String> billList;
    private DefaultTableModel editTableModel;
    private JTable editTable;
    private JTextField editNameField;
    private JTextField editPhoneField;
    private JTextField editEmailField;
    private JTextArea editPreviewArea;

    public BillingApp() {
        setTitle("Billing System");
        setSize(1100, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        itemRates = new LinkedHashMap<>();
        initializeItems();

        Font uiFont = new Font("Segoe UI", Font.PLAIN, 13);

        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Create Bill", buildCreatePanel(uiFont));
        tabs.add("Explore/Modify", buildExplorePanel(uiFont));
        add(tabs);

        setVisible(true);
    }

    private JPanel buildCreatePanel(Font uiFont) {
        JPanel root = new JPanel(new BorderLayout());

        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchField = new JTextField(12);
        itemCombo = new JComboBox<>();
        for (String name : itemRates.keySet()) {
            itemCombo.addItem(name);
        }
        quantityField = new JTextField(6);
        unitCombo = new JComboBox<>(new String[]{"kg", "grams", "liter", "milliliters", "pieces"});
        rateField = new JTextField(6);

        JButton addButton = new JButton("Add Item");
        JButton removeButton = new JButton("Remove Selected");
        JButton clearButton = new JButton("Clear Items");

        row1.add(new JLabel("Search:"));
        row1.add(searchField);
        row1.add(new JLabel("Item:"));
        row1.add(itemCombo);
        row1.add(new JLabel("Qty:"));
        row1.add(quantityField);
        row1.add(unitCombo);
        row1.add(new JLabel("Rate:"));
        row1.add(rateField);
        row1.add(addButton);
        row1.add(removeButton);
        row1.add(clearButton);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton previewButton = new JButton("Generate Preview");
        JButton saveButton = new JButton("Save Bill (PDF + Data)");
        JButton payUpiButton = new JButton("Pay by UPI");
        row2.add(previewButton);
        row2.add(saveButton);
        row2.add(payUpiButton);

        controls.add(row1);
        controls.add(row2);
        root.add(controls, BorderLayout.NORTH);

        createTableModel = new DefaultTableModel(new Object[]{"Item Name", "Quantity", "Unit", "Rate", "Amount"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        createTable = new JTable(createTableModel);

        JPanel rightPanel = new JPanel(new BorderLayout());
        JPanel customerPanel = new JPanel(new GridLayout(3, 2, 6, 6));
        customerPanel.setBorder(BorderFactory.createTitledBorder("Customer Details"));
        customerNameField = new JTextField(18);
        customerPhoneField = new JTextField(18);
        customerEmailField = new JTextField(18);
        customerPanel.add(new JLabel("Name"));
        customerPanel.add(customerNameField);
        customerPanel.add(new JLabel("Phone"));
        customerPanel.add(customerPhoneField);
        customerPanel.add(new JLabel("Email"));
        customerPanel.add(customerEmailField);

        previewArea = new JTextArea(18, 32);
        previewArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        previewArea.setEditable(false);

        rightPanel.add(customerPanel, BorderLayout.NORTH);
        rightPanel.add(new JScrollPane(previewArea), BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(createTable), rightPanel);
        splitPane.setResizeWeight(0.65);
        root.add(splitPane, BorderLayout.CENTER);

        applyFont(uiFont, root);

        itemCombo.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                updateRateFromSelection();
            }
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filterItems();
            }

            public void removeUpdate(DocumentEvent e) {
                filterItems();
            }

            public void changedUpdate(DocumentEvent e) {
                filterItems();
            }
        });

        addButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                addItemToCreateTable();
            }
        });

        removeButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int row = createTable.getSelectedRow();
                if (row >= 0) {
                    createTableModel.removeRow(row);
                }
            }
        });

        clearButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                createTableModel.setRowCount(0);
            }
        });

        previewButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                BillData data = collectBillDataFromCreate();
                if (data != null) {
                    previewArea.setText(buildBillText(data));
                }
            }
        });

        saveButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                BillData data = collectBillDataFromCreate();
                if (data == null) {
                    return;
                }
                String baseName = timestampName();
                try {
                    saveBillFiles(baseName, data);
                    refreshBillList();
                    JOptionPane.showMessageDialog(BillingApp.this,
                            "Saved bill: " + baseName + ".pdf", "Saved", JOptionPane.INFORMATION_MESSAGE);
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(BillingApp.this,
                            "Error saving bill: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        payUpiButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                BillData data = collectBillDataFromCreate();
                if (data == null) {
                    return;
                }
                double total = computeGrandTotal(data);
                showUpiQr(total);
            }
        });

        updateRateFromSelection();
        return root;
    }

    private JPanel buildExplorePanel(Font uiFont) {
        JPanel root = new JPanel(new BorderLayout());

        billListModel = new DefaultListModel<>();
        billList = new JList<>(billListModel);
        billList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton refreshButton = new JButton("Refresh");
        JButton openPdfButton = new JButton("Open PDF");
        JButton loadButton = new JButton("Load for Edit");

        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT));
        leftTop.add(refreshButton);
        leftTop.add(openPdfButton);
        leftTop.add(loadButton);

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.add(leftTop, BorderLayout.NORTH);
        leftPanel.add(new JScrollPane(billList), BorderLayout.CENTER);

        editTableModel = new DefaultTableModel(new Object[]{"Item Name", "Quantity", "Unit", "Rate", "Amount"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 1 || column == 2 || column == 3;
            }
        };
        editTable = new JTable(editTableModel);

        editNameField = new JTextField(18);
        editPhoneField = new JTextField(18);
        editEmailField = new JTextField(18);

        JPanel editCustomerPanel = new JPanel(new GridLayout(3, 2, 6, 6));
        editCustomerPanel.setBorder(BorderFactory.createTitledBorder("Edit Customer Details"));
        editCustomerPanel.add(new JLabel("Name"));
        editCustomerPanel.add(editNameField);
        editCustomerPanel.add(new JLabel("Phone"));
        editCustomerPanel.add(editPhoneField);
        editCustomerPanel.add(new JLabel("Email"));
        editCustomerPanel.add(editEmailField);

        editPreviewArea = new JTextArea(14, 32);
        editPreviewArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        editPreviewArea.setEditable(false);

        JButton applyButton = new JButton("Apply Changes");

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.add(editCustomerPanel, BorderLayout.NORTH);
        rightPanel.add(new JScrollPane(editTable), BorderLayout.CENTER);

        JPanel rightBottom = new JPanel(new BorderLayout());
        rightBottom.add(applyButton, BorderLayout.NORTH);
        rightBottom.add(new JScrollPane(editPreviewArea), BorderLayout.CENTER);
        rightPanel.add(rightBottom, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        splitPane.setResizeWeight(0.3);
        root.add(splitPane, BorderLayout.CENTER);

        applyFont(uiFont, root);

        refreshButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                refreshBillList();
            }
        });

        openPdfButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String baseName = billList.getSelectedValue();
                if (baseName == null) {
                    JOptionPane.showMessageDialog(BillingApp.this, "Select a bill first.", "Info",
                            JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                openPdf(baseName);
            }
        });

        loadButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String baseName = billList.getSelectedValue();
                if (baseName == null) {
                    JOptionPane.showMessageDialog(BillingApp.this, "Select a bill first.", "Info",
                            JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                loadBillForEdit(baseName);
            }
        });

        applyButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String baseName = billList.getSelectedValue();
                if (baseName == null) {
                    JOptionPane.showMessageDialog(BillingApp.this, "Select a bill first.", "Info",
                            JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                BillData data = collectBillDataFromEdit();
                if (data == null) {
                    return;
                }
                try {
                    saveBillFiles(baseName, data);
                    editPreviewArea.setText(buildBillText(data));
                    JOptionPane.showMessageDialog(BillingApp.this, "Bill updated.", "Updated",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(BillingApp.this,
                            "Error updating bill: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        refreshBillList();
        return root;
    }

    private void initializeItems() {
        itemRates.put("Milk", 50.0);
        itemRates.put("Bread", 40.0);
        itemRates.put("Eggs (per dozen)", 60.0);
        itemRates.put("Rice", 60.0);
        itemRates.put("Sugar", 45.0);
        itemRates.put("Apples", 150.0);
        itemRates.put("Chicken Breast", 200.0);
        itemRates.put("Tomatoes", 80.0);
        itemRates.put("Orange Juice", 100.0);
        itemRates.put("Cereal", 300.0);
        itemRates.put("Yogurt", 30.0);
        itemRates.put("Butter", 250.0);
        itemRates.put("Cheese", 500.0);
        itemRates.put("Spaghetti", 150.0);
        itemRates.put("Chicken Wings", 220.0);
        itemRates.put("Pasta Sauce", 120.0);
        itemRates.put("Salmon Fillet", 350.0);
        itemRates.put("Beef Steak", 500.0);
        itemRates.put("Olive Oil", 600.0);
        itemRates.put("Salt", 20.0);
        itemRates.put("Flour", 40.0);
        itemRates.put("Almonds", 900.0);
        itemRates.put("Chicken Drumsticks", 250.0);
        itemRates.put("Honey", 400.0);
        itemRates.put("Green Beans", 90.0);
        itemRates.put("Granola Bars", 200.0);
        itemRates.put("Potatoes", 50.0);
        itemRates.put("Pita Bread", 45.0);
        itemRates.put("Spinach", 70.0);
        itemRates.put("Turkey Breast", 300.0);
        itemRates.put("Vanilla Extract", 800.0);
    }

    private void filterItems() {
        String query = searchField.getText().trim().toLowerCase();
        itemCombo.removeAllItems();
        for (String name : itemRates.keySet()) {
            if (query.isEmpty() || name.toLowerCase().contains(query)) {
                itemCombo.addItem(name);
            }
        }
        if (itemCombo.getItemCount() > 0) {
            itemCombo.setSelectedIndex(0);
            updateRateFromSelection();
        } else {
            rateField.setText("");
        }
    }

    private void updateRateFromSelection() {
        String itemName = (String) itemCombo.getSelectedItem();
        if (itemName == null) {
            rateField.setText("");
            return;
        }
        Double rate = itemRates.get(itemName);
        if (rate != null) {
            rateField.setText(String.format("%.2f", rate));
        }
    }

    private void addItemToCreateTable() {
        try {
            String itemName = (String) itemCombo.getSelectedItem();
            if (itemName == null) {
                return;
            }
            double quantity = Double.parseDouble(quantityField.getText());
            String unit = (String) unitCombo.getSelectedItem();
            double rate = Double.parseDouble(rateField.getText());
            double amount = calculateAmount(quantity, rate, unit);

            createTableModel.addRow(new Object[]{itemName, quantity, unit, rate, amount});
            quantityField.setText("");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter valid numbers for quantity and rate.", "Input Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private double calculateAmount(double quantity, double rate, String unit) {
        if ("grams".equals(unit) || "milliliters".equals(unit)) {
            return (quantity / 1000.0) * rate;
        }
        return quantity * rate;
    }

    private BillData collectBillDataFromCreate() {
        if (createTableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Add at least one item.", "Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        BillData data = new BillData();
        data.customerName = customerNameField.getText().trim();
        data.customerPhone = customerPhoneField.getText().trim();
        data.customerEmail = customerEmailField.getText().trim();
        for (int i = 0; i < createTableModel.getRowCount(); i++) {
            BillItem item = new BillItem();
            item.name = createTableModel.getValueAt(i, 0).toString();
            item.quantity = Double.parseDouble(createTableModel.getValueAt(i, 1).toString());
            item.unit = createTableModel.getValueAt(i, 2).toString();
            item.rate = Double.parseDouble(createTableModel.getValueAt(i, 3).toString());
            data.items.add(item);
        }
        return data;
    }

    private BillData collectBillDataFromEdit() {
        if (editTableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No items to save.", "Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        BillData data = new BillData();
        data.customerName = editNameField.getText().trim();
        data.customerPhone = editPhoneField.getText().trim();
        data.customerEmail = editEmailField.getText().trim();
        for (int i = 0; i < editTableModel.getRowCount(); i++) {
            BillItem item = new BillItem();
            item.name = editTableModel.getValueAt(i, 0).toString();
            item.quantity = Double.parseDouble(editTableModel.getValueAt(i, 1).toString());
            item.unit = editTableModel.getValueAt(i, 2).toString();
            item.rate = Double.parseDouble(editTableModel.getValueAt(i, 3).toString());
            data.items.add(item);
        }
        return data;
    }

    private String buildBillText(BillData data) {
        StringBuilder bill = new StringBuilder();
        bill.append(STORE_NAME).append("\n");
        bill.append(STORE_ADDRESS).append("\n");
        bill.append(STORE_CONTACT).append("\n\n");
        bill.append("Customer Name: ").append(data.customerName).append("\n");
        bill.append("Phone Number: ").append(data.customerPhone).append("\n");
        bill.append("Email: ").append(data.customerEmail).append("\n\n");
        bill.append("Bill\n\n");
        bill.append(String.format("%-30s %-12s %-12s %-12s %-12s %-12s\n",
                "Item Name", "Qty", "Unit", "Rate", "SGST", "CGST"));

        double totalAmount = 0.0;
        for (BillItem item : data.items) {
            double amount = calculateAmount(item.quantity, item.rate, item.unit);
            double sgst = amount * GST_RATE;
            double cgst = amount * GST_RATE;
            totalAmount += amount;
            bill.append(String.format("%-30s %-12s %-12s %-12s %-12s %-12s\n",
                    item.name,
                    formatNumber(item.quantity),
                    item.unit,
                    formatNumber(item.rate),
                    formatNumber(sgst),
                    formatNumber(cgst)));
        }

        double totalSGST = totalAmount * GST_RATE;
        double totalCGST = totalAmount * GST_RATE;
        double grandTotal = totalAmount + totalSGST + totalCGST;

        bill.append(String.format("\n%-30s %s\n", "Total Amount", formatNumber(totalAmount)));
        bill.append(String.format("%-30s %s\n", "SGST (7.5%)", formatNumber(totalSGST)));
        bill.append(String.format("%-30s %s\n", "CGST (7.5%)", formatNumber(totalCGST)));
        bill.append(String.format("%-30s %s\n", "Grand Total", formatNumber(grandTotal)));

        return bill.toString();
    }

    private double computeGrandTotal(BillData data) {
        double totalAmount = 0.0;
        for (BillItem item : data.items) {
            totalAmount += calculateAmount(item.quantity, item.rate, item.unit);
        }
        double totalSGST = totalAmount * GST_RATE;
        double totalCGST = totalAmount * GST_RATE;
        return totalAmount + totalSGST + totalCGST;
    }

    private void showUpiQr(double amount) {
        try {
            String upiUri = buildUpiUri(amount);
            BufferedImage image = generateQrImage(upiUri, 280);
            ImageIcon icon = new ImageIcon(image);
            String message = "UPI ID: " + UPI_ID + "\nAmount: " + formatNumber(amount);
            JOptionPane.showMessageDialog(this, message, "Scan to Pay", JOptionPane.INFORMATION_MESSAGE, icon);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error generating QR: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private String buildUpiUri(double amount) throws Exception {
        String encodedName = URLEncoder.encode(PAYEE_NAME, "UTF-8");
        String encodedNote = URLEncoder.encode("Bill Payment", "UTF-8");
        return "upi://pay?pa=" + UPI_ID + "&pn=" + encodedName + "&am=" + formatNumber(amount) + "&cu=INR&tn=" + encodedNote;
    }

    private BufferedImage generateQrImage(String text, int size) {
        QrCode qr = QrCode.encodeText(text, QrCode.Ecc.MEDIUM);
        int scale = Math.max(1, size / qr.size);
        int border = 2;
        int imgSize = (qr.size + border * 2) * scale;
        BufferedImage image = new BufferedImage(imgSize, imgSize, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < imgSize; y++) {
            for (int x = 0; x < imgSize; x++) {
                int qrX = x / scale - border;
                int qrY = y / scale - border;
                boolean dark = qrX >= 0 && qrX < qr.size && qrY >= 0 && qrY < qr.size && qr.getModule(qrX, qrY);
                image.setRGB(x, y, dark ? 0x000000 : 0xFFFFFF);
            }
        }
        return image;
    }

    private String formatNumber(double value) {
        return String.format("%.2f", value);
    }

    private String timestampName() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
    }

    private Path billsDir() throws IOException {
        Path dir = Paths.get(System.getProperty("user.dir"), "out", "bills");
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        return dir;
    }

    private void saveBillFiles(String baseName, BillData data) throws IOException {
        Path dir = billsDir();
        Path pdfPath = dir.resolve(baseName + ".pdf");
        Path dataPath = dir.resolve(baseName + ".bill.txt");

        writeSimplePdf(pdfPath, buildBillText(data));
        writeBillData(dataPath, data);
    }

    private void writeBillData(Path path, BillData data) throws IOException {
        try (FileWriter writer = new FileWriter(path.toFile())) {
            writer.write("customerName=" + data.customerName + "\n");
            writer.write("customerPhone=" + data.customerPhone + "\n");
            writer.write("customerEmail=" + data.customerEmail + "\n");
            writer.write("items:\n");
            for (BillItem item : data.items) {
                writer.write(item.name + "|" + item.quantity + "|" + item.unit + "|" + item.rate + "\n");
            }
        }
    }

    private BillData readBillData(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        BillData data = new BillData();
        boolean inItems = false;
        for (String line : lines) {
            if (line.trim().isEmpty()) {
                continue;
            }
            if (line.startsWith("items:")) {
                inItems = true;
                continue;
            }
            if (!inItems) {
                String[] parts = line.split("=", 2);
                if (parts.length == 2) {
                    if ("customerName".equals(parts[0])) {
                        data.customerName = parts[1];
                    } else if ("customerPhone".equals(parts[0])) {
                        data.customerPhone = parts[1];
                    } else if ("customerEmail".equals(parts[0])) {
                        data.customerEmail = parts[1];
                    }
                }
            } else {
                String[] parts = line.split("\\|", 4);
                if (parts.length == 4) {
                    BillItem item = new BillItem();
                    item.name = parts[0];
                    item.quantity = Double.parseDouble(parts[1]);
                    item.unit = parts[2];
                    item.rate = Double.parseDouble(parts[3]);
                    data.items.add(item);
                }
            }
        }
        return data;
    }

    private void loadBillForEdit(String baseName) {
        try {
            Path dataPath = billsDir().resolve(baseName + ".bill.txt");
            if (!Files.exists(dataPath)) {
                JOptionPane.showMessageDialog(this, "Data file not found for: " + baseName, "Missing",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            BillData data = readBillData(dataPath);
            editNameField.setText(data.customerName);
            editPhoneField.setText(data.customerPhone);
            editEmailField.setText(data.customerEmail);
            editTableModel.setRowCount(0);
            for (BillItem item : data.items) {
                double amount = calculateAmount(item.quantity, item.rate, item.unit);
                editTableModel.addRow(new Object[]{item.name, item.quantity, item.unit, item.rate, amount});
            }
            editPreviewArea.setText(buildBillText(data));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error loading bill: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openPdf(String baseName) {
        try {
            Path pdfPath = billsDir().resolve(baseName + ".pdf");
            if (!Files.exists(pdfPath)) {
                JOptionPane.showMessageDialog(this, "PDF not found.", "Missing",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(pdfPath.toFile());
            } else {
                JOptionPane.showMessageDialog(this, "Desktop open not supported.", "Info",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error opening PDF: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshBillList() {
        billListModel.clear();
        try {
            Path dir = billsDir();
            Files.list(dir)
                    .filter(p -> p.getFileName().toString().endsWith(".bill.txt"))
                    .map(p -> p.getFileName().toString().replace(".bill.txt", ""))
                    .sorted()
                    .forEach(billListModel::addElement);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error reading bills: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void writeSimplePdf(Path filePath, String text) throws IOException {
        String[] lines = text.split("\\r?\\n");
        StringBuilder content = new StringBuilder();
        content.append("BT\n");
        content.append("/F1 10 Tf\n");
        content.append("50 760 Td\n");
        content.append("12 TL\n");
        for (String line : lines) {
            content.append("(").append(escapePdfText(line)).append(") Tj\n");
            content.append("T*\n");
        }
        content.append("ET\n");

        byte[] contentBytes = content.toString().getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        writePdfLine(out, "%PDF-1.4");
        long[] offsets = new long[6];

        offsets[1] = out.size();
        writePdfLine(out, "1 0 obj");
        writePdfLine(out, "<< /Type /Catalog /Pages 2 0 R >>");
        writePdfLine(out, "endobj");

        offsets[2] = out.size();
        writePdfLine(out, "2 0 obj");
        writePdfLine(out, "<< /Type /Pages /Kids [3 0 R] /Count 1 >>");
        writePdfLine(out, "endobj");

        offsets[3] = out.size();
        writePdfLine(out, "3 0 obj");
        writePdfLine(out, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R " +
                "/Resources << /Font << /F1 5 0 R >> >> >>");
        writePdfLine(out, "endobj");

        offsets[4] = out.size();
        writePdfLine(out, "4 0 obj");
        writePdfLine(out, "<< /Length " + contentBytes.length + " >>");
        writePdfLine(out, "stream");
        out.write(contentBytes);
        writePdfLine(out, "");
        writePdfLine(out, "endstream");
        writePdfLine(out, "endobj");

        offsets[5] = out.size();
        writePdfLine(out, "5 0 obj");
        writePdfLine(out, "<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>");
        writePdfLine(out, "endobj");

        long xrefStart = out.size();
        writePdfLine(out, "xref");
        writePdfLine(out, "0 6");
        writePdfLine(out, "0000000000 65535 f ");
        for (int i = 1; i <= 5; i++) {
            writePdfLine(out, String.format("%010d 00000 n ", offsets[i]));
        }

        writePdfLine(out, "trailer");
        writePdfLine(out, "<< /Size 6 /Root 1 0 R >>");
        writePdfLine(out, "startxref");
        writePdfLine(out, String.valueOf(xrefStart));
        writePdfLine(out, "%%EOF");

        try (FileOutputStream fos = new FileOutputStream(filePath.toFile())) {
            out.writeTo(fos);
        }
    }

    private void writePdfLine(ByteArrayOutputStream out, String line) throws IOException {
        out.write((line + "\n").getBytes(StandardCharsets.ISO_8859_1));
    }

    private String escapePdfText(String text) {
        return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private void applyFont(Font font, JPanel panel) {
        panel.setFont(font);
        for (int i = 0; i < panel.getComponentCount(); i++) {
            panel.getComponent(i).setFont(font);
            if (panel.getComponent(i) instanceof JPanel) {
                applyFont(font, (JPanel) panel.getComponent(i));
            }
        }
    }

    private static class BillItem {
        String name;
        double quantity;
        String unit;
        double rate;
    }

    private static class BillData {
        String customerName = "";
        String customerPhone = "";
        String customerEmail = "";
        List<BillItem> items = new ArrayList<>();
    }

    /*
     * Minimal QR Code generator (public domain) adapted from Nayuki.
     * Source: https://www.nayuki.io/page/qr-code-generator-library
     */
    private static final class QrCode {
        public final int size;
        private final boolean[][] modules;

        public enum Ecc {
            LOW(1), MEDIUM(0), QUARTILE(3), HIGH(2);
            final int formatBits;
            Ecc(int fb) { this.formatBits = fb; }
        }

        public static QrCode encodeText(String text, Ecc ecl) {
            byte[] data = text.getBytes(StandardCharsets.UTF_8);
            return encodeBinary(data, ecl);
        }

        public static QrCode encodeBinary(byte[] data, Ecc ecl) {
            QrSegment seg = QrSegment.makeBytes(data);
            return encodeSegments(new QrSegment[]{seg}, ecl);
        }

        public static QrCode encodeSegments(QrSegment[] segs, Ecc ecl) {
            int version = 1;
            int dataUsedBits = QrSegment.getTotalBits(segs, version);
            int dataCapacityBits = getNumDataCodewords(version, ecl) * 8;
            while (dataUsedBits > dataCapacityBits) {
                version++;
                dataUsedBits = QrSegment.getTotalBits(segs, version);
                dataCapacityBits = getNumDataCodewords(version, ecl) * 8;
            }

            BitBuffer bb = new BitBuffer();
            for (QrSegment seg : segs) {
                bb.appendBits(seg.mode.modeBits, 4);
                bb.appendBits(seg.numChars, seg.mode.numCharCountBits(version));
                bb.appendData(seg.data);
            }
            bb.appendBits(0, Math.min(4, dataCapacityBits - bb.bitLength()));
            while (bb.bitLength() % 8 != 0) {
                bb.appendBits(0, 1);
            }
            for (int pad = 0; bb.bitLength() < dataCapacityBits; pad ^= 0xEC ^ 0x11) {
                bb.appendBits(pad == 0 ? 0xEC : 0x11, 8);
            }

            byte[] dataCodewords = bb.toBytes();
            byte[] finalCodewords = addEccAndInterleave(dataCodewords, version, ecl);

            QrCode qr = new QrCode(version);
            qr.drawFunctionPatterns();
            qr.drawCodewords(finalCodewords);
            qr.applyMask(0);
            qr.drawFormatBits(ecl, 0);
            return qr;
        }

        private QrCode(int version) {
            size = version * 4 + 17;
            modules = new boolean[size][size];
        }

        public boolean getModule(int x, int y) {
            return modules[y][x];
        }

        private void drawFunctionPatterns() {
            drawFinderPattern(3, 3);
            drawFinderPattern(size - 4, 3);
            drawFinderPattern(3, size - 4);
            drawTimingPatterns();
            drawDarkModule();
        }

        private void drawFinderPattern(int x, int y) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dx = -4; dx <= 4; dx++) {
                    int xx = x + dx;
                    int yy = y + dy;
                    if (0 <= xx && xx < size && 0 <= yy && yy < size) {
                        int dist = Math.max(Math.abs(dx), Math.abs(dy));
                        modules[yy][xx] = dist != 2 && dist != 4;
                    }
                }
            }
        }

        private void drawTimingPatterns() {
            for (int i = 8; i < size - 8; i++) {
                boolean color = (i % 2 == 0);
                modules[6][i] = color;
                modules[i][6] = color;
            }
        }

        private void drawDarkModule() {
            modules[size - 8][8] = true;
        }

        private void drawCodewords(byte[] data) {
            int i = 0;
            int direction = -1;
            int x = size - 1;
            int y = size - 1;
            while (x > 0) {
                if (x == 6) x--;
                while (0 <= y && y < size) {
                    for (int dx = 0; dx < 2; dx++) {
                        int xx = x - dx;
                        if (!isFunctionModule(xx, y)) {
                            boolean bit = false;
                            if (i < data.length * 8) {
                                bit = ((data[i >>> 3] >>> (7 - (i & 7))) & 1) != 0;
                            }
                            modules[y][xx] = bit;
                            i++;
                        }
                    }
                    y += direction;
                }
                direction = -direction;
                y += direction;
                x -= 2;
            }
        }

        private boolean isFunctionModule(int x, int y) {
            if (x < 9 && y < 9) return true;
            if (x >= size - 8 && y < 9) return true;
            if (x < 9 && y >= size - 8) return true;
            if (x == 6 || y == 6) return true;
            if (x == 8 && y == size - 8) return true;
            return false;
        }

        private void applyMask(int mask) {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    if (!isFunctionModule(x, y)) {
                        boolean invert = false;
                        switch (mask) {
                            case 0: invert = (x + y) % 2 == 0; break;
                            case 1: invert = y % 2 == 0; break;
                            case 2: invert = x % 3 == 0; break;
                            case 3: invert = (x + y) % 3 == 0; break;
                            default: invert = false;
                        }
                        if (invert) modules[y][x] = !modules[y][x];
                    }
                }
            }
        }

        private void drawFormatBits(Ecc ecl, int mask) {
            int format = getFormatBits(ecl, mask);
            for (int i = 0; i <= 5; i++) modules[8][i] = ((format >>> i) & 1) != 0;
            modules[8][7] = ((format >>> 6) & 1) != 0;
            modules[8][8] = ((format >>> 7) & 1) != 0;
            modules[7][8] = ((format >>> 8) & 1) != 0;
            for (int i = 9; i < 15; i++) modules[14 - i][8] = ((format >>> i) & 1) != 0;

            for (int i = 0; i < 8; i++) modules[size - 1 - i][8] = ((format >>> i) & 1) != 0;
            for (int i = 8; i < 15; i++) modules[8][size - 15 + i] = ((format >>> i) & 1) != 0;
            modules[8][size - 8] = true;
        }

        private static int getFormatBits(Ecc ecl, int mask) {
            int data = (ecl.formatBits << 3) | mask;
            int rem = data;
            for (int i = 0; i < 10; i++) rem = (rem << 1) ^ (((rem >>> 9) & 1) != 0 ? 0x537 : 0);
            int bits = ((data << 10) | rem) ^ 0x5412;
            return bits;
        }

        private static int getNumDataCodewords(int ver, Ecc ecl) {
            int[] data = {
                    19,16,13,9, 34,28,22,16, 55,44,34,26, 80,64,48,36,
                    108,86,62,46, 136,108,76,60, 156,124,88,66, 194,154,110,86,
                    232,182,132,100, 274,216,154,122
            };
            int idx = (ver - 1) * 4 + (ecl == Ecc.LOW ? 0 : ecl == Ecc.MEDIUM ? 1 : ecl == Ecc.QUARTILE ? 2 : 3);
            return data[idx];
        }

        private static byte[] addEccAndInterleave(byte[] data, int ver, Ecc ecl) {
            int numDataCodewords = getNumDataCodewords(ver, ecl);
            int numEccCodewords = getNumEccCodewords(ver, ecl);
            byte[] ecc = ReedSolomon.computeRemainder(data, numEccCodewords);
            byte[] result = new byte[numDataCodewords + numEccCodewords];
            System.arraycopy(data, 0, result, 0, data.length);
            System.arraycopy(ecc, 0, result, data.length, ecc.length);
            return result;
        }

        private static int getNumEccCodewords(int ver, Ecc ecl) {
            int[] ecc = {
                    7,10,13,17, 10,16,22,28, 15,26,36,44, 20,36,52,64,
                    26,48,72,88, 36,64,96,112, 40,72,108,130, 48,88,132,156,
                    60,110,160,192, 72,130,192,224
            };
            int idx = (ver - 1) * 4 + (ecl == Ecc.LOW ? 0 : ecl == Ecc.MEDIUM ? 1 : ecl == Ecc.QUARTILE ? 2 : 3);
            return ecc[idx];
        }
    }

    private static final class QrSegment {
        final Mode mode;
        final int numChars;
        final BitBuffer data;

        private QrSegment(Mode md, int numChars, BitBuffer data) {
            this.mode = md;
            this.numChars = numChars;
            this.data = data;
        }

        public static QrSegment makeBytes(byte[] data) {
            BitBuffer bb = new BitBuffer();
            for (byte b : data) {
                bb.appendBits(b & 0xFF, 8);
            }
            return new QrSegment(Mode.BYTE, data.length, bb);
        }

        public static int getTotalBits(QrSegment[] segs, int version) {
            int result = 0;
            for (QrSegment seg : segs) {
                int ccbits = seg.mode.numCharCountBits(version);
                if (seg.numChars >= (1 << ccbits)) return Integer.MAX_VALUE;
                result += 4 + ccbits + seg.data.bitLength();
            }
            return result;
        }

        enum Mode {
            BYTE(0x4, 8, 16, 16);
            final int modeBits;
            final int[] numCharCountBits;
            Mode(int modeBits, int ccbits1, int ccbits2, int ccbits3) {
                this.modeBits = modeBits;
                this.numCharCountBits = new int[]{ccbits1, ccbits2, ccbits3};
            }
            int numCharCountBits(int ver) {
                return numCharCountBits[ver <= 9 ? 0 : ver <= 26 ? 1 : 2];
            }
        }
    }

    private static final class BitBuffer {
        private final List<Byte> data = new ArrayList<>();
        private int bitLength = 0;

        int bitLength() { return bitLength; }

        void appendBits(int val, int len) {
            if (len < 0 || len > 31) throw new IllegalArgumentException();
            for (int i = len - 1; i >= 0; i--) {
                appendBit(((val >>> i) & 1) != 0);
            }
        }

        void appendData(BitBuffer bb) {
            for (int i = 0; i < bb.bitLength; i++) {
                int b = (bb.data.get(i >>> 3) >>> (7 - (i & 7))) & 1;
                appendBit(b != 0);
            }
        }

        private void appendBit(boolean bit) {
            if (bitLength % 8 == 0) data.add((byte) 0);
            int index = bitLength >>> 3;
            int bitIndex = 7 - (bitLength & 7);
            data.set(index, (byte) (data.get(index) | ((bit ? 1 : 0) << bitIndex)));
            bitLength++;
        }

        byte[] toBytes() {
            byte[] result = new byte[data.size()];
            for (int i = 0; i < data.size(); i++) result[i] = data.get(i);
            return result;
        }
    }

    private static final class ReedSolomon {
        static byte[] computeRemainder(byte[] data, int degree) {
            int[] res = new int[degree];
            for (byte b : data) {
                int factor = (b ^ res[0]) & 0xFF;
                System.arraycopy(res, 1, res, 0, degree - 1);
                res[degree - 1] = 0;
                for (int i = 0; i < degree; i++) {
                    res[i] ^= multiply(GENERATOR[degree][i], factor);
                }
            }
            byte[] result = new byte[degree];
            for (int i = 0; i < degree; i++) result[i] = (byte) res[i];
            return result;
        }

        private static int multiply(int x, int y) {
            int z = 0;
            for (int i = 7; i >= 0; i--) {
                z = (z << 1) ^ ((z >>> 7) * 0x11D);
                if (((y >>> i) & 1) != 0) z ^= x;
            }
            return z;
        }

        private static final int[][] GENERATOR = new int[69][];
        static {
            GENERATOR[0] = new int[]{};
            GENERATOR[1] = new int[]{1};
            for (int degree = 2; degree < GENERATOR.length; degree++) {
                int[] prev = GENERATOR[degree - 1];
                int[] next = new int[degree];
                next[0] = 1;
                for (int i = 0; i < prev.length; i++) {
                    next[i + 1] = prev[i];
                }
                int root = 1;
                for (int i = 0; i < degree - 1; i++) root = multiply(root, 2);
                for (int i = 0; i < prev.length; i++) {
                    next[i] ^= multiply(prev[i], root);
                }
                GENERATOR[degree] = next;
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new BillingApp();
            }
        });
    }
}
