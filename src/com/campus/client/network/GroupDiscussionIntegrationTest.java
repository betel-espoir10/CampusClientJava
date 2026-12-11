package com.campus.client.network;

import com.campus.client.config.ClientConfig;
import com.campus.client.controller.AuthController;
import com.campus.client.controller.GroupDiscussionController;
import com.campus.client.core.AppContext;
import com.campus.client.model.GroupConversationSummary;
import com.campus.client.model.GroupMessage;
import com.campus.client.model.User;
import com.campus.client.service.AuthService;
import com.campus.client.service.GroupDiscussionService;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Live TLS integration test for the CampusClient group-discussion API. */
public final class GroupDiscussionIntegrationTest {
    private GroupDiscussionIntegrationTest() { }

    public static void main(String[] args) {
        String username=System.getenv("CAMPUS_TEST_USERNAME");
        String password=System.getenv("CAMPUS_TEST_PASSWORD");
        if(username==null||username.isBlank()||password==null||password.isBlank())
            throw new IllegalStateException("Set CAMPUS_TEST_USERNAME and CAMPUS_TEST_PASSWORD.");
        ClientConfig config=ClientConfig.fromEnvironment();
        AppContext context=new AppContext(config);
        ObjectMapper mapper=new ObjectMapper();
        CampusServerConnection connection=new CampusServerConnection(config,context,mapper,new ConnectionListener(){
            @Override public void onError(Throwable error){System.err.println("[NETWORK ERROR] "+error.getMessage());}
        });
        AuthController auth=new AuthController(new AuthService(connection,context,mapper));
        GroupDiscussionController groups=new GroupDiscussionController(
                new GroupDiscussionService(connection,context,mapper));
        try {
            connection.connect();
            User user=auth.login(username,password.toCharArray()).get(20,TimeUnit.SECONDS);
            System.out.println("[PASS] AUTH_LOGIN: "+user.getUsername());

            List<GroupConversationSummary> mine=groups.getMyGroups().get(20,TimeUnit.SECONDS);
            if(mine.stream().anyMatch(g->g.groupId()<=0))throw new AssertionError("Invalid group identifier.");
            System.out.println("[PASS] GROUP_MY_GROUPS: "+mine.size()+" active membership(s).");

            List<GroupConversationSummary> discoverable=groups.discover().get(20,TimeUnit.SECONDS);
            System.out.println("[PASS] GROUP_LIST: "+discoverable.size()+" active group(s).");

            String requested=System.getenv("CAMPUS_TEST_GROUP_ID");
            GroupConversationSummary selected=null;
            if(requested!=null&&!requested.isBlank()){
                long id=Long.parseLong(requested.trim());
                selected=mine.stream().filter(g->g.groupId()==id).findFirst()
                        .orElseThrow(()->new IllegalArgumentException("CAMPUS_TEST_GROUP_ID must be one of the authenticated user's active groups."));
            } else if(!mine.isEmpty()) selected=mine.get(0);

            if(selected!=null){
                final long selectedGroupId=selected.groupId();
                List<GroupMessage> history=groups.messages(selectedGroupId,50,0).get(20,TimeUnit.SECONDS);
                System.out.println("[PASS] GROUP_MESSAGES: "+history.size()+" message(s).");
                boolean marked=groups.markRead(selectedGroupId).get(20,TimeUnit.SECONDS);
                if(!marked)throw new AssertionError("GROUP_MARK_READ did not confirm the update.");
                List<GroupConversationSummary> refreshed=groups.getMyGroups().get(20,TimeUnit.SECONDS);
                GroupConversationSummary summary=refreshed.stream()
                        .filter(g->g.groupId()==selectedGroupId).findFirst().orElseThrow();
                if(summary.unreadCount()!=0)throw new AssertionError("Unread group count did not reset.");
                System.out.println("[PASS] GROUP_MARK_READ: unread counter reset to zero.");
            } else {
                System.out.println("[INFO] Group history/read test skipped; user has no active group membership.");
            }

            boolean loggedOut=auth.logout().get(20,TimeUnit.SECONDS);
            if(!loggedOut||context.getClientSession().isAuthenticated())throw new AssertionError("Logout did not clear the session.");
            System.out.println("[PASS] AUTH_LOGOUT.");
            System.out.println("ALL GROUP DISCUSSION CLIENT INTEGRATION TESTS PASSED.");
        } catch(Exception e){
            System.err.println("[FAIL] Group discussion client integration test failed.");
            e.printStackTrace();
            throw new IllegalStateException("Group discussion integration test failed.",e);
        } finally { connection.close(); }
    }
}
