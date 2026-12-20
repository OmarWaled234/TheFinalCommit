package linetracker;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class TrackerWindow extends JFrame {
    private static final Map<MappingType, Color> COLORS = new EnumMap<>(Map.of(
            MappingType.UNCHANGED, Color.WHITE,
            MappingType.MOVED, new Color(0xDCEBFF),
            MappingType.MODIFIED, new Color(0xFFF4CC),
            MappingType.SPLIT, new Color(0xEADCFF),
            MappingType.DELETED, new Color(0xFFDCDC),
            MappingType.ADDED, new Color(0xDCFFDC)));

    private final JTextField oldField = new JTextField(40);
    private final JTextField newField = new JTextField(40);
    private final JCheckBox ignoreCase = new JCheckBox("Ignore case");
    private final JButton saveButton = new JButton("Save results...");
    private final JLabel summary = new JLabel("Pick two files and press Run.");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] {"Old #", "Old line", "New #", "New line", "Type"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JFileChooser chooser = new JFileChooser(new File("."));
    private List<LineMapping> mappings = new ArrayList<>();

    public static void open() {
        SwingUtilities.invokeLater(() -> new TrackerWindow().setVisible(true));
    }

    public TrackerWindow() {
        super("Line Tracker");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(buildInputs(), BorderLayout.NORTH);
        add(new JScrollPane(buildTable()), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        setSize(1000, 650);
        setLocationRelativeTo(null);
    }

    private JPanel buildInputs() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.fill = GridBagConstraints.HORIZONTAL;

        addFileRow(panel, c, 0, "Old file:", oldField);
        addFileRow(panel, c, 1, "New file:", newField);

        JButton run = new JButton("Run");
        run.addActionListener(e -> runTracker());
        saveButton.setEnabled(false);
        saveButton.addActionListener(e -> saveResults());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(ignoreCase);
        buttons.add(run);
        buttons.add(saveButton);
        c.gridx = 1;
        c.gridy = 2;
        panel.add(buttons, c);
        return panel;
    }

    private void addFileRow(JPanel panel, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(field, c);
        JButton browse = new JButton("Browse...");
        browse.addActionListener(e -> {
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                field.setText(chooser.getSelectedFile().getPath());
            }
        });
        c.gridx = 2;
        c.weightx = 0;
        panel.add(browse, c);
    }

    private JTable buildTable() {
        JTable table = new JTable(model);
        table.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        table.setRowHeight(20);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(2).setMaxWidth(80);
        table.getColumnModel().getColumn(4).setMaxWidth(100);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                Component cell = super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                if (!selected) {
                    cell.setBackground(COLORS.get(mappings.get(row).type));
                }
                return cell;
            }
        });
        return table;
    }

    private JPanel buildFooter() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.add(summary);
        return panel;
    }

    private void runTracker() {
        String oldPath = oldField.getText().trim();
        String newPath = newField.getText().trim();
        if (oldPath.isEmpty() || newPath.isEmpty()) {
            showError("Please choose both an old file and a new file.");
            return;
        }

        FileLoader.ignoreCase = ignoreCase.isSelected();
        List<Line> oldLines;
        List<Line> newLines;
        try {
            oldLines = FileLoader.load(oldPath);
            newLines = FileLoader.load(newPath);
            mappings = new LineTracker().track(oldLines, newLines);
        } catch (IOException e) {
            showError(e.getMessage());
            return;
        } catch (RuntimeException e) {
            showError("Matching failed: " + e);
            return;
        }

        model.setRowCount(0);
        Map<MappingType, Integer> counts = new EnumMap<>(MappingType.class);
        for (LineMapping m : mappings) {
            String oldNum = m.oldLine == 0 ? "-" : String.valueOf(m.oldLine);
            String oldText = m.oldLine == 0 ? "" : oldLines.get(m.oldLine - 1).text;
            List<String> nums = new ArrayList<>();
            List<String> texts = new ArrayList<>();
            for (int n : m.newLines) {
                nums.add(String.valueOf(n));
                texts.add(newLines.get(n - 1).text.trim());
            }
            String newNum = nums.isEmpty() ? "-1" : String.join(",", nums);
            model.addRow(new Object[] {oldNum, oldText, newNum, String.join(" | ", texts), m.type});
            counts.merge(m.type, 1, Integer::sum);
        }
        summary.setText(oldLines.size() + " old lines, " + newLines.size() + " new lines   " + counts);
        saveButton.setEnabled(true);
    }

    private void saveResults() {
        chooser.setSelectedFile(new File("mappings.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            MappingExporter.save(mappings, chooser.getSelectedFile().getPath());
            summary.setText("Saved to " + chooser.getSelectedFile().getPath());
        } catch (IOException e) {
            showError("Could not save: " + e.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Line Tracker", JOptionPane.ERROR_MESSAGE);
    }
}
