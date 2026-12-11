package com.campus.client.presentation.frame;

import com.campus.client.config.ThemeConfig;
import com.campus.client.controller.GroupDiscussionController;
import com.campus.client.model.GroupConversationSummary;
import com.campus.client.model.GroupMember;
import com.campus.client.model.GroupMessage;
import com.campus.client.model.User;
import com.campus.client.presentation.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Two-pane workspace for campus group discovery, membership and discussions. */
public final class GroupDiscussionsPanel extends JPanel {
    private final GroupDiscussionController controller;
    private final User currentUser;
    private final ThemeConfig theme;
    private final DefaultListModel<GroupConversationSummary> groupModel = new DefaultListModel<>();
    private final JList<GroupConversationSummary> groupList = new JList<>(groupModel);
    private final JPanel messages = new JPanel();
    private final JScrollPane messageScroll = new JScrollPane(messages);
    private final JLabel title = new JLabel("Select a group");
    private final JLabel subtitle = new JLabel("Campus group discussions");
    private final JLabel listStatus = new JLabel(" ");
    private final JLabel chatStatus = new JLabel(" ");
    private final JTextArea composer = new JTextArea(3, 30);
    private final JButton send = new JButton("Send message");
    private final JButton refresh = new JButton("Refresh");
    private final JButton create = new JButton("Create group");
    private final JButton discover = new JButton("Discover");
    private final JButton manage = new JButton("Members");
    private final JButton loadOlder = new JButton("Load older");
    private List<GroupMessage> loadedMessages = List.of();
    private int messageOffset;
    private GroupConversationSummary selected;
    private boolean busy;
    private boolean replacing;

    public GroupDiscussionsPanel(GroupDiscussionController controller, User currentUser,
                                 ThemeConfig theme) {
        if (controller == null || currentUser == null || theme == null)
            throw new IllegalArgumentException("Group discussion panel dependencies are required.");
        this.controller=controller; this.currentUser=currentUser; this.theme=theme;
        setLayout(new BorderLayout()); setOpaque(false);
        build(); applyTheme(); refreshGroups();
    }

    private void build() {
        JPanel workspace=new JPanel(new BorderLayout(14,0)); workspace.setOpaque(false);
        JPanel left=new JPanel(new BorderLayout(0,10)); left.setPreferredSize(new Dimension(300,520));
        left.setBorder(new EmptyBorder(16,16,16,16));
        JLabel heading=new JLabel("Group discussions"); heading.setFont(heading.getFont().deriveFont(Font.BOLD,19f));
        JPanel actions=new JPanel(new GridLayout(2,2,6,6)); actions.setOpaque(false);
        style(create,true); style(discover,false); style(refresh,false); style(manage,false);
        create.addActionListener(e->createGroup()); discover.addActionListener(e->discoverGroups());
        refresh.addActionListener(e->refreshGroups()); manage.addActionListener(e->manageMembers());
        actions.add(create); actions.add(discover); actions.add(refresh); actions.add(manage);
        JPanel top=new JPanel(new BorderLayout(0,10)); top.setOpaque(false);
        top.add(heading,BorderLayout.NORTH); top.add(actions,BorderLayout.SOUTH);
        groupList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); groupList.setFixedCellHeight(76);
        groupList.setCellRenderer(new GroupRenderer());
        groupList.addListSelectionListener(e->{ if(!e.getValueIsAdjusting()&&!replacing) {
            GroupConversationSummary g=groupList.getSelectedValue();
            if(g!=null && (selected==null || selected.groupId()!=g.groupId())) openGroup(g);
        }});
        JScrollPane listScroll=new JScrollPane(groupList); listScroll.setBorder(BorderFactory.createEmptyBorder());
        left.add(top,BorderLayout.NORTH); left.add(listScroll,BorderLayout.CENTER);
        listStatus.setFont(listStatus.getFont().deriveFont(12f)); left.add(listStatus,BorderLayout.SOUTH);

        JPanel right=new JPanel(new BorderLayout(0,12)); right.setBorder(new EmptyBorder(16,18,16,18));
        JPanel header=new JPanel(new BorderLayout(10,0)); header.setOpaque(false);
        JPanel chatHeading=new JPanel(); chatHeading.setOpaque(false); chatHeading.setLayout(new BoxLayout(chatHeading,BoxLayout.Y_AXIS));
        title.setFont(title.getFont().deriveFont(Font.BOLD,17f)); subtitle.setFont(subtitle.getFont().deriveFont(12.5f));
        chatHeading.add(title); chatHeading.add(Box.createVerticalStrut(4)); chatHeading.add(subtitle);
        style(loadOlder,false); loadOlder.setEnabled(false);
        loadOlder.addActionListener(e->loadOlderMessages());
        header.add(chatHeading,BorderLayout.CENTER); header.add(loadOlder,BorderLayout.EAST);
        messages.setLayout(new BoxLayout(messages,BoxLayout.Y_AXIS)); messages.setBorder(new EmptyBorder(12,12,12,12));
        messageScroll.setBorder(BorderFactory.createEmptyBorder()); messageScroll.getVerticalScrollBar().setUnitIncrement(18);
        composer.setLineWrap(true); composer.setWrapStyleWord(true); composer.setFont(composer.getFont().deriveFont(14f));
        composer.setBorder(new EmptyBorder(10,11,10,11)); composer.setEnabled(false); send.setEnabled(false);
        style(send,true); send.setPreferredSize(new Dimension(138,42)); send.addActionListener(e->sendMessage());
        JScrollPane editor=new JScrollPane(composer); editor.setBorder(BorderFactory.createLineBorder(UiTheme.borderColor(theme)));
        JPanel compose=new JPanel(new BorderLayout(9,0)); compose.setOpaque(false); compose.add(editor,BorderLayout.CENTER); compose.add(send,BorderLayout.EAST);
        JPanel south=new JPanel(new BorderLayout(0,6)); south.setOpaque(false);
        chatStatus.setFont(chatStatus.getFont().deriveFont(12f)); south.add(chatStatus,BorderLayout.NORTH); south.add(compose,BorderLayout.CENTER);
        right.add(header,BorderLayout.NORTH); right.add(messageScroll,BorderLayout.CENTER); right.add(south,BorderLayout.SOUTH);
        workspace.add(left,BorderLayout.WEST); workspace.add(right,BorderLayout.CENTER); add(workspace,BorderLayout.CENTER);
    }

    public void refreshGroups() {
        if(busy)return; busy=true; listStatus.setText("Loading your groups...");
        controller.getMyGroups().whenComplete((items,error)->SwingUtilities.invokeLater(()->{
            busy=false;
            if(error!=null){listStatus.setText("Could not load groups: "+safe(error));return;}
            replacing=true; groupModel.clear();
            for(GroupConversationSummary item:items)groupModel.addElement(item);
            replacing=false; listStatus.setText(items.size()+" group(s)");
            if(selected!=null) {
                for(int i=0;i<groupModel.size();i++) if(groupModel.get(i).groupId()==selected.groupId()){
                    selected=groupModel.get(i);
                    groupList.setSelectedIndex(i); return;
                }
            }
            if(!items.isEmpty())groupList.setSelectedIndex(0);
            else {selected=null;title.setText("No group selected");subtitle.setText("Create a group or discover campus groups.");messages.removeAll();messages.revalidate();messages.repaint();composer.setEnabled(false);send.setEnabled(false);}
        }));
    }

    private void openGroup(GroupConversationSummary group) {
        selected=group; title.setText(group.groupName());
        subtitle.setText(group.visibility()+"  ·  "+group.membershipRole()+"  ·  "+group.unreadCount()+" unread");
        composer.setEnabled(true); send.setEnabled(true); chatStatus.setText("Loading discussion...");
        messageOffset=0; loadedMessages=List.of(); loadOlder.setEnabled(false);
        controller.messages(group.groupId(),50,0).thenCompose(items ->
                        controller.markRead(group.groupId()).thenApply(ignored->items))
                .whenComplete((items,error)->SwingUtilities.invokeLater(()->{
                    if(selected==null||selected.groupId()!=group.groupId())return;
                    if(error!=null){chatStatus.setText("Could not load discussion: "+safe(error));return;}
                    loadedMessages=List.copyOf(items); messageOffset=items.size();
                    render(loadedMessages); loadOlder.setEnabled(items.size()==50);
                    chatStatus.setText(items.size()+" message(s) loaded");
                    refreshGroups();
                }));
    }

    private void render(List<GroupMessage> items) {
        messages.removeAll();
        if(items.isEmpty()){
            JLabel empty=new JLabel("No messages yet. Start the discussion.");
            empty.setForeground(UiTheme.muted(theme)); messages.add(Box.createVerticalGlue()); messages.add(empty);
        } else for(GroupMessage item:items){
            boolean mine=item.senderId()==currentUser.getUserId();
            JPanel bubble=new JPanel(new BorderLayout(0,5)); bubble.setBorder(new EmptyBorder(9,12,9,12));
            bubble.setBackground(mine?UiTheme.primary(theme):UiTheme.surface(theme));
            bubble.setMaximumSize(new Dimension(680,1000)); bubble.setAlignmentX(mine?Component.RIGHT_ALIGNMENT:Component.LEFT_ALIGNMENT);
            JLabel meta=new JLabel((mine?"You":"User #"+item.senderId())+"  ·  "+format(item.sentAt()));
            meta.setFont(meta.getFont().deriveFont(Font.BOLD,12.5f)); meta.setForeground(mine?Color.WHITE:UiTheme.muted(theme));
            JTextArea body=new JTextArea(item.content()); body.setEditable(false); body.setLineWrap(true); body.setWrapStyleWord(true);
            body.setOpaque(false); body.setForeground(mine?Color.WHITE:UiTheme.text(theme)); body.setFont(body.getFont().deriveFont(14f));
            bubble.add(meta,BorderLayout.NORTH); bubble.add(body,BorderLayout.CENTER);
            JPanel row=new JPanel(new FlowLayout(mine?FlowLayout.RIGHT:FlowLayout.LEFT,0,3)); row.setOpaque(false); row.add(bubble);
            messages.add(row);
        }
        messages.revalidate(); messages.repaint();
        SwingUtilities.invokeLater(()->messageScroll.getVerticalScrollBar().setValue(messageScroll.getVerticalScrollBar().getMaximum()));
    }

    private void loadOlderMessages() {
        if(selected==null || !loadOlder.isEnabled())return;
        long groupId=selected.groupId(); loadOlder.setEnabled(false);
        chatStatus.setText("Loading older messages...");
        controller.messages(groupId,50,messageOffset).whenComplete((older,error)->SwingUtilities.invokeLater(()->{
            if(selected==null||selected.groupId()!=groupId)return;
            if(error!=null){chatStatus.setText("Could not load older messages: "+safe(error));loadOlder.setEnabled(true);return;}
            if(older.isEmpty()){chatStatus.setText("No older messages.");return;}
            java.util.ArrayList<GroupMessage> merged=new java.util.ArrayList<>(older);
            merged.addAll(loadedMessages); loadedMessages=List.copyOf(merged);
            messageOffset+=older.size(); render(loadedMessages);
            loadOlder.setEnabled(older.size()==50);
            chatStatus.setText(older.size()+" older message(s) loaded.");
        }));
    }

    private void sendMessage() {
        if(selected==null)return;
        String content=composer.getText();
        if(content==null||content.isBlank()){chatStatus.setText("Write a message first.");return;}
        if(content.trim().length()>5000){chatStatus.setText("Messages cannot exceed 5000 characters.");return;}
        long id=selected.groupId(); send.setEnabled(false); chatStatus.setText("Sending securely...");
        controller.send(id,content).whenComplete((msg,error)->SwingUtilities.invokeLater(()->{
            send.setEnabled(selected!=null);
            if(error!=null){chatStatus.setText("Message not sent: "+safe(error));return;}
            composer.setText(""); controller.messages(id,50,0).whenComplete((items,loadError)->SwingUtilities.invokeLater(()->{
                if(loadError==null&&selected!=null&&selected.groupId()==id){loadedMessages=List.copyOf(items);messageOffset=items.size();render(items);loadOlder.setEnabled(items.size()==50);chatStatus.setText("Message sent.");}
                refreshGroups();
            }));
        }));
    }

    private void createGroup() {
        JTextField name=new JTextField(); JTextArea description=new JTextArea(3,22);
        JComboBox<String> visibility=new JComboBox<>(new String[]{"PUBLIC","PRIVATE"});
        JPanel form=new JPanel(new GridLayout(0,1,5,5)); form.add(new JLabel("Group name")); form.add(name);
        form.add(new JLabel("Description")); form.add(new JScrollPane(description)); form.add(new JLabel("Visibility")); form.add(visibility);
        if(JOptionPane.showConfirmDialog(this,form,"Create campus group",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        if(name.getText().isBlank()){showError("A group name is required.");return;}
        controller.create(name.getText().trim(),description.getText().trim(),(String)visibility.getSelectedItem())
                .whenComplete((ok,error)->SwingUtilities.invokeLater(()->{
                    if(error!=null)showError("Group creation failed: "+safe(error));else{chatStatus.setText("Group created.");refreshGroups();}
                }));
    }

    private void discoverGroups() {
        controller.discover().whenComplete((items,error)->SwingUtilities.invokeLater(()->{
            if(error!=null){showError("Could not discover groups: "+safe(error));return;}
            if(items.isEmpty()){JOptionPane.showMessageDialog(this,"No active groups are available.");return;}
            JComboBox<GroupConversationSummary> choices=new JComboBox<>(items.toArray(GroupConversationSummary[]::new));
            choices.setRenderer((list,value,index,selected,focus)->{
                JLabel label=new JLabel(value==null?"":value.groupName()+"  ·  "+value.visibility());
                label.setOpaque(true); label.setBorder(new EmptyBorder(5,7,5,7));
                if(selected){label.setBackground(UiTheme.primary(theme));label.setForeground(Color.WHITE);}
                else{label.setBackground(UiTheme.surface(theme));label.setForeground(UiTheme.text(theme));}
                return label;
            });
            if(JOptionPane.showConfirmDialog(this,choices,"Discover groups",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            GroupConversationSummary group=(GroupConversationSummary)choices.getSelectedItem(); if(group==null)return;
            if(group.visibility().equals("PUBLIC"))controller.join(group.groupId()).whenComplete((ok,err)->SwingUtilities.invokeLater(()->{
                if(err!=null)showError("Could not join group: "+safe(err));else{listStatus.setText("Joined "+group.groupName());refreshGroups();}
            }));
            else controller.requestJoin(group.groupId()).whenComplete((ok,err)->SwingUtilities.invokeLater(()->{
                if(err!=null)showError("Join request failed: "+safe(err));else listStatus.setText("Join request submitted.");
            }));
        }));
    }

    private void manageMembers() {
        if(selected==null){showError("Select a group first.");return;}
        long groupId=selected.groupId();
        controller.members(groupId).whenComplete((members,error)->SwingUtilities.invokeLater(()->{
            if(error!=null){showError("Member management is not permitted: "+safe(error));return;}
            String[] actions={"View members","Approve pending request","Reject pending request","Promote/demote member","Remove member","Leave group"};
            String action=(String)JOptionPane.showInputDialog(this,"Choose a membership action:",
                    "Group members",JOptionPane.PLAIN_MESSAGE,null,actions,actions[0]);
            if(action==null)return;
            if(action.equals(actions[0])){JOptionPane.showMessageDialog(this,new JScrollPane(new JList<>(members.toArray(GroupMember[]::new))),"Active members",JOptionPane.INFORMATION_MESSAGE);return;}
            if(action.equals(actions[1])||action.equals(actions[2])){
                controller.pending(groupId).whenComplete((pending,pendingError)->SwingUtilities.invokeLater(()->{
                    if(pendingError!=null){showError("You cannot manage pending requests: "+safe(pendingError));return;}
                    if(pending.isEmpty()){showError("There are no pending requests.");return;}
                    GroupMember m=(GroupMember)JOptionPane.showInputDialog(this,"Select request:","Pending requests",
                            JOptionPane.PLAIN_MESSAGE,null,pending.toArray(),pending.get(0));
                    if(m==null)return;
                    finishMembershipAction(action.equals(actions[1])?controller.approve(m.membershipId()):controller.reject(m.membershipId()));
                }));
            } else if(action.equals(actions[3])||action.equals(actions[4])){
                List<GroupMember> eligible=members.stream().filter(m->!m.membershipRole().equals("OWNER")).toList();
                if(eligible.isEmpty()){showError("No eligible members.");return;}
                GroupMember m=(GroupMember)JOptionPane.showInputDialog(this,"Select member:","Manage member",
                        JOptionPane.PLAIN_MESSAGE,null,eligible.toArray(),eligible.get(0));
                if(m==null)return;
                if(action.equals(actions[3])){
                    String role=(String)JOptionPane.showInputDialog(this,"New group role:","Update role",
                            JOptionPane.PLAIN_MESSAGE,null,new String[]{"ADMIN","MEMBER"},"MEMBER");
                    if(role!=null)finishMembershipAction(controller.updateRole(m.membershipId(),role));
                }else finishMembershipAction(controller.remove(m.membershipId()));
            }else if(action.equals(actions[5]))finishMembershipAction(controller.leave(groupId));
        }));
    }

    private void finishMembershipAction(CompletableFuture<Boolean> action) {
        action.whenComplete((ok,error)->SwingUtilities.invokeLater(()->{
            if(error!=null)showError("Membership operation failed: "+safe(error));
            else{chatStatus.setText("Membership updated.");selected=null;refreshGroups();}
        }));
    }

    private void applyTheme() {
        setBackground(UiTheme.background(theme));
        groupList.setBackground(UiTheme.surface(theme)); groupList.setForeground(UiTheme.text(theme));
        messages.setBackground(UiTheme.background(theme)); composer.setBackground(UiTheme.surface(theme));
        composer.setForeground(UiTheme.text(theme)); title.setForeground(UiTheme.text(theme));
        subtitle.setForeground(UiTheme.muted(theme)); listStatus.setForeground(UiTheme.muted(theme));
        chatStatus.setForeground(UiTheme.muted(theme));
        revalidate(); repaint();
    }
    public void refreshTheme(){applyTheme();}
    private void style(JButton b,boolean primary) {
        b.setFocusPainted(false); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(b.getFont().deriveFont(Font.BOLD,13f)); b.setBorder(new EmptyBorder(9,10,9,10));
        b.setBackground(primary?UiTheme.primary(theme):UiTheme.surface(theme));
        b.setForeground(primary?Color.WHITE:UiTheme.text(theme)); b.setOpaque(true);
    }
    private void showError(String text){JOptionPane.showMessageDialog(this,text,"CampusConnect",JOptionPane.WARNING_MESSAGE);}
    private static String safe(Throwable e){Throwable t=e;while(t.getCause()!=null)t=t.getCause();return t.getMessage()==null?t.getClass().getSimpleName():t.getMessage();}
    private static String format(String value){try{return LocalDateTime.parse(value).format(DateTimeFormatter.ofPattern("MMM d, HH:mm"));}catch(Exception ignored){return value;}}
    private static final class GroupRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){
            super.getListCellRendererComponent(list,value,index,selected,focus);
            if(value instanceof GroupConversationSummary g){
                String last=g.lastMessage()==null?"No messages yet":g.lastMessage().content();
                if(last.length()>42)last=last.substring(0,39)+"...";
                setText("<html><b>"+escape(g.groupName())+"</b><br><span style='font-size:9px'>"+escape(last)+
                        (g.unreadCount()>0?" &nbsp; <b>("+g.unreadCount()+")</b>":"")+"</span></html>");
                setBorder(new EmptyBorder(9,10,9,8));
            }
            return this;
        }
        private static String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
    }
}
