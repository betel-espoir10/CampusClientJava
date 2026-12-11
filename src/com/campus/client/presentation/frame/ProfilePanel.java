package com.campus.client.presentation.frame;

import com.campus.client.controller.UserController;
import com.campus.client.model.User;
import com.campus.client.config.ThemeConfig;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Self-service profile editor; username and institutional role remain server-controlled. */
public final class ProfilePanel extends JPanel {
    private final UserController controller;
    private final java.util.function.Consumer<User> onUpdated;
    private final JTextField fullName = new JTextField(30);
    private final JTextField email = new JTextField(30);
    private final JLabel username = new JLabel();
    private final JLabel role = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final JButton save = new JButton("Save changes");
    private final ThemeConfig theme;

    public ProfilePanel(User user, UserController controller, ThemeConfig theme, java.util.function.Consumer<User> onUpdated) {
        if (user == null || controller == null || theme == null || onUpdated == null) throw new IllegalArgumentException("Profile panel dependencies are required.");
        this.controller = controller; this.theme = theme; this.onUpdated = onUpdated;
        setLayout(new BorderLayout(0, 18)); setBorder(new EmptyBorder(24, 26, 24, 26)); setOpaque(false);
        JLabel title = new JLabel("My profile"); title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        JLabel subtitle = new JLabel("Update your personal details. Username and role are managed by the institution.");
        JPanel head = new JPanel(); head.setOpaque(false); head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS)); head.add(title); head.add(Box.createVerticalStrut(5)); head.add(subtitle);
        JPanel form = new JPanel(new GridBagLayout()); form.setOpaque(false); GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(10, 8, 10, 8); c.anchor = GridBagConstraints.WEST;
        addRow(form, c, 0, "Full name", fullName); addRow(form, c, 1, "Email address", email); addRow(form, c, 2, "Username", username); addRow(form, c, 3, "Institutional role", role);
        JPanel card = new JPanel(new BorderLayout(0, 16)); card.setBorder(new EmptyBorder(22, 22, 22, 22)); card.add(form, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT)); actions.setOpaque(false); actions.add(status); actions.add(save); card.add(actions, BorderLayout.SOUTH);
        add(head, BorderLayout.NORTH); add(card, BorderLayout.CENTER); save.addActionListener(e -> save()); updateUser(user);
    }
    private void addRow(JPanel panel, GridBagConstraints c, int row, String label, JComponent value) { c.gridy=row; c.gridx=0; c.weightx=0; panel.add(new JLabel(label),c); c.gridx=1; c.weightx=1; c.fill=GridBagConstraints.HORIZONTAL; panel.add(value,c); }
    public void updateUser(User user) { fullName.setText(user.getFullName()); email.setText(user.getEmail()); username.setText(user.getUsername()); role.setText(user.getRole().name()); }
    private void save() { save.setEnabled(false); status.setText("Saving profile..."); controller.updateProfile(fullName.getText(), email.getText()).whenComplete((user,error)->SwingUtilities.invokeLater(()->{ save.setEnabled(true); if(error!=null) status.setText(error.getCause()!=null?error.getCause().getMessage():error.getMessage()); else { updateUser(user); status.setText("Profile updated successfully."); onUpdated.accept(user); } })); }
    public void applyTheme() { Color bg=UiTheme.background(theme), fg=UiTheme.text(theme); setBackground(bg); style(this,bg,fg); }
    private void style(Component c,Color bg,Color fg) { if(c instanceof JPanel p && p.isOpaque()) p.setBackground(bg); if(c instanceof JLabel l) l.setForeground(fg); if(c instanceof Container co) for(Component child:co.getComponents()) style(child,bg,fg); }
}
