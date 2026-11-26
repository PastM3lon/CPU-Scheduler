import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Swing user interface for the CPU Scheduling assignment.
 * Uses the existing SJFScheduler, ACSScheduler and Process classes without
 * changing their scheduling logic.
 */
public class SchedulerGUI extends JFrame {
    private static final Color NAVY = new Color(24, 39, 75);
    private static final Color BLUE = new Color(45, 105, 190);
    private static final Color GREEN = new Color(28, 145, 105);
    private static final Color BG = new Color(245, 247, 251);
    private static final Color TEXT = new Color(38, 48, 66);
    private static final Color MUTED = new Color(108, 119, 139);

    private final ProcessTableModel processModel = new ProcessTableModel();
    private final JTable processTable = new JTable(processModel);
    private final JComboBox<String> algorithmBox = new JComboBox<>(new String[]{
            "Both algorithms", "Preemptive SJF", "Adaptive Container Scheduler (ACS)"
    });
    private final JComboBox<String> presetBox = new JComboBox<>(new String[]{
            "Custom input", "Test Case 1", "Test Case 2", "Test Case 3", "Test Case 4"
    });
    private final JSpinner quantumSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 1000, 1));
    private final JSpinner contextSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 1000, 1));
    private final JButton runButton = new JButton("Run simulation");
    private final JButton exportButton = new JButton("Export results");
    private final JLabel statusLabel = new JLabel("Ready — add processes or load a sample test case.");
    private final JTabbedPane resultsTabs = new JTabbedPane();
    private JPanel resultsCards;
    private final ResultPanel sjfPanel = new ResultPanel("SJF");
    private final ResultPanel acsPanel = new ResultPanel("ACS");
    private String lastExportText = "";

    public SchedulerGUI() {
        super("CPU Scheduling Simulator | CS241");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1050, 720));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(0, 0));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildMainContent(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        resultsTabs.addTab("Preemptive SJF", sjfPanel);
        resultsTabs.addTab("ACS", acsPanel);
        resultsTabs.setVisible(false);
        // Start with the assignment's first sample test case.
        processModel.addRow(new Object[]{"P1", 0, 4, 2});
        processModel.addRow(new Object[]{"P2", 1, 7, 3});
        processModel.addRow(new Object[]{"P3", 3, 2, 1});
        styleButton(runButton, BLUE, Color.WHITE);
        styleButton(exportButton, new Color(231, 237, 247), NAVY);
        exportButton.setEnabled(false);
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 8));
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(18, 24, 18, 24));

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("CPU Scheduling Simulator");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JLabel subtitle = new JLabel("Preemptive SJF  •  Adaptive Container Scheduler  •  Performance Metrics");
        subtitle.setForeground(new Color(205, 216, 235));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(4));
        titlePanel.add(subtitle);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.setOpaque(false);
        controls.add(labeledControl("Algorithm", algorithmBox));
        controls.add(labeledControl("Time quantum (Q)", quantumSpinner));
        controls.add(labeledControl("Context switch (CS)", contextSpinner));
        controls.add(runButton);
        header.add(titlePanel, BorderLayout.WEST);
        header.add(controls, BorderLayout.EAST);
        return header;
    }

    private JComponent labeledControl(String label, JComponent control) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label);
        l.setForeground(new Color(218, 226, 240));
        l.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        control.setMaximumSize(new Dimension(190, 32));
        control.setPreferredSize(new Dimension(label.startsWith("Algorithm") ? 190 : 105, 32));
        p.add(l);
        p.add(Box.createVerticalStrut(4));
        p.add(control);
        return p;
    }

    private JComponent buildMainContent() {
        JPanel wrapper = new JPanel(new BorderLayout(14, 14));
        wrapper.setBackground(BG);
        wrapper.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel left = buildInputPanel();
        left.setPreferredSize(new Dimension(390, 600));
        JPanel right = buildResultsPanel();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.32);
        split.setBorder(null);
        split.setDividerSize(8);
        split.setBackground(BG);
        wrapper.add(split, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildInputPanel() {
        JPanel panel = cardPanel();
        panel.setLayout(new BorderLayout(10, 12));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(sectionTitle("Process configuration", "Define arrival, burst and initial priority."), BorderLayout.CENTER);

        JPanel presetRow = new JPanel(new BorderLayout(8, 0));
        presetRow.setOpaque(false);
        JLabel presetLabel = new JLabel("Load assignment test case");
        presetLabel.setForeground(MUTED);
        presetLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        presetRow.add(presetLabel, BorderLayout.NORTH);
        presetRow.add(presetBox, BorderLayout.CENTER);
        JButton loadButton = new JButton("Load");
        styleButton(loadButton, new Color(231, 237, 247), NAVY);
        presetRow.add(loadButton, BorderLayout.EAST);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(heading);
        top.add(Box.createVerticalStrut(14));
        top.add(presetRow);

        processTable.setRowHeight(34);
        processTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        processTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        processTable.getTableHeader().setBackground(new Color(239, 243, 249));
        processTable.getTableHeader().setForeground(TEXT);
        processTable.setSelectionBackground(new Color(222, 235, 252));
        processTable.setGridColor(new Color(229, 233, 240));
        processTable.setFillsViewportHeight(true);
        processTable.setDefaultRenderer(Object.class, new CleanCellRenderer());
        processTable.setDefaultRenderer(Integer.class, new CleanCellRenderer());
        JScrollPane tableScroll = new JScrollPane(processTable);
        tableScroll.setBorder(new LineBorder(new Color(226, 231, 239), 1, true));

        JButton addButton = new JButton("+ Add process");
        JButton removeButton = new JButton("Remove selected");
        styleButton(addButton, new Color(231, 244, 239), GREEN);
        styleButton(removeButton, new Color(249, 235, 235), new Color(165, 62, 62));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(addButton);
        actions.add(removeButton);

        JLabel help = new JLabel("Priority: smaller number = higher priority (ACS Tier 2).");
        help.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        help.setForeground(MUTED);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.add(actions);
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(help);

        panel.add(top, BorderLayout.NORTH);
        panel.add(tableScroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        addButton.addActionListener(e -> processModel.addRow(new Object[]{"P" + (processModel.getRowCount() + 1), 0, 1, 1}));
        removeButton.addActionListener(e -> {
            int row = processTable.getSelectedRow();
            if (row >= 0) processModel.removeRow(processTable.convertRowIndexToModel(row));
        });
        loadButton.addActionListener(this::loadSelectedPreset);
        presetBox.addActionListener(e -> {
            if (presetBox.getSelectedIndex() > 0) loadSelectedPreset(null);
        });
        return panel;
    }

    private JPanel buildResultsPanel() {
        JPanel panel = cardPanel();
        panel.setLayout(new BorderLayout(8, 8));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(sectionTitle("Simulation results", "Run an algorithm to view its timeline and metrics."), BorderLayout.WEST);
        top.add(exportButton, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        JPanel welcome = new JPanel(new GridBagLayout());
        welcome.setBackground(Color.WHITE);
        welcome.setBorder(new LineBorder(new Color(230, 234, 241), 1, true));
        JPanel welcomeText = new JPanel();
        welcomeText.setOpaque(false);
        welcomeText.setLayout(new BoxLayout(welcomeText, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel("◷");
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        icon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 44));
        icon.setForeground(BLUE);
        JLabel title = new JLabel("Ready to simulate");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(TEXT);
        JLabel msg = new JLabel("Configure processes, then click Run simulation.");
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);
        msg.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        msg.setForeground(MUTED);
        welcomeText.add(icon);
        welcomeText.add(Box.createVerticalStrut(8));
        welcomeText.add(title);
        welcomeText.add(Box.createVerticalStrut(6));
        welcomeText.add(msg);
        welcome.add(welcomeText);
        resultsCards = new JPanel(new CardLayout());
        resultsCards.add(welcome, "WELCOME");
        resultsCards.add(resultsTabs, "RESULTS");
        panel.add(resultsCards, BorderLayout.CENTER);

        exportButton.addActionListener(e -> exportResults());
        runButton.addActionListener(this::runSimulation);
        return panel;
    }

    private JComponent buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(237, 241, 247));
        bar.setBorder(new EmptyBorder(8, 20, 8, 20));
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setForeground(MUTED);
        JLabel footer = new JLabel("CS241 • Operating Systems I");
        footer.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footer.setForeground(MUTED);
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(footer, BorderLayout.EAST);
        return bar;
    }

    private void runSimulation(ActionEvent event) {
        if (processTable.isEditing()) processTable.getCellEditor().stopCellEditing();
        final List<Process> input;
        try {
            input = readProcesses();
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        final int q = (Integer) quantumSpinner.getValue();
        final int cs = (Integer) contextSpinner.getValue();
        final int selected = algorithmBox.getSelectedIndex();
        runButton.setEnabled(false);
        exportButton.setEnabled(false);
        statusLabel.setText("Simulation running...");

        SwingWorker<SimulationBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected SimulationBundle doInBackground() {
                SimulationBundle bundle = new SimulationBundle();
                if (selected == 0 || selected == 1) {
                    List<Process> processes = Process.copyList(input);
                    String output = new SJFScheduler().run(processes, cs);
                    bundle.sjf = ResultData.from("Preemptive SJF", processes, output);
                }
                if (selected == 0 || selected == 2) {
                    List<Process> processes = Process.copyList(input);
                    String output = new ACSScheduler().run(processes, cs, q);
                    bundle.acs = ResultData.from("Adaptive Container Scheduler (ACS)", processes, output);
                }
                return bundle;
            }

            @Override
            protected void done() {
                runButton.setEnabled(true);
                try {
                    SimulationBundle bundle = get();
                    sjfPanel.setResult(bundle.sjf);
                    acsPanel.setResult(bundle.acs);
                    if (bundle.sjf != null && bundle.acs != null) {
                        resultsTabs.setSelectedIndex(0);
                    } else if (bundle.acs != null) {
                        resultsTabs.setSelectedIndex(1);
                    } else {
                        resultsTabs.setSelectedIndex(0);
                    }
                    ((CardLayout) resultsCards.getLayout()).show(resultsCards, "RESULTS");
                    lastExportText = buildExportText(bundle, q, cs);
                    exportButton.setEnabled(true);
                    statusLabel.setText("Simulation completed successfully.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError("Simulation was interrupted.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    showError("Could not run simulation: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private List<Process> readProcesses() {
        if (processModel.getRowCount() == 0) throw new IllegalArgumentException("Add at least one process.");
        List<Process> processes = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (int row = 0; row < processModel.getRowCount(); row++) {
            String id = String.valueOf(processModel.getValueAt(row, 0)).trim();
            if (id.isEmpty()) throw new IllegalArgumentException("Process ID cannot be empty (row " + (row + 1) + ").");
            if (!ids.add(id.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Duplicate process ID: " + id);
            int arrival = parseInt(processModel.getValueAt(row, 1), "Arrival time", row);
            int burst = parseInt(processModel.getValueAt(row, 2), "Burst time", row);
            int priority = parseInt(processModel.getValueAt(row, 3), "Priority", row);
            if (arrival < 0) throw new IllegalArgumentException("Arrival time must be >= 0 (" + id + ").");
            if (burst <= 0) throw new IllegalArgumentException("Burst time must be > 0 (" + id + ").");
            if (priority < 0) throw new IllegalArgumentException("Priority must be >= 0 (" + id + ").");
            processes.add(new Process(id, arrival, burst, priority));
        }
        return processes;
    }

    private int parseInt(Object value, String field, int row) {
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(field + " must be a whole number (row " + (row + 1) + ").");
        }
    }

    private void loadSelectedPreset(ActionEvent event) {
        int index = presetBox.getSelectedIndex();
        if (index <= 0) return;
        int testNumber = index;
        File file = new File("testcases", "test" + testNumber + ".txt");
        try {
            List<Process> loaded = new ArrayList<>();
            int q = 3;
            int cs = 0;
            if (file.isFile()) {
                for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                    String[] parts = trimmed.split("\\s+");
                    if (parts[0].equalsIgnoreCase("Q") && parts.length >= 2) q = Integer.parseInt(parts[1]);
                    else if (parts[0].equalsIgnoreCase("CS") && parts.length >= 2) cs = Integer.parseInt(parts[1]);
                    else if (parts.length == 4) loaded.add(new Process(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])));
                }
            } else {
                loaded = builtInTestCase(testNumber);
                q = testNumber == 1 ? 3 : testNumber == 2 ? 3 : testNumber == 3 ? 4 : 2;
                cs = testNumber == 1 ? 0 : 1;
            }
            if (loaded.isEmpty()) throw new IllegalArgumentException("No process rows found in " + file.getPath());
            processModel.setProcesses(loaded);
            quantumSpinner.setValue(Math.max(1, q));
            contextSpinner.setValue(Math.max(0, cs));
            statusLabel.setText("Loaded Test Case " + testNumber + " (" + loaded.size() + " processes).");
        } catch (Exception ex) {
            showError("Could not load test case: " + ex.getMessage());
        }
    }

    private List<Process> builtInTestCase(int number) {
        List<Process> list = new ArrayList<>();
        switch (number) {
            case 1 -> {
                list.add(new Process("P1", 0, 4, 2));
                list.add(new Process("P2", 1, 7, 3));
                list.add(new Process("P3", 3, 2, 1));
            }
            case 2 -> {
                list.add(new Process("P1", 0, 5, 4));
                list.add(new Process("P2", 1, 6, 2));
                list.add(new Process("P3", 4, 4, 3));
            }
            case 3 -> {
                list.add(new Process("P1", 0, 12, 5));
                list.add(new Process("P2", 1, 3, 2));
                list.add(new Process("P3", 5, 3, 2));
                list.add(new Process("P4", 9, 3, 1));
                list.add(new Process("P5", 13, 3, 2));
                list.add(new Process("P6", 17, 3, 1));
            }
            case 4 -> {
                list.add(new Process("P1", 0, 6, 3));
                list.add(new Process("P2", 0, 2, 1));
                list.add(new Process("P3", 1, 8, 2));
                list.add(new Process("P4", 2, 5, 1));
                list.add(new Process("P5", 30, 3, 2));
            }
            default -> throw new IllegalArgumentException("Unknown test case.");
        }
        return list;
    }

    private void exportResults() {
        if (lastExportText.isBlank()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save simulation results");
        chooser.setSelectedFile(new File("scheduler-results.txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter writer = new PrintWriter(new FileWriter(chooser.getSelectedFile()))) {
                writer.print(lastExportText);
                statusLabel.setText("Results exported to " + chooser.getSelectedFile().getName());
            } catch (Exception ex) {
                showError("Could not export results: " + ex.getMessage());
            }
        }
    }

    private String buildExportText(SimulationBundle bundle, int q, int cs) {
        StringBuilder sb = new StringBuilder();
        sb.append("CPU SCHEDULING SIMULATOR RESULTS\n");
        sb.append("Q = ").append(q).append(" | CS = ").append(cs).append("\n\n");
        if (bundle.sjf != null) sb.append(bundle.sjf.fullOutput).append("\n\n");
        if (bundle.acs != null) sb.append(bundle.acs.fullOutput).append("\n\n");
        return sb.toString();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input / Simulation Error", JOptionPane.ERROR_MESSAGE);
        statusLabel.setText("Please review the input and try again.");
    }

    private JPanel buildStatusBarUnused() { return new JPanel(); }

    private JPanel cardPanel() {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(226, 231, 239), 1, true),
                new EmptyBorder(16, 16, 16, 16)));
        return p;
    }

    private JPanel sectionTitle(String title, String subtitle) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 16));
        t.setForeground(TEXT);
        JLabel s = new JLabel(subtitle);
        s.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        s.setForeground(MUTED);
        p.add(t);
        p.add(Box.createVerticalStrut(3));
        p.add(s);
        return p;
    }

    private void styleButton(AbstractButton button, Color background, Color foreground) {
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(8, 13, 8, 13));
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private static class ProcessTableModel extends AbstractTableModel {
        private final String[] columns = {"Process ID", "Arrival", "Burst", "Priority"};
        private final Class<?>[] types = {String.class, Integer.class, Integer.class, Integer.class};
        private final List<Object[]> rows = new ArrayList<>();

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Class<?> getColumnClass(int columnIndex) { return types[columnIndex]; }
        @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return true; }
        @Override public Object getValueAt(int rowIndex, int columnIndex) { return rows.get(rowIndex)[columnIndex]; }
        @Override public void setValueAt(Object value, int rowIndex, int columnIndex) {
            rows.get(rowIndex)[columnIndex] = value;
            fireTableCellUpdated(rowIndex, columnIndex);
        }
        void addRow(Object[] row) { rows.add(row); fireTableRowsInserted(rows.size() - 1, rows.size() - 1); }
        void removeRow(int row) { rows.remove(row); fireTableRowsDeleted(row, row); }
        void setProcesses(List<Process> processes) {
            rows.clear();
            for (Process p : processes) rows.add(new Object[]{p.id, p.arrival, p.burst, p.priority});
            fireTableDataChanged();
        }
    }

    private static class CleanCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                  boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            if (!selected) {
                setBackground(row % 2 == 0 ? Color.WHITE : new Color(250, 251, 253));
                setForeground(TEXT);
            }
            return this;
        }
    }

    private static class SimulationBundle { ResultData sjf; ResultData acs; }

    private static class ResultData {
        final String name;
        final String fullOutput;
        final List<ProcessResult> processes = new ArrayList<>();
        final List<TimelineSegment> segments;
        final double avgWaiting;
        final double avgTurnaround;
        final double avgResponse;
        final double cpuUtilization;

        private ResultData(String name, List<Process> list, String output) {
            this.name = name;
            this.fullOutput = output;
            double waiting = 0, turnaround = 0, response = 0;
            for (Process p : list) {
                processes.add(new ProcessResult(p.id, p.arrival, p.burst, p.priority,
                        p.startTime, p.finishTime, p.turnaround, p.waiting, p.response));
                waiting += p.waiting;
                turnaround += p.turnaround;
                response += p.response;
            }
            int n = Math.max(1, list.size());
            avgWaiting = waiting / n;
            avgTurnaround = turnaround / n;
            avgResponse = response / n;
            Matcher matcher = Pattern.compile("CPU utilization:\\s*([0-9.]+)%").matcher(output);
            cpuUtilization = matcher.find() ? Double.parseDouble(matcher.group(1)) : 0;
            segments = parseTimeline(output);
        }

        static ResultData from(String name, List<Process> list, String output) {
            return new ResultData(name, list, output);
        }
    }

    private static class ProcessResult {
        final String id;
        final int arrival, burst, priority, start, finish, turnaround, waiting, response;
        ProcessResult(String id, int arrival, int burst, int priority, int start, int finish,
                      int turnaround, int waiting, int response) {
            this.id = id; this.arrival = arrival; this.burst = burst; this.priority = priority;
            this.start = start; this.finish = finish; this.turnaround = turnaround;
            this.waiting = waiting; this.response = response;
        }
    }

    private static class TimelineSegment {
        final int start, end;
        final String label;
        final SegmentType type;
        TimelineSegment(int start, int end, String label, SegmentType type) {
            this.start = start; this.end = end; this.label = label; this.type = type;
        }
    }
    private enum SegmentType { PROCESS, CONTEXT_SWITCH, IDLE }

    private static List<TimelineSegment> parseTimeline(String output) {
        List<TimelineSegment> segments = new ArrayList<>();
        Pattern linePattern = Pattern.compile("^\\s*(\\d+)-(\\d+)\\s+(.+?)\\s*$");
        Pattern processPattern = Pattern.compile("^([A-Za-z0-9_-]+)(?:\\s+\\(Tier\\s+(\\d+)\\))?.*$");
        for (String line : output.split("\\R")) {
            Matcher m = linePattern.matcher(line);
            if (!m.matches()) continue;
            int start, end;
            try { start = Integer.parseInt(m.group(1)); end = Integer.parseInt(m.group(2)); }
            catch (NumberFormatException ignored) { continue; }
            if (end <= start) continue;
            String detail = m.group(3).trim();
            String lower = detail.toLowerCase(Locale.ROOT);
            if (lower.startsWith("idle")) {
                segments.add(new TimelineSegment(start, end, "IDLE", SegmentType.IDLE));
            } else if (lower.startsWith("context switch")) {
                segments.add(new TimelineSegment(start, end, "CS", SegmentType.CONTEXT_SWITCH));
            } else {
                Matcher pm = processPattern.matcher(detail);
                if (pm.matches()) {
                    String label = pm.group(1);
                    if (pm.group(2) != null) label += " · T" + pm.group(2);
                    segments.add(new TimelineSegment(start, end, label, SegmentType.PROCESS));
                }
            }
        }
        return segments;
    }

    private class ResultPanel extends JPanel {
        private final String key;
        private final JLabel avgWait = metricValue("—", BLUE);
        private final JLabel avgTurn = metricValue("—", GREEN);
        private final JLabel avgResponse = metricValue("—", new Color(133, 91, 185));
        private final JLabel cpu = metricValue("—", new Color(190, 125, 43));
        private final GanttPanel gantt = new GanttPanel();
        private final MetricsTableModel metricsModel = new MetricsTableModel();
        private final JTable metricsTable = new JTable(metricsModel);
        private final JTextArea trace = new JTextArea();

        ResultPanel(String key) {
            this.key = key;
            setBackground(Color.WHITE);
            setLayout(new BorderLayout(10, 10));
            JPanel metrics = new JPanel(new GridLayout(1, 4, 8, 0));
            metrics.setOpaque(false);
            metrics.add(metricCard("Average waiting", avgWait, "time units"));
            metrics.add(metricCard("Average turnaround", avgTurn, "time units"));
            metrics.add(metricCard("Average response", avgResponse, "time units"));
            metrics.add(metricCard("CPU utilization", cpu, "%"));

            JPanel ganttContainer = new JPanel(new BorderLayout(4, 6));
            ganttContainer.setOpaque(false);
            JLabel ganttTitle = new JLabel("Execution timeline (Gantt chart)");
            ganttTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
            ganttTitle.setForeground(TEXT);
            ganttContainer.add(ganttTitle, BorderLayout.NORTH);
            JScrollPane ganttScroll = new JScrollPane(gantt);
            ganttScroll.setBorder(new LineBorder(new Color(229, 233, 240), 1, true));
            ganttScroll.setPreferredSize(new Dimension(700, 125));
            ganttScroll.getHorizontalScrollBar().setUnitIncrement(24);
            ganttContainer.add(ganttScroll, BorderLayout.CENTER);

            metricsTable.setRowHeight(27);
            metricsTable.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            metricsTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));
            metricsTable.getTableHeader().setBackground(new Color(239, 243, 249));
            metricsTable.setGridColor(new Color(230, 234, 241));
            metricsTable.setFillsViewportHeight(true);
            metricsTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

            trace.setEditable(false);
            trace.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            trace.setBackground(new Color(249, 250, 252));
            trace.setForeground(new Color(48, 59, 78));
            trace.setBorder(new EmptyBorder(8, 8, 8, 8));
            JScrollPane traceScroll = new JScrollPane(trace);
            traceScroll.setBorder(new LineBorder(new Color(229, 233, 240), 1, true));

            JSplitPane lower = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                    titledPanel("Per-process metrics", new JScrollPane(metricsTable)),
                    titledPanel("Scheduler execution log", traceScroll));
            lower.setResizeWeight(0.38);
            lower.setDividerSize(7);
            lower.setBorder(null);

            JPanel content = new JPanel(new BorderLayout(10, 12));
            content.setOpaque(false);
            content.add(metrics, BorderLayout.NORTH);
            JPanel middle = new JPanel(new BorderLayout());
            middle.setOpaque(false);
            middle.add(ganttContainer, BorderLayout.CENTER);
            content.add(middle, BorderLayout.CENTER);
            content.add(lower, BorderLayout.SOUTH);
            lower.setPreferredSize(new Dimension(700, 285));
            add(content, BorderLayout.CENTER);
        }

        void setResult(ResultData result) {
            if (result == null) {
                avgWait.setText("—"); avgTurn.setText("—"); avgResponse.setText("—"); cpu.setText("—");
                metricsModel.setRows(List.of()); gantt.setSegments(List.of()); trace.setText("This algorithm was not selected.");
                return;
            }
            avgWait.setText(String.format(Locale.US, "%.2f", result.avgWaiting));
            avgTurn.setText(String.format(Locale.US, "%.2f", result.avgTurnaround));
            avgResponse.setText(String.format(Locale.US, "%.2f", result.avgResponse));
            cpu.setText(String.format(Locale.US, "%.1f", result.cpuUtilization));
            metricsModel.setRows(result.processes);
            gantt.setSegments(result.segments);
            trace.setText(result.fullOutput);
            trace.setCaretPosition(0);
        }
    }

    private JPanel metricCard(String title, JLabel value, String suffix) {
        JPanel card = new JPanel(new BorderLayout(2, 2));
        card.setBackground(new Color(248, 250, 253));
        card.setBorder(new EmptyBorder(9, 11, 9, 11));
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        label.setForeground(MUTED);
        JLabel unit = new JLabel(suffix);
        unit.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        unit.setForeground(MUTED);
        JPanel valueRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        valueRow.setOpaque(false);
        valueRow.add(value);
        valueRow.add(unit);
        card.add(label, BorderLayout.NORTH);
        card.add(valueRow, BorderLayout.CENTER);
        return card;
    }

    private JLabel metricValue(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 19));
        label.setForeground(color);
        return label;
    }

    private JPanel titledPanel(String title, JComponent child) {
        JPanel p = new JPanel(new BorderLayout(4, 5));
        p.setOpaque(false);
        JLabel l = new JLabel(title);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(TEXT);
        p.add(l, BorderLayout.NORTH);
        p.add(child, BorderLayout.CENTER);
        return p;
    }

    private static class MetricsTableModel extends AbstractTableModel {
        private final String[] columns = {"Process", "AT", "BT", "Priority", "Start", "Finish", "TAT", "Waiting", "Response"};
        private List<ProcessResult> rows = List.of();
        void setRows(List<ProcessResult> rows) { this.rows = new ArrayList<>(rows); fireTableDataChanged(); }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Object getValueAt(int row, int column) {
            ProcessResult p = rows.get(row);
            return switch (column) {
                case 0 -> p.id; case 1 -> p.arrival; case 2 -> p.burst; case 3 -> p.priority;
                case 4 -> p.start; case 5 -> p.finish; case 6 -> p.turnaround; case 7 -> p.waiting; case 8 -> p.response;
                default -> "";
            };
        }
    }

    private static class GanttPanel extends JPanel {
        private List<TimelineSegment> segments = List.of();
        private static final int LEFT = 18;
        private static final int TOP = 25;
        private static final int BLOCK_H = 42;
        private static final int PIXELS_PER_UNIT = 34;

        GanttPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(700, 105));
        }

        void setSegments(List<TimelineSegment> segments) {
            this.segments = new ArrayList<>(segments);
            int maxTime = 0;
            for (TimelineSegment s : segments) maxTime = Math.max(maxTime, s.end);
            int width = Math.max(700, LEFT * 2 + maxTime * PIXELS_PER_UNIT + 20);
            setPreferredSize(new Dimension(width, 105));
            revalidate();
            repaint();
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (segments.isEmpty()) {
                g.setColor(MUTED);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g.drawString("Run a simulation to generate the Gantt chart.", 18, 50);
                g.dispose();
                return;
            }
            int maxTime = 0;
            for (TimelineSegment s : segments) maxTime = Math.max(maxTime, s.end);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            g.setColor(MUTED);
            for (int t = 0; t <= maxTime; t++) {
                int x = LEFT + t * PIXELS_PER_UNIT;
                g.drawLine(x, TOP + BLOCK_H + 4, x, TOP + BLOCK_H + 9);
                if (t % Math.max(1, maxTime > 50 ? 5 : 1) == 0) g.drawString(String.valueOf(t), x - 3, TOP + BLOCK_H + 23);
            }
            for (TimelineSegment s : segments) {
                int x = LEFT + s.start * PIXELS_PER_UNIT;
                int width = Math.max(2, (s.end - s.start) * PIXELS_PER_UNIT);
                Color color = switch (s.type) {
                    case PROCESS -> processColor(s.label);
                    case CONTEXT_SWITCH -> new Color(232, 190, 93);
                    case IDLE -> new Color(218, 224, 233);
                };
                g.setColor(color);
                g.fillRoundRect(x, TOP, width - 2, BLOCK_H, 8, 8);
                g.setColor(color.darker());
                g.drawRoundRect(x, TOP, width - 2, BLOCK_H, 8, 8);
                String label = s.label;
                g.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics fm = g.getFontMetrics();
                if (fm.stringWidth(label) + 8 < width) {
                    g.setColor(s.type == SegmentType.IDLE ? new Color(89, 101, 119) : new Color(30, 42, 60));
                    g.drawString(label, x + (width - fm.stringWidth(label)) / 2 - 1, TOP + 25);
                }
                g.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                g.setColor(MUTED);
                g.drawString(String.valueOf(s.start), x, TOP - 7);
            }
            g.dispose();
        }

        private Color processColor(String id) {
            Color[] colors = {new Color(196, 222, 250), new Color(194, 232, 216),
                    new Color(245, 220, 185), new Color(222, 211, 245),
                    new Color(247, 205, 211), new Color(198, 226, 228)};
            int hash = Math.abs(id.hashCode());
            return colors[hash % colors.length];
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { }
            new SchedulerGUI().setVisible(true);
        });
    }
}
