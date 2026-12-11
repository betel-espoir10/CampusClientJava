package com.campus.client.presentation.frame;

import com.campus.client.controller.AdminController;
import com.campus.client.model.User;
import com.campus.client.model.UserSessionInfo;
import com.campus.client.model.enums.RoleName;
import com.campus.client.config.ThemeConfig;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.concurrent.CompletionException;

/** Administrator workspace for user lifecycle, roles and session control. */
public final class AdminPanel extends JPanel {
    private final AdminController controller;
    private final ThemeConfig theme;
    private final JTextField query = new JTextField(22);
    private final JComboBox<String> roleFilter = new JComboBox<>(new String[]{"All roles", "STUDENT", "LECTURER", "ADMINISTRATIVE_STAFF", "ADMINISTRATOR"});
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All statuses", "Active", "Inactive"});
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Full name", "Username", "Email", "Role", "Status", "Created"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
    private final JTable table = new JTable(model);
    private final JLabel status = new JLabel(" ");

    public AdminPanel(AdminController controller, ThemeConfig theme) {
        if (controller == null || theme == null) throw new IllegalArgumentException("Admin panel dependencies are required.");
        this.controller = controller; this.theme = theme;
        setLayout(new BorderLayout(0, 14)); setBorder(new EmptyBorder(18, 18, 18, 18)); setOpaque(false);
        JLabel title = new JLabel("User & access administration"); title.setFont(title.getFont().deriveFont(Font.BOLD, 23f));
        JLabel subtitle = new JLabel("Search accounts, manage institutional roles, account status and active sessions.");
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS)); heading.add(title); heading.add(Box.createVerticalStrut(5)); heading.add(subtitle);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); filters.setOpaque(false);
        JButton search = new JButton("Search"); JButton refresh = new JButton("Refresh"); JButton create = new JButton("Create staff account");
        filters.add(new JLabel("Search")); filters.add(query); filters.add(roleFilter); filters.add(statusFilter); filters.add(search); filters.add(refresh); filters.add(create);
        JPanel north = new JPanel(new BorderLayout(0, 12)); north.setOpaque(false); north.add(heading, BorderLayout.NORTH); north.add(filters, BorderLayout.SOUTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); table.setRowHeight(28); table.setAutoCreateRowSorter(true);
        JScrollPane scroll = new JScrollPane(table);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); actions.setOpaque(false);
        JButton editProfile = new JButton("Edit profile"); JButton role = new JButton("Change role"); JButton toggle = new JButton("Activate / deactivate"); JButton sessions = new JButton("View sessions");
        actions.add(editProfile); actions.add(role); actions.add(toggle); actions.add(sessions);
        JPanel south = new JPanel(new BorderLayout()); south.setOpaque(false); south.add(actions, BorderLayout.NORTH); south.add(status, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH); add(scroll, BorderLayout.CENTER); add(south, BorderLayout.SOUTH);
        search.addActionListener(e -> refreshUsers()); refresh.addActionListener(e -> { query.setText(""); roleFilter.setSelectedIndex(0); statusFilter.setSelectedIndex(0); refreshUsers(); });
        create.addActionListener(e -> createUser()); editProfile.addActionListener(e -> editProfile()); role.addActionListener(e -> changeRole()); toggle.addActionListener(e -> toggleStatus()); sessions.addActionListener(e -> showSessions());
        refreshUsers();
    }

    public void refreshUsers() {
        setBusy(true, "Loading user accounts...");
        String roleText = (String) roleFilter.getSelectedItem(); String state = (String) statusFilter.getSelectedItem();
        RoleName role = roleText == null || roleText.equals("All roles") ? null : RoleName.valueOf(roleText);
        Boolean active = state == null || state.equals("All statuses") ? null : state.equals("Active");
        controller.search(query.getText().trim(), role, active).whenComplete((users, error) -> SwingUtilities.invokeLater(() -> {
            setBusy(false, error == null ? users.size() + " account(s) found." : message(error));
            if (error != null) return; model.setRowCount(0);
            for (User u : users) model.addRow(new Object[]{u.getUserId(), u.getFullName(), u.getUsername(), u.getEmail(), u.getRole(), u.isActive() ? "Active" : "Inactive", u.getCreatedAt()});
        }));
    }

    private User selectedUser() {
        int row = table.getSelectedRow(); if (row < 0) { status.setText("Select a user first."); return null; }
        int modelRow = table.convertRowIndexToModel(row); long id = ((Number) model.getValueAt(modelRow, 0)).longValue();
        for (int i = 0; i < model.getRowCount(); i++) if (((Number) model.getValueAt(i, 0)).longValue() == id) {
            return new User(id, RoleName.valueOf(model.getValueAt(i, 4).toString()), model.getValueAt(i, 1).toString(), model.getValueAt(i, 2).toString(), model.getValueAt(i, 3).toString(), model.getValueAt(i, 5).equals("Active"), String.valueOf(model.getValueAt(i, 6)));
        } return null;
    }

    private void createUser() {
        JTextField name = new JTextField(); JTextField username = new JTextField(); JTextField email = new JTextField(); JPasswordField password = new JPasswordField();
        JComboBox<RoleName> role = new JComboBox<>(new RoleName[]{RoleName.LECTURER, RoleName.ADMINISTRATIVE_STAFF, RoleName.ADMINISTRATOR});
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8)); form.add(new JLabel("Full name")); form.add(name); form.add(new JLabel("Username")); form.add(username); form.add(new JLabel("Email")); form.add(email); form.add(new JLabel("Temporary password")); form.add(password); form.add(new JLabel("Role")); form.add(role);
        if (JOptionPane.showConfirmDialog(this, form, "Create institutional account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        char[] secret = password.getPassword();
        if (secret.length == 0) { JOptionPane.showMessageDialog(this, "Password is required.", "Validation", JOptionPane.WARNING_MESSAGE); return; }
        setBusy(true, "Creating account...");
        controller.create((RoleName) role.getSelectedItem(), name.getText(), username.getText(), email.getText(), secret).whenComplete((created, error) -> SwingUtilities.invokeLater(() -> {
            java.util.Arrays.fill(secret, '\0'); setBusy(false, error == null ? "Account created: " + created.getUsername() : message(error));
            if (error == null) refreshUsers(); else JOptionPane.showMessageDialog(this, message(error), "Account creation failed", JOptionPane.ERROR_MESSAGE);
        }));
    }

    private void editProfile() {
        User user = selectedUser(); if (user == null) return;
        JTextField name = new JTextField(user.getFullName(), 24);
        JTextField email = new JTextField(user.getEmail(), 24);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Full name")); form.add(name);
        form.add(new JLabel("Email address")); form.add(email);
        if (JOptionPane.showConfirmDialog(this, form, "Edit profile — " + user.getUsername(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        status.setText("Updating profile...");
        controller.updateProfile(user.getUserId(), name.getText(), email.getText())
                .whenComplete((updated, error) -> SwingUtilities.invokeLater(() -> {
                    status.setText(error == null ? "Profile updated for " + updated.getUsername() : message(error));
                    refreshUsers();
                }));
    }

    private void changeRole() {
        User user = selectedUser(); if (user == null) return;
        RoleName role = (RoleName) JOptionPane.showInputDialog(this, "Select the new institutional role:", "Change role", JOptionPane.PLAIN_MESSAGE, null, RoleName.values(), user.getRole());
        if (role == null) return;
        controller.updateRole(user.getUserId(), role).whenComplete((updated, error) -> SwingUtilities.invokeLater(() -> { status.setText(error == null ? "Role updated for " + updated.getUsername() : message(error)); refreshUsers(); }));
    }

    private void toggleStatus() {
        User user = selectedUser(); if (user == null) return; boolean activate = !user.isActive();
        String action = activate ? "activate" : "deactivate";
        if (JOptionPane.showConfirmDialog(this, "Do you want to " + action + " " + user.getUsername() + "?", "Confirm account change", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        controller.setActive(user.getUserId(), activate).whenComplete((updated, error) -> SwingUtilities.invokeLater(() -> { status.setText(error != null ? message(error) : (updated ? "Account status updated." : "No status change was necessary.")); refreshUsers(); }));
    }

    private void showSessions() {
        User user = selectedUser(); if (user == null) return; status.setText("Loading sessions for " + user.getUsername() + "...");
        controller.sessions(user.getUserId()).whenComplete((sessions, error) -> SwingUtilities.invokeLater(() -> {
            if (error != null) { status.setText(message(error)); return; }
            DefaultTableModel sm = new DefaultTableModel(new Object[]{"Session ID", "Status", "Login", "Last activity", "Logout"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
            for (UserSessionInfo s : sessions) sm.addRow(new Object[]{s.sessionId(), s.status(), s.loginTime(), s.lastActivity(), s.logoutTime()});
            JTable st = new JTable(sm); st.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); st.setRowHeight(26);
            JPanel panel = new JPanel(new BorderLayout(0, 8)); panel.add(new JScrollPane(st), BorderLayout.CENTER); panel.setPreferredSize(new Dimension(760, 300));
            JButton expire = new JButton("Expire selected active session"); JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT)); controls.add(expire); panel.add(controls, BorderLayout.SOUTH);
            JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Sessions — " + user.getUsername(), Dialog.ModalityType.APPLICATION_MODAL); dialog.setContentPane(panel); dialog.pack(); dialog.setLocationRelativeTo(this);
            expire.addActionListener(e -> { int row = st.getSelectedRow(); if (row < 0) return; long sid = ((Number) sm.getValueAt(st.convertRowIndexToModel(row), 0)).longValue(); if (!"ACTIVE".equals(sm.getValueAt(st.convertRowIndexToModel(row), 1))) return;
                expire.setEnabled(false); controller.expireSession(sid).whenComplete((ok, failure) -> SwingUtilities.invokeLater(() -> { if (failure != null) JOptionPane.showMessageDialog(dialog, message(failure), "Session expiration failed", JOptionPane.ERROR_MESSAGE); else { JOptionPane.showMessageDialog(dialog, Boolean.TRUE.equals(ok) ? "Session expired. The affected connection must authenticate again." : "Session was already inactive."); dialog.dispose(); showSessions(); } })); });
            status.setText(sessions.size() + " session(s) found for " + user.getUsername() + "."); dialog.setVisible(true);
        }));
    }

    private void setBusy(boolean busy, String message) { status.setText(message); }
    private static String message(Throwable error) { Throwable t = error; while (t instanceof CompletionException && t.getCause() != null) t = t.getCause(); return t.getMessage() == null ? "Operation failed." : t.getMessage(); }
    public void applyTheme() { Color bg = UiTheme.background(theme), fg = UiTheme.text(theme); setBackground(bg); style(this, bg, fg); }
    private void style(Component c, Color bg, Color fg) { if (c instanceof JPanel p && p.isOpaque()) p.setBackground(bg); if (c instanceof JLabel l) l.setForeground(fg); if (c instanceof Container co) for (Component child : co.getComponents()) style(child, bg, fg); }
}
